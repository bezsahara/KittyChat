package org.bezsahara.kittychat

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import org.bezsahara.kittybot.bot.KittyBotConfig
import org.bezsahara.kittybot.bot.builder.KittyBot
import org.bezsahara.kittybot.bot.dispatchers.Decision
import org.bezsahara.kittybot.bot.dispatchers.y.command
import org.bezsahara.kittybot.bot.dispatchers.y.scopes.chatId
import org.bezsahara.kittybot.bot.downloadFileAsByteArray
import org.bezsahara.kittybot.bot.startPolling
import org.bezsahara.kittybot.bot.stopPolling
import org.bezsahara.kittybot.bot.updates.receiver.PollingReceiver
import org.bezsahara.kittybot.telegram.classes.core.update.Update
import org.bezsahara.kittybot.telegram.classes.message.Message
import org.bezsahara.kittybot.telegram.utils.unwrap
import org.bezsahara.kittychat.bot.createBot
import org.bezsahara.kittychat.db.Database
import kotlin.time.measureTime

fun main() {
    botMain(System.getProperty("prop"))
}

private fun botMain(prop: String) {
    val bot: KittyBotConfig<PollingReceiver>

    val time = measureTime {
        val p = Properties(prop)
        bot = createBot(Database(p), p)
    }
    println("Started in $time")
    bot.startPolling()
}
