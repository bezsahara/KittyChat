package org.bezsahara.kittychat.bot

import org.bezsahara.kittybot.bot.KittyBot
import org.bezsahara.kittybot.bot.dispatchers.Decision
import org.bezsahara.kittybot.bot.dispatchers.Handler
import org.bezsahara.kittybot.bot.dispatchers.y.scopes.chatId
import org.bezsahara.kittybot.bot.updates.HandlerContext
import org.bezsahara.kittybot.telegram.classes.chat.toChatId
import org.bezsahara.kittybot.telegram.classes.core.update.MessageUpdate
import org.bezsahara.kittybot.telegram.classes.core.update.Update
import org.bezsahara.kittybot.telegram.classes.core.update.UpdateKind
import org.bezsahara.kittychat.db.Database
import org.bezsahara.kittychat.db.transactionSuspend
import org.bezsahara.kittychat.lan.language
import org.bezsahara.kittychat.lan.languageKey

class FailedRegistrationHandler(
    val db: Database,
) : Handler {
    override val allowedKinds: Set<UpdateKind<*>>
        get() = setOf(MessageUpdate)

    override suspend fun handleUpdate(
        update: Update,
        bot: KittyBot,
        handlerContext: HandlerContext,
    ): Decision {
        val message = (update as MessageUpdate).message
        val text = message.text
        val chatId = message.chat.id.toChatId()

        bot.sendMessage(chatId, handlerContext.language.wrongRegistration)

        return Decision.Consumed
    }
}