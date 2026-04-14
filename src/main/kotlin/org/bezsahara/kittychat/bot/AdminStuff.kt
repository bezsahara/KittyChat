package org.bezsahara.kittychat.bot

import org.bezsahara.kittybot.bot.dispatchers.HandlerStore
import org.bezsahara.kittybot.bot.dispatchers.y.command
import org.bezsahara.kittybot.bot.dispatchers.y.scopes.chatId
import org.bezsahara.kittybot.bot.dispatchers.y.text
import org.bezsahara.kittybot.telegram.utils.entity.TextLink
import org.bezsahara.kittybot.telegram.utils.entity.buildEntityString
import org.bezsahara.kittybot.telegram.utils.unwrap
import org.bezsahara.kittychat.Properties
import org.bezsahara.kittychat.bot.admin.setupCommandStores
import org.bezsahara.kittychat.bot.gpt.ConvHandler
import org.bezsahara.kittychat.classes.AuthData
import org.bezsahara.kittychat.classes.Stage
import org.bezsahara.kittychat.db.Database
import org.bezsahara.kittychat.db.transactionSuspend

fun HandlerStore.configureAdminStuff(database: Database, properties: Properties, convHandler: ConvHandler) {
    setupCommandStores(database, convHandler)
    command("/exit") {
        database.transactionSuspend {
            userDb.updateStage(chatId, Stage.Talk, "")
        }
        bot.sendMessage(chatId, "You successfully exited")
    }
    command("/gen_pass") {
        val pass = commandArgs ?: return@command run {
            bot.sendMessage(chatId, "You did not specify a pass!")
        }
        database.transactionSuspend {
            authDb.create(pass, AuthData.TYPE_ISSUE_SINGLE)
        }
        val userNameOfBot = bot.getMe().unwrap().username
        val ents = buildEntityString {
            val link = "https://t.me/$userNameOfBot?start=$pass"
            addString("Pass was created. Link: ")
            addString(link, TextLink(link))
        }
        bot.sendMessage(chatId, ents.text, entities = ents.entities)
    }

    text {
        bot.sendMessage(chatId, "Unknown command")
    }
}