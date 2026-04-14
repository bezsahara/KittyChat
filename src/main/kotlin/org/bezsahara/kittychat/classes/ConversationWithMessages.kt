package org.bezsahara.kittychat.classes

data class ConversationWithMessages(
    val conversation: ConversationData,
    val messages: List<MessageData>
)
