package org.bezsahara.kittychat.bot

import org.bezsahara.kittybot.bot.dispatchers.HandlerStore
import org.bezsahara.kittybot.bot.dispatchers.y.callbackQuery
import org.bezsahara.kittybot.bot.dispatchers.y.command
import org.bezsahara.kittybot.bot.dispatchers.y.scopes.chatId
import org.bezsahara.kittybot.bot.dispatchers.y.text
import org.bezsahara.kittybot.telegram.classes.chat.toChatId
import org.bezsahara.kittybot.telegram.utils.asMessageOrNull
import org.bezsahara.kittybot.telegram.utils.key.buildInlineKeyboardMarkup
import org.bezsahara.kittychat.classes.Permission
import org.bezsahara.kittychat.classes.userId
import org.bezsahara.kittychat.db.Database
import org.bezsahara.kittychat.db.transactionSuspend
import org.bezsahara.kittychat.lan.language
import org.bezsahara.kittychat.lan.selectLanguage


fun HandlerStore.additionalCommands(database: Database) {
    command("/me") {
        val userId = handlerContext[userIdKey]
        bot.sendMessage(chatId, handlerContext.language.aboutMe(
            handlerContext.userId.user.name,
            message.chat.id,
            userId?.user?.tokens ?: 0,
            userId?.user?.maxTokens ?: 0
        ))
    }

    val keys = buildInlineKeyboardMarkup {
        callback("English", CallQ.LangChange.create("en"))
        callback("Українська", CallQ.LangChange.create("uk"))
        callback("Русский", CallQ.LangChange.create("ru"))
    }

    text({ it == "/lang" || it == "/язык" }) {
        bot.sendMessage(chatId, handlerContext.language.changeLangQ, replyMarkup = keys)
    }

    callbackQuery({ CallQ.LangChange.accepts(it.data) }) {
        val source = callbackQuery.message?.asMessageOrNull() ?: error("Message is either null or unaccessible!")
        val data = callbackQuery.data!!.withoutCallQ()
        val chatId = source.chat.id.toChatId()

        database.transactionSuspend {
            userDb.updateLanguage(chatId, data)
        }

        val text = selectLanguage(data).newLang
        bot.editMessageText(text, chatId = chatId, messageId = source.messageId).consume()
        bot.answerCallbackQuery(callbackQuery.id, text).consume()
        bot.resetCommands(chatId, data, handlerContext[userIdKey]?.user?.permission == Permission.Admin)
    }
}
