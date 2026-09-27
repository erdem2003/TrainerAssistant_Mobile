package com.bitirmeprojesi.trainerasistantmobile.debug

import androidx.compose.runtime.Composable
import com.bitirmeprojesi.trainerasistantmobile.data.repository.ChatMessage
import com.bitirmeprojesi.trainerasistantmobile.data.repository.Conversation
import com.bitirmeprojesi.trainerasistantmobile.ui.chat.ChatContent
import com.bitirmeprojesi.trainerasistantmobile.ui.chat.ConversationListContent
import com.bitirmeprojesi.trainerasistantmobile.ui.chat.FailedMessage
import java.time.LocalDate
import java.time.ZoneId

private val DAY = LocalDate.now()
private fun at(daysAgo: Long, h: Int, m: Int) = DAY.minusDays(daysAgo).atTime(h, m).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

private val CONVERSATIONS = listOf(
    Conversation("c1", "u-selin", "selin", "Selin Er", "selin", 2, "Yarın sabah şınav meydan okuması?", false, false, at(0, 14, 20)),
    Conversation("c2", "u-mert", "mert", "Mert Aydın", "mert", 0, "Canlı antrenman: 11 tekrar 💪", false, false, at(1, 19, 0)),
    Conversation("c3", "u-ece", "ece", "Ece Kaya", "ece", 0, "Form videosuna baktım, süper", true, false, at(3, 9, 0)),
    Conversation("c4", "u-mk", "mk", "Mehmet Ali Karaosmanoğlu-Yıldırım", "mk", 0,
        "Bu çok uzun bir mesaj önizlemesi, tek satırda kesilmeli ve üç nokta ile biter ve devam eder uzun uzun", false, false, at(15, 9, 0)),
)

private fun msg(id: String, seq: Int, mine: Boolean, body: String?, h: Int, m: Int, redacted: Boolean = false) =
    ChatMessage(id, "c1", seq, if (mine) "me" else "u-selin", body, redacted, at(0, h, m))

private val MESSAGES = listOf(
    msg("m1", 1, false, "Yarın sabah şınav meydan okuması? 30 günde 1000.", 14, 12),
    msg("m2", 2, true, "Varım! Ama bench’i de ekleyelim mi?", 14, 15),
    msg("m3", 3, false, "Bench ekipman istiyor, sen salondaysan olur 😄", 14, 18),
)

@Composable
private fun Chat(messages: List<ChatMessage>, failed: List<FailedMessage> = emptyList(), ended: Boolean = false, read: Int = 4) = ChatContent(
    "Selin Er", messages, failed, { it.senderId == "me" }, read, false, null, ended, false, {}, {}, {}, {}, {},
)

/** `11 — Mesajlaşma` */
internal val CHAT_SCREENS: Map<String, @Composable () -> Unit> = linkedMapOf(
    "chat_list" to { ConversationListContent(CONVERSATIONS, false, null, {}, {}, {}) },                                  // 48:2
    "chat_empty" to { ConversationListContent(emptyList(), false, null, {}, {}, {}) },                                   // 48:58
    "chat_thread" to { Chat(MESSAGES + msg("m4", 4, true, "Tamam, oluşturuyorum. Davet sana geldi mi?", 14, 20)) },     // 48:102
    "chat_failed" to { Chat(MESSAGES, listOf(FailedMessage("f1", "Tamam, oluşturuyorum.", at(0, 14, 20)))) },           // 48:146
    "chat_ended" to { Chat(MESSAGES + msg("m5", 4, false, null, 14, 20, redacted = true), ended = true) },              // 48:188
)
