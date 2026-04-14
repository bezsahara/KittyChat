package org.bezsahara.kittychat.bot

import org.bezsahara.kittybot.bot.KittyBot
import org.bezsahara.kittybot.bot.dispatchers.AttrKey
import org.bezsahara.kittybot.bot.dispatchers.Decision
import org.bezsahara.kittybot.bot.dispatchers.Handler
import org.bezsahara.kittybot.bot.updates.HandlerContext
import org.bezsahara.kittybot.telegram.classes.chat.toChatId
import org.bezsahara.kittybot.telegram.classes.core.update.CallbackQueryUpdate
import org.bezsahara.kittybot.telegram.classes.core.update.MessageUpdate
import org.bezsahara.kittybot.telegram.classes.core.update.Update
import org.bezsahara.kittybot.telegram.classes.core.update.UpdateKind
import org.bezsahara.kittybot.telegram.utils.asMessageOrNull
import org.bezsahara.kittychat.classes.UserId
import org.bezsahara.kittychat.db.Database
import org.bezsahara.kittychat.db.transactionSuspend
import org.bezsahara.kittychat.lan.languageKey
import org.bezsahara.kittychat.lan.selectLanguage

class IdentificationHandler(
    private val userIdKey: AttrKey<UserId>,
    private val db: Database,
) : Handler {
    override val allowedKinds: Set<UpdateKind<*>>
        get() = setOf(MessageUpdate, CallbackQueryUpdate)

    override suspend fun handleUpdate(
        update: Update,
        bot: KittyBot,
        handlerContext: HandlerContext,
    ): Decision {
        val message = if (update is MessageUpdate) {
            update.message
        } else {
            (update as CallbackQueryUpdate).callbackQuery.message?.asMessageOrNull() ?: error("In IdentificationHandler, no message for update of CallbackQueryUpdate")
        }
        val chatId = message.chat.id.toChatId()
        val (user, conversations) = db.transactionSuspend {
            userDb.get(chatId) to conversationDb.getNotClosed(chatId)
        }

        require(conversations.size <= 1) { "Conversation count must be exactly 1 or 0, but ${conversations.size}. For user $chatId" }

        if (user != null) {
            handlerContext[userIdKey] = UserId(user, conversations.firstOrNull())
            handlerContext[languageKey] = selectLanguage(user.language)
        } else {
            handlerContext[languageKey] = selectLanguage(message.from!!.languageCode)
        }

        return Decision.Next
    }
}