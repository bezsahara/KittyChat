package org.bezsahara.kittychat.classes

import org.bezsahara.kittybot.telegram.classes.chat.ChatId

data class AuthData(
    val id: Long,
    val pass: String,
    val created: Long,
    val revoked: Boolean,
    val type: Int,
    val usage: ChatId?
) {
    fun canBeUsed(): Boolean {
        return if (!revoked) {
            when (type) {
                TYPE_ISSUE_ALL -> true
                else -> usage == null
            }
        } else false
    }

    companion object {
        const val TYPE_ISSUE_ALL = 0
        const val TYPE_ISSUE_SINGLE = 1
        const val TYPE_ISSUE_ADMIN = 2
    }
}
