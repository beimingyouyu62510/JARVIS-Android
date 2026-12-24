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
        val allowedOperationIds: Set<String>
    )

    private val definitionsById: Map<String, Definition> = run {
        require(definitions.map { it.workflowId }.distinct().size == definitions.size) {
            "Accessibility workflow IDs must be unique"
        }
        definitions.associate { definition ->
            definition.workflowId to definition.copy(
                allowedOperationIds = definition.allowedOperationIds.toSet()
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
            allowedOperationIds = definition.allowedOperationIds
        )
    }

    companion object {
        /** The shipped catalog remains empty until a real, reviewed workflow is selected. */
        fun production(): AccessibilityWorkflowRegistry = AccessibilityWorkflowRegistry(emptyList())

        /** Test-only seam; never used by TaskRuntime or populated from provider data. */
        internal fun forTesting(
            definitions: Collection<Definition>
        ): AccessibilityWorkflowRegistry = AccessibilityWorkflowRegistry(definitions)
    }
}
