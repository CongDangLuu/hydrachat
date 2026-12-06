package com.hydrachat.app.ai

import com.hydrachat.app.domain.Persona
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Every persona needs a Gemini prompt and a full offline library, or it silently falls back to generic lines. */
class PersonaContentTest {
    // Unit tests run from the module directory.
    private val prompts = PromptLibrary { File("src/main/assets/prompts.json").readText() }
    private val offline = Json.parseToJsonElement(File("src/main/assets/offline_lines.json").readText()).jsonObject
    private val personaIds = Persona.entries.map { it.id }.toSet()

    @Test
    fun everyPersonaHasExactlyOnePrompt() {
        assertEquals(personaIds, prompts.personaIds())
    }

    @Test
    fun instructionPutsGuardrailsFirstAndTaskLast() {
        Persona.entries.forEach { persona ->
            val nudge = prompts.nudgeInstruction(persona.id)
            val chat = prompts.chatInstruction(persona.id)
            assertTrue(nudge.startsWith("Bạn là nhân vật đồng hành"))
            assertTrue("${persona.id} must state its pronouns", nudge.contains("Xưng hô:"))
            assertTrue(nudge.endsWith("Luôn trả về JSON theo đúng schema quy định."))
            assertTrue(chat.contains("drankMl"))
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun unknownPersonaIsRejected() {
        prompts.nudgeInstruction("boss")
    }

    @Test
    fun everyPersonaHasAFullOfflineLibrary() {
        val lines = offline.getValue("personas").jsonObject
        val praises = offline.getValue("praises").jsonObject
        personaIds.forEach { id ->
            val own = lines.getValue(id).jsonObject
            assertEquals("$id lines", OFFLINE_LINES, own.getValue("lines").jsonArray.size)
            assertEquals("$id replies", OFFLINE_REPLIES, own.getValue("replies").jsonArray.size)
            assertEquals("$id praises", OFFLINE_PRAISES, praises.getValue(id).jsonArray.size)
        }
    }

    private companion object {
        const val OFFLINE_LINES = 30
        const val OFFLINE_REPLIES = 6
        const val OFFLINE_PRAISES = 8
    }
}
