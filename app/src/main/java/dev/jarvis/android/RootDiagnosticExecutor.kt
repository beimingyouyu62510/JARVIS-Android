package dev.jarvis.android

import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

/** Fixed, code-owned read-only scripts. Never accepts caller-provided shell text. */
internal object RootDiagnosticScripts {
    fun forCapability(capabilityId: String): String? = when (capabilityId) {
        "root.status" -> "id; if command -v ksud >/dev/null 2>&1; then ksud -V 2>&1; else echo 'ksud not found in PATH'; fi"
        "system.logcat.capture" -> "logcat -b all -d -t 500 -v threadtime"
        "kernelsu.modules" -> """
            echo '=== KERNELSU MODULES ==='
            if [ -d /data/adb/modules ]; then
              for d in /data/adb/modules/*; do
                [ -d "${'$'}d" ] || continue
                name=$(basename "${'$'}d")
                state=enabled
                [ -e "${'$'}d/disable" ] && state=disabled
                [ -e "${'$'}d/remove" ] && state=pending-remove
                prop="${'$'}d/module.prop"
                title=$(sed -n 's/^name=//p' "${'$'}prop" 2>/dev/null | head -n 1)
                [ -n "${'$'}title" ] || title="${'$'}name"
                echo "${'$'}title [${'$'}name]: ${'$'}state"
              done
            else
              echo 'KernelSU module directory unavailable'
            fi
            echo '=== JARVIS MODULE STATUS ==='
            if [ -r /data/adb/jarvis/module-status.txt ]; then cat /data/adb/jarvis/module-status.txt; else echo 'No JARVIS module status marker'; fi
        """.trimIndent()
        "device.report" -> """
            echo '=== DEVICE ==='
            getprop ro.product.model
            getprop ro.build.version.release
            echo '=== KERNEL ==='
            uname -a
            echo '=== BATTERY SUPPLIES ==='
            found=0
            for d in /sys/class/power_supply/*; do
              [ -r "${'$'}d/type" ] || continue
              type=$(cat "${'$'}d/type" 2>/dev/null)
              [ "${'$'}type" = Battery ] || continue
              found=1
              echo "[$(basename "${'$'}d")]"
              for f in capacity voltage_now current_now temp charge_counter charge_full charge_full_design cycle_count status health; do
                p="${'$'}d/${'$'}f"
                if [ -r "${'$'}p" ]; then echo "${'$'}f=$(cat "${'$'}p" 2>/dev/null)"; fi
              done
            done
            [ "${'$'}found" = 1 ] || echo 'No readable battery supply node found'
            echo '=== MEMORY ==='
            head -n 8 /proc/meminfo
            echo '=== STORAGE ==='
            df -h /data
        """.trimIndent()
        else -> null
    }
}

/** Android's Root process boundary, isolated from the Activity/UI layer. */
internal object RootCommandExecutor {
    private val activeProcess = AtomicReference<Process?>(null)
    private val cancellationRequested = AtomicBoolean(false)

    /** Requests cancellation of the currently running Root diagnostic, if any. */
    fun cancelActive(): Boolean {
        val running = activeProcess.get() ?: return false
        cancellationRequested.set(true)
        running.destroy()
        return true
    }

    fun executeDiagnostic(
        capabilityId: String,
        timeoutMillis: Long = 20_000,
        maxOutputChars: Int = 14_000,
        onStarted: (() -> Unit)? = null,
        isCancellationRequested: () -> Boolean = { false }
    ): RootCommandResult {
        cancellationRequested.set(false)
        val script = RootDiagnosticScripts.forCapability(capabilityId)
            ?: return RootCommandResult.Failed("UnknownCapability", "No fixed Root script registered")
        return executeFixedScript(script, timeoutMillis, maxOutputChars, onStarted, isCancellationRequested)
    }

    fun executeRootPreflight(
        timeoutMillis: Long,
        isCancellationRequested: () -> Boolean = { false }
    ): RootCommandResult =
        executeFixedScript("id -u", timeoutMillis, 128, null, isCancellationRequested)

    private fun executeFixedScript(
        script: String,
        timeoutMillis: Long,
        maxOutputChars: Int,
        onStarted: (() -> Unit)?,
        isCancellationRequested: () -> Boolean = { false }
    ): RootCommandResult {
        var process: Process? = null
        return try {
            if (isCancellationRequested()) return RootCommandResult.Cancelled()
            val runningProcess = ProcessBuilder("su", "-c", script)
                .redirectErrorStream(true)
                .start()
            process = runningProcess
            activeProcess.set(runningProcess)
            onStarted?.invoke()
            val captured = StringBuilder()
            val truncated = AtomicBoolean(false)
            val reader = Thread({
                BufferedReader(InputStreamReader(runningProcess.inputStream)).use { stream ->
                    while (true) {
                        val line = stream.readLine() ?: break
                        synchronized(captured) {
                            val remaining = maxOutputChars - captured.length
                            if (remaining > 0) {
                                val value = line + '\n'
                                captured.append(value.take(remaining))
                                if (value.length > remaining) truncated.set(true)
                            } else truncated.set(true)
                        }
                    }
                }
            }, "JARVIS-RootOutput").apply { isDaemon = true }
            reader.start()
            val deadlineNanos = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMillis)
            var completed = false
            while (!completed && !cancellationRequested.get() && !isCancellationRequested()) {
                val remainingNanos = deadlineNanos - System.nanoTime()
                if (remainingNanos <= 0L) break
                completed = runningProcess.waitFor(
                    minOf(TimeUnit.NANOSECONDS.toMillis(remainingNanos).coerceAtLeast(1L), 100L),
                    TimeUnit.MILLISECONDS
                )
            }
            if (cancellationRequested.get() || isCancellationRequested()) {
                runningProcess.destroy()
                if (!runningProcess.waitFor(1, TimeUnit.SECONDS)) runningProcess.destroyForcibly()
                try { runningProcess.inputStream.close() } catch (_: Exception) { }
                reader.join(500)
                val partialOutput = synchronized(captured) { captured.toString() }
                RootCommandResult.Cancelled(partialOutput)
            } else if (!completed) {
                runningProcess.destroy()
                if (!runningProcess.waitFor(1, TimeUnit.SECONDS)) runningProcess.destroyForcibly()
                try { runningProcess.inputStream.close() } catch (_: Exception) { }
                reader.join(500)
                val partialOutput = synchronized(captured) { captured.toString() }
                AppLogger.warn("root_command_timeout", "Root command exceeded time limit", mapOf(
                    "timeout_ms" to timeoutMillis.toString(),
                    "partial_output_chars" to partialOutput.length.toString()
                ))
                RootCommandResult.TimedOut(timeoutMillis, partialOutput)
            } else {
                reader.join(1500)
                if (reader.isAlive) {
                    try { runningProcess.inputStream.close() } catch (_: Exception) { }
                    reader.join(500)
                }
                val output = synchronized(captured) { captured.toString() }
                val wasTruncated = truncated.get() || reader.isAlive
                val exitCode = runningProcess.exitValue()
                AppLogger.info("root_command_completed", "Root command completed", mapOf(
                    "exit_code" to exitCode.toString(),
                    "output_chars" to output.length.toString(),
                    "output_truncated" to wasTruncated.toString()
                ))
                RootCommandResult.Completed(exitCode, output, wasTruncated)
            }
        } catch (e: InterruptedException) {
            process?.destroyForcibly()
            Thread.currentThread().interrupt()
            AppLogger.warn("root_command_interrupted", "Root command was interrupted")
            RootCommandResult.Interrupted()
        } catch (e: Exception) {
            process?.destroyForcibly()
            AppLogger.error("root_command_failed", "Root command failed", mapOf(
                "exception" to e.javaClass.simpleName, "message" to (e.message ?: "no details")
            ))
            RootCommandResult.Failed(e.javaClass.simpleName, e.message ?: "no details")
        } finally {
            activeProcess.set(null)
            cancellationRequested.set(false)
        }
    }
}
