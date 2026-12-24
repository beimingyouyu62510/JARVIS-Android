package dev.jarvis.android

/**
 * The only capabilities the local runtime may currently dispatch.
 * Definitions are code-owned; plans and future AI output can only request an ID
 * and validated arguments, never provide their own privilege or execution policy.
 */
enum class CapabilityRoute {
    ANDROID_SETTINGS_INTENT,
    INSTALLED_APP_LAUNCHER,
    DEVICE_DIAGNOSTIC,
    ROOT_READ_ONLY_DIAGNOSTIC
}

data class CapabilityDefinition(
    val id: String,
    val route: CapabilityRoute,
    val risk: CapabilityRisk,
    val argumentNames: Set<String> = emptySet(),
    val requiresRoot: Boolean = false,
    val timeoutMillis: Long = 14_000L,
    /** Maximum captured Root output in UTF-16 chars; kept below the local snapshot cap. */
    val maxOutputChars: Int = 14_000,
    val idempotent: Boolean = true
)

data class CapabilityRequest(
    val capabilityId: String,
    val arguments: Map<String, String> = emptyMap()
)

sealed class CapabilityValidation {
    data class Accepted(
        val definition: CapabilityDefinition,
        val arguments: Map<String, String>
    ) : CapabilityValidation()

    data class Rejected(val reason: Reason) : CapabilityValidation()

    enum class Reason {
        UNKNOWN_CAPABILITY,
        ARGUMENT_MISMATCH,
        INVALID_ARGUMENT
    }
}

/**
 * Static, least-privilege registry. Do not register arbitrary shell commands here.
 * Root capabilities are read-only diagnostics and are kept separate from app intents.
 */
object CapabilityRegistry {
    private val definitions = listOf(
        CapabilityDefinition(
            id = "android.settings.open",
            route = CapabilityRoute.ANDROID_SETTINGS_INTENT,
            risk = CapabilityRisk.READ_ONLY
        ),
        CapabilityDefinition(
            id = "app.launch",
            route = CapabilityRoute.INSTALLED_APP_LAUNCHER,
            risk = CapabilityRisk.READ_ONLY,
            argumentNames = setOf("label")
        ),
        CapabilityDefinition(
            id = "device.report",
            route = CapabilityRoute.DEVICE_DIAGNOSTIC,
            risk = CapabilityRisk.READ_ONLY,
            requiresRoot = true
        ),
        CapabilityDefinition(
            id = "root.status",
            route = CapabilityRoute.ROOT_READ_ONLY_DIAGNOSTIC,
            risk = CapabilityRisk.READ_ONLY,
            requiresRoot = true
        ),
        CapabilityDefinition(
            id = "kernelsu.modules",
            route = CapabilityRoute.ROOT_READ_ONLY_DIAGNOSTIC,
            risk = CapabilityRisk.READ_ONLY,
            requiresRoot = true
        ),
        CapabilityDefinition(
            id = "system.logcat.capture",
            route = CapabilityRoute.ROOT_READ_ONLY_DIAGNOSTIC,
            risk = CapabilityRisk.SENSITIVE_ACTION,
            requiresRoot = true,
            timeoutMillis = 120_000L,
            // 192 Ki chars leaves headroom below AppLogger's 256 Ki-char snapshot limit.
            maxOutputChars = 192 * 1024
        )
    ).associateBy { it.id }

    fun all(): List<CapabilityDefinition> = definitions.values.sortedBy { it.id }

    fun find(id: String): CapabilityDefinition? = definitions[id]

    fun validate(request: CapabilityRequest): CapabilityValidation {
        val definition = definitions[request.capabilityId]
            ?: return CapabilityValidation.Rejected(
                CapabilityValidation.Reason.UNKNOWN_CAPABILITY
            )

        if (request.arguments.keys != definition.argumentNames) {
            return CapabilityValidation.Rejected(
                CapabilityValidation.Reason.ARGUMENT_MISMATCH
            )
        }

        val normalized = request.arguments.mapValues { (_, value) -> value.trim() }
        if (definition.argumentNames.contains("label")) {
            val label = normalized["label"].orEmpty()
            if (label.length !in 2..64 || label.any { it.isISOControl() }) {
                return CapabilityValidation.Rejected(
                    CapabilityValidation.Reason.INVALID_ARGUMENT
                )
            }
        }

        return CapabilityValidation.Accepted(definition, normalized)
    }
}
