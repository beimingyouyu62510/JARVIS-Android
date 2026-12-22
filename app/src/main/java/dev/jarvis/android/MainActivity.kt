package dev.jarvis.android

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

class MainActivity : Activity() {
    private lateinit var output: TextView
    private val busy = AtomicBoolean(false)
    private val worker = Executors.newSingleThreadExecutor()
    private val buttons = mutableListOf<Button>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(8, 18, 34)
        window.navigationBarColor = Color.rgb(8, 18, 34)

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 24)
            setBackgroundColor(Color.rgb(8, 18, 34))
        }
        page.addView(TextView(this).apply {
            text = "JARVIS / ANDROID"
            textSize = 24f
            setTextColor(Color.rgb(110, 190, 255))
        })
        page.addView(TextView(this).apply {
            text = "V0.1.1 • bounded, read-only diagnostics"
            textSize = 12f
            setTextColor(Color.LTGRAY)
            setPadding(0, 8, 0, 22)
        })
        output = TextView(this).apply {
            text = "Ready. V0.1.1 diagnostics are read-only."
            textSize = 13f
            setTextColor(Color.rgb(220, 235, 250))
            setPadding(14, 14, 14, 14)
            setBackgroundColor(Color.rgb(17, 34, 54))
            setTextIsSelectable(true)
        }
        page.addView(makeButton("CHECK ROOT") { runDiagnostic("root") })
        page.addView(makeButton("DEVICE + BATTERY REPORT") { runDiagnostic("report") })
        page.addView(makeButton("KERNELSU MODULE STATUS") { runDiagnostic("module") })
        page.addView(output, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = 18 })
        setContentView(ScrollView(this).apply {
            isFillViewport = true
            addView(page)
        })
    }

    private fun makeButton(label: String, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            isAllCaps = false
            setOnClickListener { action() }
            buttons.add(this)
        }

    private fun runDiagnostic(kind: String) {
        if (!busy.compareAndSet(false, true)) return
        buttons.forEach { it.isEnabled = false }
        output.text = "Running $kind diagnostic (20-second limit)…"
        worker.execute {
            val result = try { executeRoot(scriptFor(kind)) }
            catch (e: Exception) { "Diagnostic failed: ${e.javaClass.simpleName}: ${e.message ?: "no details"}" }
            runOnUiThread {
                if (!isFinishing && !isDestroyed) {
                    output.text = result
                    buttons.forEach { it.isEnabled = true }
                }
                busy.set(false)
            }
        }
    }

    private fun scriptFor(kind: String): String = when (kind) {
        "root" -> "id; if command -v ksud >/dev/null 2>&1; then ksud -V 2>&1; else echo 'ksud not found in PATH'; fi"
        "module" -> """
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
        else -> """
            echo '=== DEVICE ==='
            getprop ro.product.model
            getprop ro.build.version.release
            getprop ro.build.fingerprint
            echo '=== KERNEL ==='
            uname -a
            echo '=== BATTERY SUPPLIES ==='
            found=0
            for d in /sys/class/power_supply/*; do
              [ -r "${'$'}d/type" ] || continue
              type=$(cat "${'$'}d/type" 2>/dev/null)
              [ "${' || continue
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
    }

    private fun executeRoot(script: String): String {
        var process: Process? = null
        return try {
            process = ProcessBuilder("su", "-c", script).redirectErrorStream(true).start()
            val captured = StringBuilder()
            val reader = Thread {
                BufferedReader(InputStreamReader(process.inputStream)).use { stream ->
                    while (true) {
                        val line = stream.readLine() ?: break
                        if (captured.length < 16000) captured.append(line).append('\\n')
                    }
                }
            }
            reader.start()
            val completed = process.waitFor(20, TimeUnit.SECONDS)
            if (!completed) {
                process.destroy()
                if (!process.waitFor(1, TimeUnit.SECONDS)) process.destroyForcibly()
                reader.join(1000)
                "Root command timed out after 20 seconds. Check KernelSU authorization or command availability."
            } else {
                reader.join(1000)
                "exit=${process.exitValue()}\n\n${captured.toString().take(14000)}"
            }
        } catch (e: InterruptedException) {
            process?.destroyForcibly()
            Thread.currentThread().interrupt()
            "Diagnostic cancelled."
        } catch (e: Exception) {
            process?.destroyForcibly()
            "Root command failed: ${e.javaClass.simpleName}: ${e.message ?: "no details"}\n\nCheck KernelSU Next authorization."
        }
    }

    override fun onDestroy() {
        worker.shutdownNow()
        super.onDestroy()
    }
}}type" = Battery ] || continue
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
    }

    private fun executeRoot(script: String): String {
        var process: Process? = null
        return try {
            process = ProcessBuilder("su", "-c", script).redirectErrorStream(true).start()
            val completed = process.waitFor(20, TimeUnit.SECONDS)
            if (!completed) {
                process.destroy()
                if (!process.waitFor(1, TimeUnit.SECONDS)) process.destroyForcibly()
                "Root command timed out after 20 seconds. Check KernelSU authorization or command availability."
            } else {
                val text = BufferedReader(InputStreamReader(process.inputStream)).use { it.readText() }
                "exit=${process.exitValue()}\n\n${text.take(14000)}"
            }
        } catch (e: InterruptedException) {
            process?.destroyForcibly()
            Thread.currentThread().interrupt()
            "Diagnostic cancelled."
        } catch (e: Exception) {
            process?.destroyForcibly()
            "Root command failed: ${e.javaClass.simpleName}: ${e.message ?: "no details"}\n\nCheck KernelSU Next authorization."
        }
    }

    override fun onDestroy() {
        worker.shutdownNow()
        super.onDestroy()
    }
}