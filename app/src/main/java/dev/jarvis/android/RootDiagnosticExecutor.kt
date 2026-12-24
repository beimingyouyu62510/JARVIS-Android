package dev.jarvis.android

import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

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
    private val invocationGate = RootInvocationGate()

    /** Requests cancellation of the current Root operation, including the pre-start window. */
    fun cancelActive(): Boolean = invocationGate.cancelActive()

    fun executeDiagnostic(
        capabilityId: String,
        timeoutMillis: Long = 20_000,
        maxOutputChars: Int = 14_000,
        onStarted: (() -> Unit)? = null,
        isCancellationRequested: () -> Boolean = { false }
    ): RootCommandResult {
        val script = RootDiagnosticScripts.forCapability(capabilityId)
            ?: return RootCommandResult.Failed("UnknownCapability", "No fixed Root script registered")
        return withInvocation { invocation ->
            executeFixedScript(script, timeoutMillis, maxOutputChars, onStarted, isCancellationRequested, invocation)
        }
    }

    fun executeRootPreflight(
        timeoutMillis: Long,
        isCancellationRequested: () -> Boolean = { false }
    ): RootCommandResult = withInvocation { invocation ->
        executeFixedScript("id -u", timeoutMillis, 128, null, isCancellationRequested, invocation)
    }

    private fun withInvocation(
        block: (RootInvocationGate.Invocation) -> RootCommandResult
    ): RootCommandResult {
        val invocation = invocationGate.tryAcquire()
            ?: return RootCommandResult.Failed("Busy", "Another Root operation is already active")
        return try {
            block(invocation)
        } finally {
            invocationGate.release(invocation)
        }
    }

    private fun executeFixedScript(
        script: String,
        timeoutMillis: Long,
        maxOutputChars: Int,
        onStarted: (() -> Unit)?,
        isCancellationRequested: () -> Boolean,
        invocation: RootInvocationGate.Invocation
    ): RootCommandResult {
        var process: Process? = null
        var reader: Thread? = null
        val capture = RootOutputCapture(maxOutputChars)

        fun output(): String = capture.output()
        fun stopProcess(running: Process) {
            try {
                running.destroy()
                if (!running.waitFor(1, TimeUnit.SECONDS)) {
                    running.destroyForcibly()
                    running.waitFor(1, TimeUnit.SECONDS)
                }
            } catch (_: InterruptedException) {
                try { running.destroyForcibly() } catch (_: Exception) { }
                Thread.currentThread().interrupt()
            } catch (_: Exception) {
                try { running.destroyForcibly() } catch (_: Exception) { }
            }
        }
        fun closeReader(running: Process) {
            try { running.inputStream.close() } catch (_: Exception) { }
            reader?.let {
                try { it.join(500) } catch (e: InterruptedException) { Thread.currentThread().interrupt() }
            }
        }

        return try {
            if (invocation.isCancellationRequested() || isCancellationRequested()) {
                return RootCommandResult.Cancelled()
            }
            val runningProcess = ProcessBuilder("su", "-c", script)
                .redirectErrorStream(true)
                .start()
            process = runningProcess
            invocation.attachProcess(runningProcess)
            if (invocation.isCancellationRequested() || isCancellationRequested()) {
                stopProcess(runningProcess)
                return RootCommandResult.Cancelled()
            }
            onStarted?.invoke()

            reader = Thread({
                capture.read(InputStreamReader(runningProcess.inputStream))
            }, "JARVIS-RootOutput").apply { isDaemon = true }
            reader?.start()

            val deadlineNanos = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMillis.coerceAtLeast(1))
            var completed = false
            while (!completed && !invocation.isCancellationRequested() && !isCancellationRequested()) {
                // A dead reader can fill the process pipe and keep the child alive forever.
                // Stop it promptly rather than waiting for the command timeout.
                capture.commandFailureResult()?.let { readerResult ->
                    stopProcess(runningProcess)
                    closeReader(runningProcess)
                    capture.throwIfFatalError()
                    return readerResult
                }
                val remainingNanos = deadlineNanos - System.nanoTime()
                if (remainingNanos <= 0L) break
                completed = runningProcess.waitFor(
                    minOf(TimeUnit.NANOSECONDS.toMillis(remainingNanos).coerceAtLeast(1L), 100L),
                    TimeUnit.MILLISECONDS
                )
            }

            if (invocation.isCancellationRequested() || isCancellationRequested()) {
                stopProcess(runningProcess)
                closeReader(runningProcess)
                capture.throwIfFatalError()
                RootCommandResult.Cancelled(output())
            } else if (!completed) {
                stopProcess(runningProcess)
                closeReader(runningProcess)
                capture.throwIfFatalError()
                AppLogger.warn("root_command_timeout", "Root command exceeded time limit", mapOf(
                    "timeout_ms" to timeoutMillis.toString(),
                    "partial_output_chars" to output().length.toString()
                ))
                RootCommandResult.TimedOut(timeoutMillis, output())
            } else {
                reader?.join(1500)
                if (reader?.isAlive == true) {
                    capture.markIncomplete()
                    closeReader(runningProcess)
                }
                val resultOutput = output()
                capture.commandFailureResult()?.let { return it }
                capture.throwIfFatalError()
                val wasTruncated = capture.isIncomplete() || reader?.isAlive == true
                val exitCode = runningProcess.exitValue()
                AppLogger.info("root_command_completed", "Root command completed", mapOf(
                    "exit_code" to exitCode.toString(),
                    "output_chars" to resultOutput.length.toString(),
                    "output_truncated" to wasTruncated.toString()
                ))
                if (capture.failure() != null) {
                    AppLogger.warn("root_output_reader_failed", "Root output reader failed; result requires attention", mapOf(
                        "exception" to capture.failure()!!.javaClass.simpleName
                    ))
                }
                RootCommandResult.Completed(exitCode, resultOutput, wasTruncated)
            }
        } catch (e: InterruptedException) {
            process?.let { stopProcess(it); closeReader(it) }
            Thread.currentThread().interrupt()
            AppLogger.warn("root_command_interrupted", "Root command was interrupted")
            RootCommandResult.Interrupted(output())
        } catch (e: Exception) {
            process?.let { stopProcess(it); closeReader(it) }
            AppLogger.error("root_command_failed", "Root command failed", mapOf(
                "exception" to e.javaClass.simpleName, "message" to (e.message ?: "no details")
            ))
            RootCommandResult.Failed(e.javaClass.simpleName, e.message ?: "no details")
        } finally {
            process?.let {
                if (it.isAlive) stopProcess(it)
                closeReader(it)
                invocation.detachProcess(it)
            }
            // Also propagate fatal reader errors on interruption/exceptional exits.
            capture.throwIfFatalError()
        }
    }
}
