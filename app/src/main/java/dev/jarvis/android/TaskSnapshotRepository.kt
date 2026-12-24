package dev.jarvis.android

/**
 * Transactional metadata repository around [TaskSnapshotStore].
 * It publishes changes only after durable storage and never stores arguments,
 * grants, challenges or execution output. Recovery never dispatches work.
 */
internal class TaskSnapshotRepository(
    private val store: TaskSnapshotStore,
    private val nowMillis: () -> Long = System::currentTimeMillis,
    private val maxSnapshots: Int = TaskSnapshotCodec.MAX_SNAPSHOTS,
    /** Null means review history is unavailable, so terminal snapshots must not be evicted. */
    private val protectedSnapshotTaskIds: () -> Set<String>? = { emptySet() }
) {
    private val snapshots = LinkedHashMap<String, TaskRecoverySnapshot>()
    private var initialized = false
    private var initialRecoveryResults: List<TaskRecoveryResult> = emptyList()

    init {
        require(maxSnapshots in 1..TaskSnapshotCodec.MAX_SNAPSHOTS) {
            "Snapshot capacity must be between 1 and the codec limit"
        }
    }

    @Synchronized
    fun initialize(): List<TaskRecoveryResult> {
        if (initialized) return initialRecoveryResults.toList()
        val loaded = store.load()
        require(loaded.size <= maxSnapshots) { "Persisted task history exceeds repository capacity" }
        require(loaded.map { it.taskId }.toSet().size == loaded.size) {
            "Persisted task history contains duplicate task IDs"
        }
        loaded.forEach(TaskSnapshotInvariants::validateShape)
        val recoveryTime = maxOf(nowMillis(), loaded.maxOfOrNull { it.updatedAtMillis } ?: 0L)
        val recovered = TaskRecoveryPolicy.recoverAll(loaded, recoveryTime)
        val replacement = recovered.map { it.snapshot }
        if (replacement != loaded) store.save(replacement)
        snapshots.clear()
        replacement.forEach { snapshots[it.taskId] = it }
        initialRecoveryResults = recovered.toList()
        initialized = true
        return initialRecoveryResults.toList()
    }

    /**
     * A new task must start as PROPOSED. Every later write must be the next legal
     * state transition. RUNNING must be durably stored before capability side effects.
     */
    @Synchronized
    fun put(snapshot: TaskRecoverySnapshot) {
        check(initialized) { "Task snapshot repository has not been initialized" }
        TaskSnapshotInvariants.validateShape(snapshot)
        val previous = snapshots[snapshot.taskId]
        if (previous == null) {
            TaskSnapshotInvariants.validateInitial(snapshot)
            check(snapshots.size < maxSnapshots || hasEvictableSnapshot()) {
                "Task snapshot capacity reached; active tasks cannot be evicted"
            }
        } else {
            TaskSnapshotInvariants.validateUpdate(previous, snapshot)
        }

        val candidate = LinkedHashMap(snapshots)
        if (previous == null && candidate.size >= maxSnapshots) {
            // Match TaskOrchestrator's insertion-order eviction so its in-memory
            // terminal history and durable snapshots do not drift apart.
            val oldestEvictable = candidate.values
                .firstOrNull(::isEvictable)
                ?: throw IllegalStateException("Task snapshot capacity reached; active tasks cannot be evicted")
            candidate.remove(oldestEvictable.taskId)
        }
        candidate[snapshot.taskId] = snapshot
        store.save(candidate.values.toList())
        snapshots.clear()
        snapshots.putAll(candidate)
    }

    @Synchronized
    fun all(): List<TaskRecoverySnapshot> {
        check(initialized) { "Task snapshot repository has not been initialized" }
        return snapshots.values.toList()
    }

    @Synchronized
    fun get(taskId: String): TaskRecoverySnapshot? {
        check(initialized) { "Task snapshot repository has not been initialized" }
        return snapshots[taskId]
    }

    private fun hasEvictableSnapshot(): Boolean =
        snapshots.values.any(::isEvictable)

    /**
     * PROPOSED has no dispatch evidence and cannot represent a side effect. It can
     * be evicted like terminal history if a creation attempt failed mid-transition.
     */
    private fun isEvictable(snapshot: TaskRecoverySnapshot): Boolean {
        if (snapshot.state == TaskState.PROPOSED) return true
        if (snapshot.state !in terminalStates) return false
        val protectedIds = protectedSnapshotTaskIds() ?: return false
        return snapshot.taskId !in protectedIds
    }

    private companion object {
        val terminalStates = setOf(
            TaskState.SUCCEEDED, TaskState.FAILED, TaskState.CANCELLED, TaskState.BLOCKED
        )
    }
}
