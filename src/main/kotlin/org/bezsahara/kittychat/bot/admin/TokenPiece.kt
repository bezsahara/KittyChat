package org.bezsahara.kittychat.bot.admin

import org.bezsahara.kittybot.bot.dispatchers.y.scopes.chatId
import org.bezsahara.kittybot.telegram.classes.chat.toChatId
import org.bezsahara.kittychat.bot.gpt.ConvHandler
import org.bezsahara.kittychat.db.Database
import org.bezsahara.kittychat.db.transactionSuspend

class TokenPiece(val database: Database, val convHandler: ConvHandler) : Commands {
    @BotCommand
    fun clear_guard() = ExecBlock {
        convHandler.clearSpamGuard(null)
        bot.sendMessage(chatId, "Cleared whole map")
    }

    @BotCommand
    fun clear_guard(chatId: Long) = ExecBlock {
        val res = convHandler.clearSpamGuard(chatId)
        bot.sendMessage(this.chatId, if (res) "Cleared for user $chatId" else "User $chatId was not found in guard map")
    }

    @BotCommand
    fun set(chatIdTarget: Long, newTokens: Long) = setAny(chatIdTarget, newTokens, false)

    @BotCommand
    fun set_max(chatIdTarget: Long, newTokens: Long) = setAny(chatIdTarget, newTokens, true)

    fun setAny(chatIdTarget: Long, newTokens: Long, asMaxSet: Boolean) = ExecBlock {
        val res = database.transactionSuspend {
            val user = userDb.get(chatIdTarget.toChatId())
            if (user == null) {
                false
            } else {
                if (asMaxSet) {
                    userDb.updateMaxToken(chatIdTarget.toChatId(), newTokens)
                } else {
                    userDb.updateTokens(user, newTokens)
                }
                true
            }
        }
        val text = if (res) {
            "Changed${if (asMaxSet) " max" else ""} tokens for $chatIdTarget to $newTokens"
        } else {
            "Did not find the user with $chatIdTarget"
        }
        bot.sendMessage(chatId, text)
    }

    @BotCommand
    fun get(chatIdTarget: Long) = ExecBlock {
        val res = database.transactionSuspend {
            userDb.get(chatIdTarget.toChatId())
        }
        val text = if (res == null) {
            "Did not find the user with $chatIdTarget"
        } else {
            "User $chatIdTarget has ${res.tokens} tokens | max: ${res.maxTokens} tokens"
        }
        bot.sendMessage(chatId, text)
    }
}