package org.bezsahara.kittychat.classes

data class MessageData(
    val id: Long,
    val messageId: String,
    val conversationId: Long,
    val created: Long
)
