package com.hydrachat.app.ai

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class PromptFile(
    val guardrails: List<String>,
    val nudgeTask: List<String>,
    val chatTask: List<String>,
    val personas: Map<String, List<String>>,
)

/** Gemini system instructions built from assets/prompts.json; the backend builds its prompts from the same file. */
class PromptLibrary(load: () -> String) {
    private val prompts: PromptFile by lazy { Json { ignoreUnknownKeys = true }.decodeFromString<PromptFile>(load()) }

    fun personaIds(): Set<String> = prompts.personas.keys

    fun nudgeInstruction(personaId: String): String = compose(personaId, prompts.nudgeTask)

    fun chatInstruction(personaId: String): String = compose(personaId, prompts.chatTask)

    /** Throws IllegalArgumentException for an unknown persona, which the Gemini callers turn into a failed result. */
    private fun compose(personaId: String, task: List<String>): String {
        val persona = requireNotNull(prompts.personas[personaId]) { "No prompt for persona $personaId" }
        return listOf(prompts.guardrails, persona, task).joinToString(SECTION_SEPARATOR) { it.joinToString("\n") }
    }

    companion object {
        private const val ASSET_NAME = "prompts.json"
        private const val SECTION_SEPARATOR = "\n\n"

        fun fromAssets(context: Context): PromptLibrary =
            PromptLibrary { context.assets.open(ASSET_NAME).bufferedReader().use { it.readText() } }
    }
}
