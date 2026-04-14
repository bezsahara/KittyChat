package org.bezsahara.kittychat.classes

import org.bezsahara.kittybot.telegram.classes.chat.ChatId

data class User(
    val chatId: ChatId,
    val name: String,
    val permission: Permission,
    val stage: Stage,
    val stageSaved: String,
    val language: String,
    val tokens: Long,
    val maxTokens: Long
)
