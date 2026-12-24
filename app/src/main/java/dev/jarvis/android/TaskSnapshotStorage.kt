package dev.jarvis.android

import android.util.AtomicFile
import java.io.File
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.util.Base64

/** Strict, bounded, versioned codec for privacy-safe task recovery metadata. */
internal object TaskSnapshotCodec {
    const val MAX_SNAPSHOTS = 100
    const val MAX_ENCODED_BYTES = 64 * 1024
    private const val HEADER = "JARVIS_TASK_SNAPSHOT"
    private const val VERSION = 1
    private const val MAX_IDENTIFIER_BYTES = 512

    fun encode(snapshots: List<TaskRecoverySnapshot>): ByteArray {
        require(snapshots.size <= MAX_SNAPSHOTS) { "Too many task snapshots" }
        require(snapshots.map { it.taskId }.toSet().size == snapshots.size) { "Duplicate task IDs are not allowed" }
        val lines = ArrayList<String>(snapshots.size + 1)
        lines += "$HEADER\t$VERSION\t" + snapshots.size
        snapshots.forEach { snapshot ->
            require(snapshot.schemaVersion == VERSION) { "Unsupported snapshot schema" }
            TaskSnapshotInvariants.validateShape(snapshot)
            val dispatch = snapshot.dispatchStartedAtMillis?.toString() ?: "-"
            lines += listOf(
                encodeIdentifier(snapshot.taskId), encodeIdentifier(snapshot.capabilityId),
                snapshot.state.name, snapshot.outcome.name, snapshot.revision.toString(),
                snapshot.createdAtMillis.toString(), snapshot.updatedAtMillis.toString(), dispatch
            ).joinToString("\t")
        }
        val bytes = (lines.joinToString("\n") + "\n").toByteArray(StandardCharsets.UTF_8)
        require(bytes.size <= MAX_ENCODED_BYTES) { "Task snapshot data exceeds storage limit" }
        return bytes
    }

    fun decode(bytes: ByteArray): List<TaskRecoverySnapshot> {
        require(bytes.size <= MAX_ENCODED_BYTES) { "Task snapshot data exceeds storage limit" }
        val text = try {
            StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes))
                .toString()
        } catch (_: java.nio.charset.CharacterCodingException) {
            throw IllegalArgumentException("Task snapshot data is not valid UTF-8")
        }
        require(!text.contains('\u0000')) { "Invalid task snapshot data" }
        val lines = text.split('\n').let { if (it.lastOrNull().isNullOrEmpty()) it.dropLast(1) else it }
        require(lines.isNotEmpty()) { "Missing task snapshot header" }
        val header = lines.first().split('\t')
        require(header.size == 3 && header[0] == HEADER) { "Invalid task snapshot header" }
        require(header[1].toIntOrNull() == VERSION) { "Unsupported task snapshot format version" }
        val count = header[2].toIntOrNull() ?: throw IllegalArgumentException("Invalid task snapshot count")
        require(count in 0..MAX_SNAPSHOTS) { "Invalid task snapshot count" }
        require(lines.size == count + 1) { "Task snapshot count does not match payload" }
        val snapshots = lines.drop(1).map { line ->
            require(line.length <= 2048) { "Task snapshot row is too large" }
            val fields = line.split('\t')
            require(fields.size == 8) { "Invalid task snapshot row" }
            val dispatch = if (fields[7] == "-") null else parseLong(fields[7], "dispatch time")
            TaskRecoverySnapshot(
                taskId = decodeIdentifier(fields[0]), capabilityId = decodeIdentifier(fields[1]),
                state = enumValue(fields[2]), outcome = enumValue(fields[3]),
                revision = parseLong(fields[4], "revision"),
                createdAtMillis = parseLong(fields[5], "creation time"),
                updatedAtMillis = parseLong(fields[6], "update time"),
                dispatchStartedAtMillis = dispatch, schemaVersion = VERSION
            ).also(TaskSnapshotInvariants::validateShape)
        }
        require(snapshots.map { it.taskId }.toSet().size == snapshots.size) { "Duplicate task IDs are not allowed" }
        return snapshots
    }

    private fun encodeIdentifier(value: String): String {
        val bytes = value.toByteArray(StandardCharsets.UTF_8)
        require(bytes.isNotEmpty() && bytes.size <= MAX_IDENTIFIER_BYTES) { "Task snapshot identifier is invalid" }
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    private fun decodeIdentifier(value: String): String {
        val decoded = try { Base64.getUrlDecoder().decode(value) }
        catch (_: IllegalArgumentException) { throw IllegalArgumentException("Invalid encoded task snapshot identifier") }
        require(decoded.isNotEmpty() && decoded.size <= MAX_IDENTIFIER_BYTES) { "Task snapshot identifier is invalid" }
        return String(decoded, StandardCharsets.UTF_8).also { result ->
            require(result.isNotBlank()) { "Task snapshot identifier cannot be blank" }
            require(result.toByteArray(StandardCharsets.UTF_8).contentEquals(decoded)) { "Task snapshot identifier is not valid UTF-8" }
        }
    }

    private fun parseLong(value: String, label: String): Long =
        value.toLongOrNull() ?: throw IllegalArgumentException("Invalid task snapshot $label")

    private inline fun <reified T : Enum<T>> enumValue(value: String): T =
        enumValues<T>().firstOrNull { it.name == value } ?: throw IllegalArgumentException("Unknown task snapshot enum value")
}

/** Durable store contract. Implementations replace the complete snapshot atomically. */
internal interface TaskSnapshotStore {
    fun load(): List<TaskRecoverySnapshot>
    fun save(snapshots: List<TaskRecoverySnapshot>)
}

/** App-private AtomicFile store. Corrupt data is surfaced, never treated as empty history. */
internal class AtomicFileTaskSnapshotStore(file: File) : TaskSnapshotStore {
    private val atomicFile = AtomicFile(file)

    @Synchronized
    override fun load(): List<TaskRecoverySnapshot> {
        val input = try { atomicFile.openRead() } catch (_: FileNotFoundException) { return emptyList() }
        return input.use { stream ->
            val output = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(4096)
            var total = 0
            while (true) {
                val read = stream.read(buffer)
                if (read < 0) break
                total += read
                require(total <= TaskSnapshotCodec.MAX_ENCODED_BYTES) { "Task snapshot data exceeds storage limit" }
                output.write(buffer, 0, read)
            }
            TaskSnapshotCodec.decode(output.toByteArray())
        }
    }

    @Synchronized
    override fun save(snapshots: List<TaskRecoverySnapshot>) {
        val bytes = TaskSnapshotCodec.encode(snapshots)
        val parent = atomicFile.baseFile.parentFile
        require(parent == null || parent.exists() || parent.mkdirs()) { "Unable to create task snapshot directory" }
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
