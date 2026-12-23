package dev.jarvis.android

/**
 * Transactional metadata repository around [TaskSnapshotStore].
 *
 * The repository publishes an in-memory change only after the complete replacement
 * has been durably saved. It never stores arguments, grants, challenges or execution
 * output, and recovery only classifies stale history; it never dispatches work.
 */
internal class TaskSnapshotRepository(
    private val store: TaskSnapshotStore,
    private val nowMillis: () -> Long = System::currentTimeMillis,
    private val maxSnapshots: Int = TaskSnapshotCodec.MAX_SNAPSHOTS
) {
    private val snapshots = LinkedHashMap<String, TaskRecoverySnapshot>()
    private var initialized = false
    private var initialRecoveryResults: List<TaskRecoveryResult> = emptyList()

    init {
        require(maxSnapshots in 1..TaskSnapshotCodec.MAX_SNAPSHOTS) {
            "Snapshot capacity must be between 1 and the codec limit"
        }
    }

    /**
     * Loads and recovers once. A failed recovery write leaves the repository
     * uninitialized, so callers cannot accidentally start work with stale state.
     */
    @Synchronized
    fun initialize(): List<TaskRecoveryResult> {
        if (initialized) return initialRecoveryResults.toList()

        val loaded = store.load()
        require(loaded.size <= maxSnapshots) { "Persisted task history exceeds repository capacity" }
        require(loaded.map { it.taskId }.toSet().size == loaded.size) {
            "Persisted task history contains duplicate task IDs"
        }

        val recoveryTime = maxOf(nowMillis(), loaded.maxOfOrNull { it.updatedAtMillis } ?: 0L)
        val recovered = TaskRecoveryPolicy.recoverAll(loaded, recoveryTime)
        val replacement = recovered.map { it.snapshot }

        // Do not expose recovered state until its replacement is durable.
        if (replacement != loaded) store.save(replacement)

        snapshots.clear()
        replacement.forEach { snapshots[it.taskId] = it }
        initialRecoveryResults = recovered.toList()
        initialized = true
        return initialRecoveryResults.toList()
    }

    /**
     * Persists a new snapshot or the next revision of an existing task.
     * Disk failure leaves the in-memory view untouched.
     */
    @Synchronized
    fun put(snapshot: TaskRecoverySnapshot) {
        check(initialized) { "Task snapshot repository has not been initialized" }
        val previous = snapshots[snapshot.taskId]
        if (previous == null) {
            require(snapshot.revision == 0L) { "A new task must start at revision zero" }
            check(snapshots.size < maxSnapshots || hasEvictableTerminal()) {
                "Task snapshot capacity reached; active tasks cannot be evicted"
            }
        } else {
            require(snapshot.capabilityId == previous.capabilityId) {
                "Task capability identity cannot change"
            }
            require(snapshot.createdAtMillis == previous.createdAtMillis) {
                "Task creation time cannot change"
            }
            require(snapshot.revision == previous.revision + 1L) {
                "Task revision must increase by exactly one"
            }
            require(snapshot.updatedAtMillis >= previous.updatedAtMillis) {
                "Task update time cannot move backwards"
            }
        }

        val candidate = LinkedHashMap(snapshots)
        if (previous == null && candidate.size >= maxSnapshots) {
            val oldestTerminal = candidate.values
                .filter { it.state in terminalStates }
                .minByOrNull { it.updatedAtMillis }
                ?: throw IllegalStateException(
                    "Task snapshot capacity reached; active tasks cannot be evicted"
                )
            candidate.remove(oldestTerminal.taskId)
        }
        candidate[snapshot.taskId] = snapshot

        // AtomicFileTaskSnapshotStore replaces the whole file atomically.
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

    private fun hasEvictableTerminal(): Boolean =
        snapshots.values.any { it.state in terminalStates }

    private fun dispositionForExisting(snapshot: TaskRecoverySnapshot): TaskRecoveryDisposition =
        if (snapshot.state in terminalStates) {
            TaskRecoveryDisposition.PRESERVED_TERMINAL
        } else if (snapshot.state == TaskState.NEEDS_ATTENTION) {
            TaskRecoveryDisposition.REQUIRES_ATTENTION
        } else {
            // initialize() only returns this branch on a repeated call. Its first
            // call already persisted the recovery decision.
            TaskRecoveryDisposition.REQUIRES_ATTENTION
        }

    private companion object {
        val terminalStates = setOf(
            TaskState.SUCCEEDED,
            TaskState.FAILED,
            TaskState.CANCELLED,
            TaskState.BLOCKED
        )
    }
}
