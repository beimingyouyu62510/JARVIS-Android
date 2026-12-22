package dev.jarvis.android

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.BufferedReader
import java.io.InputStreamReader

class MainActivity : Activity() {
    private lateinit var output: TextView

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
            text = "V0.1 • KernelSU-compatible read-only diagnostics"
            textSize = 12f
            setTextColor(Color.LTGRAY)
            setPadding(0, 8, 0, 22)
        })
        output = TextView(this).apply {
            text = "Ready. Diagnostics are read-only in V0.1."
            textSize = 13f
            setTextColor(Color.rgb(220, 235, 250))
            setPadding(14, 14, 14, 14)
            setBackgroundColor(Color.rgb(17, 34, 54))
        }
        page.addView(makeButton("CHECK ROOT") { runDiagnostic("root") })
        page.addView(makeButton("DEVICE + BATTERY REPORT") { runDiagnostic("report") })
        page.addView(makeButton("KERNELSU MODULE STATUS") { runDiagnostic("module") })
        page.addView(output, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(ScrollView(this).apply { addView(page) })
    }

    private fun makeButton(label: String, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            isAllCaps = false
            setOnClickListener { action() }
        }

    private fun runDiagnostic(kind: String) {
        output.text = "Running $kind diagnostic…"
        Thread {
            val script = when (kind) {
                "root" -> "id; command -v ksud >/dev/null 2>&1 && ksud -V 2>&1 || echo 'ksud not found in PATH'"
                "module" -> "if [ -d /data/adb/modules ]; then ls -1 /data/adb/modules 2>&1; else echo 'KernelSU module directory unavailable'; fi"
                else -> """
                    echo '=== DEVICE ==='
                    getprop ro.product.model
                    getprop ro.build.version.release
                    getprop ro.build.fingerprint
                    echo '=== KERNEL ==='
                    uname -a
                    echo '=== BATTERY ==='
                    for f in capacity voltage_now current_now temp charge_counter charge_full charge_full_design cycle_count status; do
                      p="/sys/class/power_supply/battery/${'f"}f"
                      [ -r "${'p" ] && echo "${'$' }f=${'$' }(cat "${'$' }p")"}p" ] && echo "${'f=${'$' }(cat "${'$' }p")"}f=${'(cat "${'$' }p")"}(cat "${'p")"}p")"
                    done
                    echo '=== MEMORY ==='
                    head -n 8 /proc/meminfo
                    echo '=== STORAGE ==='
                    df -h /data
                """.trimIndent()
            }
            val result = executeRoot(script)
            runOnUiThread { output.text = result }
        }.start()
    }

    private fun executeRoot(script: String): String {
        return try {
            val process = ProcessBuilder("su", "-c", script).redirectErrorStream(true).start()
            val text = BufferedReader(InputStreamReader(process.inputStream)).use { it.readText() }
            val code = process.waitFor()
            "exit=$code\n\n$text".take(16000)
        } catch (e: Exception) {
            "Root command failed: ${e.javaClass.simpleName}: ${e.message}\n\nCheck KernelSU Next authorization."
        }
    }
}
 }f=${'
                    done
                    echo '=== MEMORY ==='
                    head -n 8 /proc/meminfo
                    echo '=== STORAGE ==='
                    df -h /data
                """.trimIndent()
            }
            val result = executeRoot(script)
            runOnUiThread { output.text = result }
        }.start()
    }

    private fun executeRoot(script: String): String {
        return try {
            val process = ProcessBuilder("su", "-c", script).redirectErrorStream(true).start()
            val text = BufferedReader(InputStreamReader(process.inputStream)).use { it.readText() }
            val code = process.waitFor()
            "exit=$code\n\n$text".take(16000)
        } catch (e: Exception) {
            "Root command failed: ${e.javaClass.simpleName}: ${e.message}\n\nCheck KernelSU Next authorization."
        }
    }
}
 }(cat "${'
                    done
                    echo '=== MEMORY ==='
                    head -n 8 /proc/meminfo
                    echo '=== STORAGE ==='
                    df -h /data
                """.trimIndent()
            }
            val result = executeRoot(script)
            runOnUiThread { output.text = result }
        }.start()
    }

    private fun executeRoot(script: String): String {
        return try {
            val process = ProcessBuilder("su", "-c", script).redirectErrorStream(true).start()
            val text = BufferedReader(InputStreamReader(process.inputStream)).use { it.readText() }
            val code = process.waitFor()
            "exit=$code\n\n$text".take(16000)
        } catch (e: Exception) {
            "Root command failed: ${e.javaClass.simpleName}: ${e.message}\n\nCheck KernelSU Next authorization."
        }
    }
}
 }p")"}p" ] && echo "${'f=${'
                    done
                    echo '=== MEMORY ==='
                    head -n 8 /proc/meminfo
                    echo '=== STORAGE ==='
                    df -h /data
                """.trimIndent()
            }
            val result = executeRoot(script)
            runOnUiThread { output.text = result }
        }.start()
    }

    private fun executeRoot(script: String): String {
        return try {
            val process = ProcessBuilder("su", "-c", script).redirectErrorStream(true).start()
            val text = BufferedReader(InputStreamReader(process.inputStream)).use { it.readText() }
            val code = process.waitFor()
            "exit=$code\n\n$text".take(16000)
        } catch (e: Exception) {
            "Root command failed: ${e.javaClass.simpleName}: ${e.message}\n\nCheck KernelSU Next authorization."
        }
    }
}
 }(cat "${'
                    done
                    echo '=== MEMORY ==='
                    head -n 8 /proc/meminfo
                    echo '=== STORAGE ==='
                    df -h /data
                """.trimIndent()
            }
            val result = executeRoot(script)
            runOnUiThread { output.text = result }
        }.start()
    }

    private fun executeRoot(script: String): String {
        return try {
            val process = ProcessBuilder("su", "-c", script).redirectErrorStream(true).start()
            val text = BufferedReader(InputStreamReader(process.inputStream)).use { it.readText() }
            val code = process.waitFor()
            "exit=$code\n\n$text".take(16000)
        } catch (e: Exception) {
            "Root command failed: ${e.javaClass.simpleName}: ${e.message}\n\nCheck KernelSU Next authorization."
        }
    }
}
 }p")"}f=${'(cat "${'
                    done
                    echo '=== MEMORY ==='
                    head -n 8 /proc/meminfo
                    echo '=== STORAGE ==='
                    df -h /data
                """.trimIndent()
            }
            val result = executeRoot(script)
            runOnUiThread { output.text = result }
        }.start()
    }

    private fun executeRoot(script: String): String {
        return try {
            val process = ProcessBuilder("su", "-c", script).redirectErrorStream(true).start()
            val text = BufferedReader(InputStreamReader(process.inputStream)).use { it.readText() }
            val code = process.waitFor()
            "exit=$code\n\n$text".take(16000)
        } catch (e: Exception) {
            "Root command failed: ${e.javaClass.simpleName}: ${e.message}\n\nCheck KernelSU Next authorization."
        }
    }
}
 }p")"}(cat "${'p")"}p")"
                    done
                    echo '=== MEMORY ==='
                    head -n 8 /proc/meminfo
                    echo '=== STORAGE ==='
                    df -h /data
                """.trimIndent()
            }
            val result = executeRoot(script)
            runOnUiThread { output.text = result }
        }.start()
    }

    private fun executeRoot(script: String): String {
        return try {
            val process = ProcessBuilder("su", "-c", script).redirectErrorStream(true).start()
            val text = BufferedReader(InputStreamReader(process.inputStream)).use { it.readText() }
            val code = process.waitFor()
            "exit=$code\n\n$text".take(16000)
        } catch (e: Exception) {
            "Root command failed: ${e.javaClass.simpleName}: ${e.message}\n\nCheck KernelSU Next authorization."
        }
    }
}
