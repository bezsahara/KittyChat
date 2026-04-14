package org.bezsahara.kittychat.bot

import org.bezsahara.kittybot.bot.dispatchers.HandlerStore
import org.bezsahara.kittybot.bot.dispatchers.y.command
import org.bezsahara.kittybot.bot.dispatchers.y.scopes.chatId
import org.bezsahara.kittybot.telegram.classes.chat.ChatId
import org.bezsahara.kittychat.Properties
import org.bezsahara.kittychat.classes.AuthData
import org.bezsahara.kittychat.classes.Permission
import org.bezsahara.kittychat.classes.Stage
import org.bezsahara.kittychat.classes.User
import org.bezsahara.kittychat.db.Database
import org.bezsahara.kittychat.db.transactionSuspend
import org.bezsahara.kittychat.lan.language

fun HandlerStore.onStart(database: Database, properties: Properties) {
    command("/start") {
        if (commandArgs != null) {
            val from = message.from!!
            val res = database.tryRegister(
                chatId,
                commandArgs!!,
                pickName(from.firstName, from.lastName),
                from.languageCode ?: "en",
                properties
            )
            if (res) {
                bot.sendMessage(chatId, handlerContext.language.youAreRegistered)
                bot.setupCommands(chatId)
            } else {
                bot.sendMessage(chatId, handlerContext.language.wrongPass)
            }
        } else {
            bot.sendMessage(chatId, handlerContext.language.wrongRegistration)
        }
    }
}

private fun pickName(first: String, last: String?): String {
    if (last == null) {
        return first
    }

    return "$first $last"
}

suspend fun Database.tryRegister(
    chatId: ChatId,
    pass: String,
    name: String?,
    lang: String,
    properties: Properties,
): Boolean {
    return transactionSuspend {
        val a = authDb.get(pass)
        if (a != null && a.canBeUsed()) {
            authDb.setUsage(a.id, chatId)

            val perm = if (a.type == AuthData.TYPE_ISSUE_ADMIN) Permission.Admin else Permission.User

            userDb.create(
                User(
                    chatId,
                    name ?: "No Name",
                    perm,
                    Stage.Talk,
                    "",
                    lang,
                    properties.userTokenMax,
                    properties.userTokenMax
                )
            )
            conversationDb.create(chatId)

            true
        } else false
    }
}