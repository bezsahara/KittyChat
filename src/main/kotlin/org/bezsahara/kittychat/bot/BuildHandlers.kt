package org.bezsahara.kittychat.bot

import org.bezsahara.kittybot.bot.IdentityScope
import org.bezsahara.kittybot.bot.KittyBot
import org.bezsahara.kittybot.bot.action.mgroup.setupMediaGroupHandler
import org.bezsahara.kittybot.bot.action.route.routing
import org.bezsahara.kittybot.bot.dispatchers.Decision
import org.bezsahara.kittybot.bot.dispatchers.FelineDispatcher
import org.bezsahara.kittybot.bot.dispatchers.addHandler
import org.bezsahara.kittybot.bot.dispatchers.y.callbackQuery
import org.bezsahara.kittybot.bot.dispatchers.y.command
import org.bezsahara.kittybot.bot.dispatchers.y.scopes.chatId
import org.bezsahara.kittybot.bot.dispatchers.y.text
import org.bezsahara.kittybot.bot.updates.api.ApiRateController
import org.bezsahara.kittybot.telegram.classes.bot.BotCommandScopeAllPrivateChats
import org.bezsahara.kittybot.telegram.classes.bot.BotCommandScopeChat
import org.bezsahara.kittybot.telegram.classes.chat.ChatId
import org.bezsahara.kittybot.telegram.classes.chat.toChatId
import org.bezsahara.kittybot.telegram.classes.core.update.MessageUpdate
import org.bezsahara.kittychat.Properties
import org.bezsahara.kittychat.ai.ConvCentral
import org.bezsahara.kittychat.ai.OpenAIResponsesClient
import org.bezsahara.kittychat.bot.gpt.ConvHandler
import org.bezsahara.kittychat.bot.gpt.controlCommands
import org.bezsahara.kittychat.bot.gpt.responseCancelHandler
import org.bezsahara.kittychat.classes.Permission
import org.bezsahara.kittychat.classes.Stage
import org.bezsahara.kittychat.classes.UserId
import org.bezsahara.kittychat.db.Database
import org.bezsahara.kittychat.db.transactionSuspend
import org.bezsahara.kittychat.lan.allLanguages

val identityScope = IdentityScope()
val userIdKey = identityScope.attrKeyOf<UserId>("UserId")

//val replyConfig = identityScope.attrKeyOf<ReplyConfig>("ReplyConfig")

//class ReplyConfig(
//    val thinkingReply: Boolean,
//)

fun FelineDispatcher.buildHandlers(
    database: Database,
    properties: Properties,
    openAIResponsesClient: OpenAIResponsesClient,
) {
    val convCentral = ConvCentral(properties.superJob)
    val limiter = ApiRateController()

    addHandler(IdentificationHandler(userIdKey, database))

    command("/reset_comms") {
        val userId = handlerContext[userIdKey]

        bot.resetCommands(chatId, userId?.user?.language, userId?.user?.permission == Permission.Admin)
    }

    addHandler(setOf(MessageUpdate)) { update, bot, handlerContext ->
        val message = (update as MessageUpdate).message
        val chatId = message.chat.id.toChatId()

        if (handlerContext[userIdKey]?.user?.permission != Permission.Admin || message.text != "/admin") return@addHandler Decision.Next

        database.transactionSuspend {
            userDb.updateStage(chatId, Stage.AdminScope, "")
        }
        bot.sendMessage(chatId, "Admin scope")
        Decision.Consumed
    }

    setupMediaGroupHandler(200)
    additionalCommands(database)
    responseCancelHandler(convCentral)

    val convHandler = ConvHandler(openAIResponsesClient, convCentral, database, properties)
    routing(RoutingStuff(userIdKey)) {
        section(Stage.Talk) {
            controlCommands(database)
            addHandler(convHandler)
        }
        section(Stage.AdminScope) {
            configureAdminStuff(database, properties, convHandler)
        }
        section(Stage.Banned) {
            text {
                limiter.submit(chatId) {
                    bot.sendMessage(chatId, "You were banned!")
                }.consume()
            }
        }
    }
    onStart(database, properties)
    addHandler(FailedRegistrationHandler(database))
    callbackQuery({ true }) {
        bot.answerCallbackQuery(callbackQuery.id, "E:${callbackQuery.data}:")
    }
}

suspend fun KittyBot.resetCommands(chatId: ChatId, langCode: String? = null, admin: Boolean = false) {
    deleteMyCommands()
    deleteMyCommands(BotCommandScopeAllPrivateChats)
    deleteMyCommands(BotCommandScopeChat(chatId))
    allLanguages.forEach { (lan, key) ->
        deleteMyCommands(BotCommandScopeChat(chatId), key)
    }
    setupCommands(chatId, langCode, admin)
}