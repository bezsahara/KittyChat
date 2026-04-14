package org.bezsahara.kittychat.classes

import org.bezsahara.kittybot.telegram.classes.chat.ChatId

data class ConversationData(
    val id: Long,
    val chatId: ChatId,
    val started: Long,
    val closed: Boolean
)
