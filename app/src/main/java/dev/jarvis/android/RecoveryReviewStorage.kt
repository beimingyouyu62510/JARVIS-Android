package dev.jarvis.android

import android.util.AtomicFile
import java.io.File
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.nio.charset.StandardCharsets
import java.util.Base64

/** User review metadata is deliberately separate from execution snapshots. */
internal enum class RecoveryReviewState {
    NOT_REVIEWED,
    REVIEWED_UNRESOLVED,
    USER_REPORTED_COMPLETED,
    USER_REPORTED_NOT_COMPLETED
}

internal data class RecoveryReviewRecord(
    val taskId: String,
    val state: RecoveryReviewState,
    val updatedAtMillis: Long,
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION
) {
    init {
        require(taskId.isNotBlank()) { "Task ID must not be blank" }
        require(updatedAtMillis >= 0L) { "Review timestamp cannot be negative" }
        require(schemaVersion == CURRENT_SCHEMA_VERSION) { "Unsupported review schema version" }
    }

    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

/** Strict, bounded codec for review state; it contains no execution or authorization data. */
internal object RecoveryReviewCodec {
    const val MAX_RECORDS = 100
    const val MAX_ENCODED_BYTES = 16 * 1024
    private const val HEADER = "JARVIS_RECOVERY_REVIEW"
    private const val VERSION = 1
    private const val MAX_TASK_ID_BYTES = 512

    fun encode(records: List<RecoveryReviewRecord>): ByteArray {
        require(records.size <= MAX_RECORDS) { "Too many recovery review records" }
        require(records.map { it.taskId }.toSet().size == records.size) {
            "Duplicate recovery review task IDs are not allowed"
        }
        val lines = ArrayList<String>(records.size + 1)
        lines += "$HEADER\t$VERSION\t${records.size}"
        records.forEach { record ->
            require(record.schemaVersion == VERSION) { "Unsupported recovery review schema" }
            lines += listOf(
                encodeTaskId(record.taskId),
                record.state.name,
                record.updatedAtMillis.toString()
            ).joinToString("\t")
        }
        val bytes = (lines.joinToString("\n") + "\n").toByteArray(StandardCharsets.UTF_8)
        require(bytes.size <= MAX_ENCODED_BYTES) { "Recovery review data exceeds storage limit" }
        return bytes
    }

    fun decode(bytes: ByteArray): List<RecoveryReviewRecord> {
        require(bytes.size <= MAX_ENCODED_BYTES) { "Recovery review data exceeds storage limit" }
        val text = try {
            StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes))
                .toString()
        } catch (_: java.nio.charset.CharacterCodingException) {
            throw IllegalArgumentException("Recovery review data is not valid UTF-8")
        }
        require(!text.contains('\u0000')) { "Invalid recovery review data" }
        val lines = text.split('\n').let { if (it.lastOrNull().isNullOrEmpty()) it.dropLast(1) else it }
        require(lines.isNotEmpty()) { "Missing recovery review header" }
        val header = lines.first().split('\t')
        require(header.size == 3 && header[0] == HEADER) { "Invalid recovery review header" }
        require(header[1].toIntOrNull() == VERSION) { "Unsupported recovery review format version" }
        val count = header[2].toIntOrNull()
            ?: throw IllegalArgumentException("Invalid recovery review record count")
        require(count in 0..MAX_RECORDS) { "Invalid recovery review record count" }
        require(lines.size == count + 1) { "Recovery review record count does not match payload" }
        val records = lines.drop(1).map { line ->
            require(line.length <= 1024) { "Recovery review row is too large" }
            val fields = line.split('\t')
            require(fields.size == 3) { "Invalid recovery review row" }
            RecoveryReviewRecord(
                taskId = decodeTaskId(fields[0]),
                state = RecoveryReviewState.entries.firstOrNull { it.name == fields[1] }
                    ?: throw IllegalArgumentException("Unknown recovery review state"),
                updatedAtMillis = fields[2].toLongOrNull()
                    ?: throw IllegalArgumentException("Invalid recovery review timestamp")
            )
        }
        require(records.map { it.taskId }.toSet().size == records.size) {
            "Duplicate recovery review task IDs are not allowed"
        }
        return records
    }

    private fun encodeTaskId(taskId: String): String {
        val bytes = taskId.toByteArray(StandardCharsets.UTF_8)
        require(bytes.isNotEmpty() && bytes.size <= MAX_TASK_ID_BYTES) {
            "Recovery review task ID is invalid"
        }
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    private fun decodeTaskId(encoded: String): String {
        val bytes = try {
            Base64.getUrlDecoder().decode(encoded)
        } catch (_: IllegalArgumentException) {
            throw IllegalArgumentException("Invalid encoded recovery review task ID")
        }
        require(bytes.isNotEmpty() && bytes.size <= MAX_TASK_ID_BYTES) {
            "Recovery review task ID is invalid"
        }
        val decoded = try {
            StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes))
                .toString()
        } catch (_: java.nio.charset.CharacterCodingException) {
            throw IllegalArgumentException("Recovery review task ID is not valid UTF-8")
        }
        require(decoded.isNotBlank()) { "Recovery review task ID cannot be blank" }
        return decoded
    }
}

internal interface RecoveryReviewStore {
    fun load(): List<RecoveryReviewRecord>
    fun save(records: List<RecoveryReviewRecord>)
}

/** App-private atomic store. Corruption is surfaced and never reset to an empty history. */
internal class AtomicFileRecoveryReviewStore(file: File) : RecoveryReviewStore {
    private val atomicFile = AtomicFile(file)

    @Synchronized
    override fun load(): List<RecoveryReviewRecord> {
        val input = try {
            atomicFile.openRead()
        } catch (_: FileNotFoundException) {
            return emptyList()
        }
        return input.use { stream ->
            val output = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(2048)
            var total = 0
            while (true) {
                val read = stream.read(buffer)
                if (read < 0) break
                total += read
                require(total <= RecoveryReviewCodec.MAX_ENCODED_BYTES) {
                    "Recovery review data exceeds storage limit"
                }
                output.write(buffer, 0, read)
            }
            RecoveryReviewCodec.decode(output.toByteArray())
        }
    }

    @Synchronized
    override fun save(records: List<RecoveryReviewRecord>) {
        val bytes = RecoveryReviewCodec.encode(records)
        val parent = atomicFile.baseFile.parentFile
        require(parent == null || parent.exists() || parent.mkdirs()) {
            "Unable to create recovery review directory"
        }
        var stream: FileOutputStream? = null
        try {
            stream = atomicFile.startWrite()
            stream.write(bytes)
            stream.flush()
            stream.fd.sync()
            atomicFile.finishWrite(stream)
            stream = null
        } catch (failure: Throwable) {
            stream?.let { atomicFile.failWrite(it) }
            throw failure
        }
    }
}

/**
 * Review metadata is accepted only for task IDs present in the caller's authoritative
 * task history. Capacity is fail-closed: reviewed records are never silently evicted.
 */
internal class RecoveryReviewRepository(
    private val store: RecoveryReviewStore,
    private val maxRecords: Int = RecoveryReviewCodec.MAX_RECORDS
) {
    private val records = LinkedHashMap<String, RecoveryReviewRecord>()
    private val knownTaskIds = LinkedHashSet<String>()
    private var initialized = false

    init {
        require(maxRecords in 1..RecoveryReviewCodec.MAX_RECORDS) {
            "Recovery review capacity must be between 1 and the codec limit"
        }
    }

    @Synchronized
    fun initialize(knownTaskIds: Set<String>) {
        if (initialized) {
            require(this.knownTaskIds == knownTaskIds) {
                "Recovery review repository cannot be initialized with different task history"
            }
            return
        }
        require(knownTaskIds.none { it.isBlank() }) { "Known task IDs cannot be blank" }
        val loaded = store.load()
        require(loaded.size <= maxRecords) { "Persisted recovery review history exceeds capacity" }
        require(loaded.map { it.taskId }.toSet().size == loaded.size) {
            "Persisted recovery review history contains duplicate task IDs"
        }
        require(loaded.all { it.taskId in knownTaskIds }) {
            "Recovery review history references an unknown task"
        }
        records.clear()
        loaded.forEach { records[it.taskId] = it }
        this.knownTaskIds.clear()
        this.knownTaskIds.addAll(knownTaskIds)
        initialized = true
    }

    /** Called only after TaskRuntime confirms a persisted NEEDS_ATTENTION snapshot. */
    @Synchronized
    fun registerKnownTask(taskId: String) {
        check(initialized) { "Recovery review repository has not been initialized" }
        require(taskId.isNotBlank()) { "Task ID must not be blank" }
        knownTaskIds.add(taskId)
    }

    /**
     * Snapshot retention consumes this after review initialization. Null is fail-closed:
     * if the secondary store could not be loaded, no terminal snapshot may be evicted.
     */
    @Synchronized
    fun retainedTaskIdsOrNull(): Set<String>? {
        if (!initialized) return null
        return records.keys.toSet()
    }

    @Synchronized
    fun get(taskId: String): RecoveryReviewState {
        check(initialized) { "Recovery review repository has not been initialized" }
        require(taskId in knownTaskIds) { "Unknown task ID" }
        return records[taskId]?.state ?: RecoveryReviewState.NOT_REVIEWED
    }

    @Synchronized
    fun all(): List<RecoveryReviewRecord> {
        check(initialized) { "Recovery review repository has not been initialized" }
        return records.values.toList()
    }

    @Synchronized
    fun put(taskId: String, state: RecoveryReviewState, updatedAtMillis: Long) {
        check(initialized) { "Recovery review repository has not been initialized" }
        require(taskId in knownTaskIds) { "Unknown task ID" }
        val previous = records[taskId]
        require(previous == null || updatedAtMillis >= previous.updatedAtMillis) {
            "Recovery review timestamp cannot move backwards"
        }
        if (previous == null) {
            check(records.size < maxRecords) {
                "Recovery review capacity reached; existing history cannot be evicted"
            }
        }
        val candidate = LinkedHashMap(records)
        candidate[taskId] = RecoveryReviewRecord(taskId, state, updatedAtMillis)
        store.save(candidate.values.toList())
        records.clear()
        records.putAll(candidate)
    }
}


/** Result of initializing secondary review metadata without coupling it to task execution. */
internal data class RecoveryReviewInitialization(
    val ready: Boolean,
    val failureType: String? = null
)

/**
 * Review metadata is optional secondary state. This boundary catches ordinary storage
 * and format failures, but deliberately does not catch VM-fatal Errors.
 */
internal fun initializeRecoveryReviewSafely(
    repository: RecoveryReviewRepository,
    knownTaskIds: Set<String>,
    primarySnapshotStorageReady: Boolean
): RecoveryReviewInitialization {
    if (!primarySnapshotStorageReady) {
        return RecoveryReviewInitialization(
            ready = false,
            failureType = "PrimaryTaskHistoryUnavailable"
        )
    }
    return try {
        repository.initialize(knownTaskIds)
        RecoveryReviewInitialization(ready = true)
    } catch (failure: Exception) {
        RecoveryReviewInitialization(
            ready = false,
            failureType = failure.javaClass.simpleName
        )
    }
}
