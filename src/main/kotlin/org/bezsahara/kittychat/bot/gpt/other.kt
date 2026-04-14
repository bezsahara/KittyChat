package org.bezsahara.kittychat.bot.gpt

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import org.bezsahara.kittybot.bot.action.other.guardHandler
import org.bezsahara.kittybot.bot.dispatchers.Decision
import org.bezsahara.kittybot.bot.dispatchers.HandlerStore
import org.bezsahara.kittybot.bot.dispatchers.addHandler
import org.bezsahara.kittybot.bot.dispatchers.y.callbackQuery
import org.bezsahara.kittybot.bot.dispatchers.y.command
import org.bezsahara.kittybot.bot.dispatchers.y.scopes.chatId
import org.bezsahara.kittybot.telegram.classes.chat.toChatId
import org.bezsahara.kittybot.telegram.classes.core.update.MessageUpdate
import org.bezsahara.kittybot.telegram.utils.asMessageOrNull
import org.bezsahara.kittychat.ai.ConvCentral
import org.bezsahara.kittychat.bot.CallQ
import org.bezsahara.kittychat.bot.admin.setupCommandStores
import org.bezsahara.kittychat.classes.Stage
import org.bezsahara.kittychat.classes.userId
import org.bezsahara.kittychat.db.Database
import org.bezsahara.kittychat.db.transactionSuspend
import org.bezsahara.kittychat.lan.language

fun HandlerStore.controlCommands(database: Database) {
    command("/talk") {
        val chatIdObj = chatId
        database.transactionSuspend {
            val data = conversationDb.getNotClosed(chatIdObj)
            if (data.isEmpty()) {
                conversationDb.create(chatIdObj)
            } else {
                conversationDb.close(data.single().id)
                conversationDb.create(chatIdObj)
            }
        }

        bot.sendMessage(chatId, handlerContext.language.convBegin)
    }
    command("/stop") {
        val convId = handlerContext.userId.convData?.id

        if (convId == null) {
            bot.sendMessage(chatId, handlerContext.language.convNotStarted)
            return@command
        }

        database.transactionSuspend {
            conversationDb.close(convId)
        }
        bot.sendMessage(chatId, handlerContext.language.convStop)
    }
    command("/cancel_think") {
        database.transactionSuspend {
            userDb.updateStage(chatId, Stage.Talk, "")
        }
        bot.sendMessage(chatId, handlerContext.language.thinkCancelled)
    }
    addHandler(setOf(MessageUpdate)) { update, bot, handlerContext ->
        val message = (update as MessageUpdate).message

        if (message.text != "/think") return@addHandler Decision.Next

        val chatId = update.chatIdOrNull()

        database.transactionSuspend {
            userDb.updateStage(chatId, Stage.Talk, "think")
        }
        bot.sendMessage(chatId, handlerContext.language.thinkEnabled).consume()

        Decision.Consumed
    }
}

fun HandlerStore.responseCancelHandler(convCentral: ConvCentral) {
    callbackQuery({ CallQ.AIResponse.accepts(it.data) }) {
        // For now def just cancel
        val message = callbackQuery.message?.asMessageOrNull()
        if (message == null) {
            bot.answerCallbackQuery(callbackQuery.id, handlerContext.language.cannotCancelResp)
                .consume()
            return@callbackQuery
        }


        val messageId = message.messageId
        val chatId = message.chat.id

        val chatIdObj = chatId.toChatId()
        if (convCentral.cancel(chatId, messageId)) {
            bot.answerCallbackQuery(callbackQuery.id, handlerContext.language.cancelled).consume()
            bot.editMessageText(handlerContext.language.cancelled, messageId = message.messageId, chatId = chatIdObj).consume()
        } else {
            bot.answerCallbackQuery(callbackQuery.id, handlerContext.language.respCancelTry).consume()
        }
    }
}