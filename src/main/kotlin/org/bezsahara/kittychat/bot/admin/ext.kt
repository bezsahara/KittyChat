package org.bezsahara.kittychat.bot.admin

import org.bezsahara.kittybot.bot.dispatchers.HandlerStore
import org.bezsahara.kittybot.bot.dispatchers.y.command
import org.bezsahara.kittybot.bot.dispatchers.y.scopes.chatId
import org.bezsahara.kittychat.bot.gpt.ConvHandler
import org.bezsahara.kittychat.db.Database

fun HandlerStore.setupCommandStores(database: Database, convHandler: ConvHandler) {
    val commandStore = CommandStore(TokenPiece(database, convHandler))

    command("/token") {
        val args = commandArgs ?: return@command run {
            bot.sendMessage(chatId, "No command found")
        }
        commandStore.locateExec(args, this)
    }
}