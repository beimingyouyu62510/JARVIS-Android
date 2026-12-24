package dev.jarvis.android

/**
 * Immutable, code-owned workflow catalog.
 *
 * Production starts empty: a workflow becomes available only when a reviewed definition is
 * added to this source. There is deliberately no runtime/provider registration API.
 */
internal class AccessibilityWorkflowRegistry private constructor(
    definitions: Collection<Definition>
) {
    internal data class Definition(
        val workflowId: String,
        val targetPackage: String,
        val appVersionCode: Long,
        val allowedOperationIds: Set<String>,
        val postconditionIdsByOperation: Map<String, String>,
        val sessionTtlMillis: Long = DEFAULT_SESSION_TTL_MILLIS,
        val maxActions: Int = DEFAULT_MAX_ACTIONS
    )

    private val definitionsById: Map<String, Definition> = run {
        require(definitions.map { it.workflowId }.distinct().size == definitions.size) {
            "Accessibility workflow IDs must be unique"
        }
        definitions.forEach(::validateDefinition)
        definitions.associate { definition ->
            definition.workflowId to definition.copy(
                allowedOperationIds = definition.allowedOperationIds.toSet(),
                postconditionIdsByOperation = definition.postconditionIdsByOperation.toMap()
            )
        }
    }

    internal fun resolve(
        workflowId: String,
        targetPackage: String,
        appVersionCode: Long
    ): AccessibilityWorkflowBinding? {
        val definition = definitionsById[workflowId] ?: return null
        if (definition.targetPackage != targetPackage ||
            definition.appVersionCode != appVersionCode
        ) return null

        return AccessibilityWorkflowBinding(
            workflowId = definition.workflowId,
            targetPackage = definition.targetPackage,
            appVersionCode = definition.appVersionCode,
            allowedOperationIds = definition.allowedOperationIds,
            postconditionIdsByOperation = definition.postconditionIdsByOperation,
            sessionTtlMillis = definition.sessionTtlMillis,
            maxActions = definition.maxActions
        )
    }

    private fun validateDefinition(definition: Definition) {
        require(isIdentifier(definition.workflowId)) { "Invalid workflow ID" }
        require(isPackageName(definition.targetPackage)) { "Invalid target package" }
        require(definition.appVersionCode > 0L) { "Invalid app version" }
        require(definition.allowedOperationIds.isNotEmpty()) { "Workflow must declare an operation" }
        require(definition.allowedOperationIds.all(::isIdentifier)) { "Invalid operation ID" }
        require(definition.postconditionIdsByOperation.keys == definition.allowedOperationIds) { "Every operation must declare exactly one postcondition" }
        require(definition.postconditionIdsByOperation.values.all(::isIdentifier)) { "Invalid postcondition ID" }
        require(definition.sessionTtlMillis in 1L..MAX_SESSION_TTL_MILLIS) { "Invalid session TTL" }
        require(definition.maxActions in 1..MAX_ACTIONS) { "Invalid action budget" }
    }

    private fun isIdentifier(value: String): Boolean =
        value.length in 1..64 && value.first().isLetter() &&
            value.all { it.isLetterOrDigit() || it == '.' || it == '_' || it == '-' }

    private fun isPackageName(value: String): Boolean =
        value.length in 3..255 && value.split('.').size >= 2 &&
            value.split('.').all { part -> part.isNotEmpty() && part.first().isLetter() &&
                part.all { it.isLetterOrDigit() || it == '_' } }

    companion object {
        const val DEFAULT_SESSION_TTL_MILLIS = 15_000L
        const val MAX_SESSION_TTL_MILLIS = 60_000L
        const val DEFAULT_MAX_ACTIONS = 1
        const val MAX_ACTIONS = 3

        /** The shipped catalog remains empty until a real, reviewed workflow is selected. */
        fun production(): AccessibilityWorkflowRegistry = AccessibilityWorkflowRegistry(emptyList())

        /** Test-only seam; never used by TaskRuntime or populated from provider data. */
        internal fun forTesting(
            definitions: Collection<Definition>
        ): AccessibilityWorkflowRegistry = AccessibilityWorkflowRegistry(definitions)
    }
}
