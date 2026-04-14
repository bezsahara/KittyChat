package org.bezsahara.kittychat.bot

import org.bezsahara.kittybot.bot.KittyBot
import org.bezsahara.kittybot.bot.KittyBotConfig
import org.bezsahara.kittybot.bot.builder.FelineBuilder
import org.bezsahara.kittybot.bot.builder.KittyBot
import org.bezsahara.kittybot.bot.builder.UpdaterMode
import org.bezsahara.kittybot.bot.dispatchers.Decision
import org.bezsahara.kittybot.bot.updates.receiver.PollingReceiver
import org.bezsahara.kittybot.telegram.classes.chat.ChatId
import org.bezsahara.kittybot.telegram.classes.chat.toChatId
import org.bezsahara.kittybot.telegram.classes.core.update.CallbackQueryUpdate
import org.bezsahara.kittybot.telegram.classes.core.update.MessageUpdate
import org.bezsahara.kittybot.telegram.classes.core.update.asMessageUpdateOrNull
import org.bezsahara.kittybot.telegram.utils.BotCommandsBuilder
import org.bezsahara.kittybot.telegram.utils.setMyCommands
import org.bezsahara.kittychat.Properties
import org.bezsahara.kittychat.ai.OpenAIResponsesClient
import org.bezsahara.kittychat.db.Database
import org.bezsahara.kittychat.lan.allLanguages
import org.bezsahara.kittychat.lan.languageKey
import org.bezsahara.kittychat.lan.selectLanguage


fun createBot(database: Database, properties: Properties): KittyBotConfig<PollingReceiver> {
    val bot = KittyBot<PollingReceiver> {
        updaterMode = UpdaterMode.SingleThread
        token = properties.botToken
        buildBot(database, properties)
    }
    return bot
}

fun FelineBuilder<*>.buildBot(
    database: Database,
    properties: Properties,
) {
    allowUpdatesOf(MessageUpdate, CallbackQueryUpdate)
    ensureOnlyNewUpdates()
    updaterMode = UpdaterMode.SingleThread

    val client = OpenAIResponsesClient(properties.token)

    setErrorHandler { throwable, bot, update, context, handler ->
        throwable.printStackTrace()
        val message = update.asMessageUpdateOrNull()?.message ?: return@setErrorHandler Decision.Consumed
        bot.sendMessage(message.chat.id.toChatId(), "An error occurred: ${throwable.message}")
        Decision.Consumed
    }

    dispatchers {
        this.identityScope = org.bezsahara.kittychat.bot.identityScope
        languageKey
        buildHandlers(database, properties, client)
    }
}

suspend fun KittyBot.setupCommands(forChat: ChatId, langCode: String? = null, admin: Boolean = false) {
    setMyCommands {
        if (langCode == null) {
            allLanguages.forEach { (lang, key) ->
                language(key) {
                    chat(forChat) {
                        lang.commands.forEach {
                            command(it.name, it.des)
                        }
                        if (admin) {
                            commandsForAdmin()
                        }
                    }
                }
            }
        } else {
            chat(forChat) {
                selectLanguage(langCode).commands.forEach {
                    command(it.name, it.des)
                }
                if (admin) {
                    commandsForAdmin()
                }
            }
        }
    }
}

fun BotCommandsBuilder.commandsForAdmin() {
    command("/token", "Control tokens")
    command("/admin", "Admin scope")
    command("/exit", "Exit admin scope")
}