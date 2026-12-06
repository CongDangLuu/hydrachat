package com.hydrachat.app.ai

import com.hydrachat.app.domain.HydrationMath
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

data class ChatTurn(val isFromUser: Boolean, val text: String)

/** A message the user typed, with the context the persona needs to answer it. */
data class ChatRequest(
    val context: NudgeRequest,
    val cupMl: Int,
    val history: List<ChatTurn>,
    val message: String,
)

@Serializable
data class ChatReply(val replyText: String, val drankMl: Int = 0)

private const val CHAT_TEMPERATURE = 0.8

internal fun buildChatBody(request: ChatRequest, systemInstruction: String): JsonObject = buildJsonObject {
    putJsonObject("systemInstruction") {
        putJsonArray("parts") { addJsonObject { put("text", systemInstruction) } }
    }
    putJsonArray("contents") {
        addJsonObject {
            put("role", "user")
            putJsonArray("parts") { addJsonObject { put("text", chatPrompt(request)) } }
        }
    }
    putJsonObject("generationConfig") {
        put("temperature", CHAT_TEMPERATURE)
        put("responseMimeType", "application/json")
        putJsonObject("responseSchema") {
            put("type", "OBJECT")
            putJsonObject("properties") {
                putJsonObject("replyText") {
                    put("type", "STRING")
                    put("description", "Câu trả lời đúng vai diễn, có emoji")
                }
                putJsonObject("drankMl") {
                    put("type", "INTEGER")
                    put("description", "Số ml người dùng vừa uống, 0 nếu không nói")
                }
            }
            putJsonArray("required") {
                add("replyText")
                add("drankMl")
            }
        }
    }
}

private fun chatPrompt(request: ChatRequest): String {
    val context = request.context
    val transcript = request.history.joinToString("\n") { "${if (it.isFromUser) "Người dùng" else "Bạn"}: ${it.text}" }
    val recent = if (transcript.isEmpty()) "" else "Tin nhắn gần đây:\n$transcript\n"
    return "Thời điểm: ${context.timeContext} | " +
        "Tiến độ: ${context.currentMl} / ${context.targetMl} ml | 1 ly của người dùng: ${request.cupMl} ml.\n" +
        recent + "Người dùng vừa nhắn: ${request.message}"
}

/** Rejects an empty reply and drops a drink amount outside what one message may log. */
internal fun parseChatReply(reply: ChatReply): ChatReply {
    val text = reply.replyText.trim()
    require(text.isNotEmpty()) { "Gemini returned an empty reply" }
    val drankMl = reply.drankMl.takeIf { it in 0..HydrationMath.MAX_CHAT_DRINK_ML } ?: 0
    return ChatReply(text, drankMl)
}
