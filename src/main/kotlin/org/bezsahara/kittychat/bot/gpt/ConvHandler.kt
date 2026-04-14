@file:Suppress("KotlinConstantConditions")

package org.bezsahara.kittychat.bot.gpt

import kotlinx.coroutines.delay
import kotlinx.coroutines.CancellationException
import org.bezsahara.kittybot.bot.KittyBot
import org.bezsahara.kittybot.bot.dispatchers.Decision
import org.bezsahara.kittybot.bot.dispatchers.Handler
import org.bezsahara.kittybot.bot.downloadFileAsByteArray
import org.bezsahara.kittybot.bot.updates.HandlerContext
import org.bezsahara.kittybot.telegram.classes.chat.toChatId
import org.bezsahara.kittybot.telegram.classes.core.update.*
import org.bezsahara.kittybot.telegram.classes.media.PhotoSize
import org.bezsahara.kittybot.telegram.classes.message.Message
import org.bezsahara.kittybot.telegram.classes.message.ReplyParameters
import org.bezsahara.kittybot.telegram.utils.ParseMode
import org.bezsahara.kittybot.telegram.utils.key.buildInlineKeyboardMarkup
import org.bezsahara.kittybot.telegram.utils.unwrap
import org.bezsahara.kittychat.Properties
import org.bezsahara.kittychat.ai.ConvCentral
import org.bezsahara.kittychat.ai.CreateResponseResponse
import org.bezsahara.kittychat.ai.ImageTokenEstimateInput
import org.bezsahara.kittychat.ai.OpenAIResponsesClient
import org.bezsahara.kittychat.ai.ReasoningConfig
import org.bezsahara.kittychat.ai.ResponseOutputMessage
import org.bezsahara.kittychat.ai.ResponseOutputText
import org.bezsahara.kittychat.ai.ResponseRefusal
import org.bezsahara.kittychat.ai.Role
import org.bezsahara.kittychat.ai.WebSearchTool
import org.bezsahara.kittychat.ai.aiModelName
import org.bezsahara.kittychat.ai.estimateCompletedUsage
import org.bezsahara.kittychat.ai.estimateTextTokens
import org.bezsahara.kittychat.bot.CallQ
import org.bezsahara.kittychat.bot.userIdKey
import org.bezsahara.kittychat.classes.User
import org.bezsahara.kittychat.db.Database
import org.bezsahara.kittychat.db.transaction
import org.bezsahara.kittychat.db.transactionSuspend
import org.bezsahara.kittychat.lan.language
import java.util.concurrent.ConcurrentHashMap

class ConvHandler(
    private val client: OpenAIResponsesClient,
    private val convCentral: ConvCentral,
    private val database: Database,
    private val properties: Properties
) : Handler {
    override val allowedKinds: Set<UpdateKind<*>>
        get() = setOf(MessageUpdate, SyntheticUpdate)

    private data class GuardValue(val busy: Boolean) {
        companion object {
            val BUSY = GuardValue(true)
            val NOT_BUSY = GuardValue(false)
        }
    }

    private val spamGuard = ConcurrentHashMap<Long, GuardValue>()

    fun clearSpamGuard(chatId: Long?): Boolean {
        if (chatId != null) {
            return spamGuard.remove(chatId) != null
        } else {
            spamGuard.clear()
            return false
        }
    }

    private fun guardCheck(chatIdLong: Long): Boolean {
        val preBusy = spamGuard.computeIfAbsent(chatIdLong) { GuardValue.NOT_BUSY }.busy
        spamGuard[chatIdLong] = GuardValue.BUSY
        return preBusy
    }

    private fun releaseGuard(chatIdLong: Long) {
        spamGuard[chatIdLong] = GuardValue.NOT_BUSY
    }

    override suspend fun handleUpdate(
        update: Update,
        bot: KittyBot,
        handlerContext: HandlerContext,
    ): Decision {
        val message = when (update) {
            is MessageUpdate -> update.message
            is GroupedMediaUpdate -> pickGroupedMessage(update.mediaMessagesGrouped)
            else -> error("Wronged update kind! - ${update.javaClass.name}")
        }
        val chatIdLong = message.chat.id
        val chatId = chatIdLong.toChatId()
        val language = handlerContext.language

        if (guardCheck(chatIdLong)) {
            bot.sendMessage(chatId, language.respInProgress)
            return Decision.Consumed
        }

        val userId = handlerContext[userIdKey]!!

        if (userId.user.tokens <= 0) {
            releaseGuard(chatIdLong)
            bot.sendMessage(chatId, language.outOfTokens)
            return Decision.Consumed
        }

        val convData = userId.convData
        if (convData == null) {
            releaseGuard(chatIdLong)
            bot.sendMessage(chatId, language.convNotStarted)
            return Decision.Consumed
        }

        val lid = database.transactionSuspend {
            conversationDb.getWithMessages(convData.id)
        }!!

        val chatMsg = lid.messages.firstOrNull()

        val thinkingMode = if (userText(message).startsWith("/think")) {
            true
        } else {
            userId.user.stageSaved == "think"
        }

        val markup = buildInlineKeyboardMarkup {
            callback(language.cancel, CallQ.AIResponse.create("cancel"))
        }

        val processingMessage = try {
            bot.sendMessage(
                chatId,
                language.generatingResp,
                replyMarkup = markup,
            ).unwrap()
        } catch (t: Throwable) {
            releaseGuard(chatIdLong)
            throw t
        }

        createReq(
            chatIdLong,
            message,
            bot,
            pickImages(update),
            chatMsg?.messageId,
            thinkingMode,
            lid.conversation.id,
            userId.user,
            processingMessage.messageId,
        )

        return Decision.Consumed
    }

    private fun createReq(
        chatIdLong: Long,
        message: Message,
        bot: KittyBot,
        images: List<PhotoSize>?,
        previousRespId: String?,
        thinkingMode: Boolean,
        conversationDBID: Long,
        user: User,
        processingMessageId: Long,
    ) {
        convCentral.launch(chatIdLong, processingMessageId) {
            var actualUsedUpTokens: Long? = null
            try {
                val imageData = images?.map { image ->
                    val tFile = bot.getFile(image.fileId).unwrap()
                    val bytes = bot.downloadFileAsByteArray(tFile.filePath ?: error("Not file path")).unwrap()

                    client.uploadImage(bytes, "image.jpeg", "image/jpeg")
                }


                val resp = client.createTextTurn(
                    aiModelName,
                    requestText(message),
                    images = imageData ?: emptyList(),
                    previousResponseId = previousRespId,
                    reasoning = if (thinkingMode) ReasoningConfig.Auto else null,
                    compactThreshold = 10_000,
                    tools = listOf(WebSearchTool.Default),
                    instructions = properties.aiInstruction.default,
                    requestTimeoutMillis = properties.openAiCreateTextTurnTimeoutMillis,
                )

                val responseText = extractResponseText(resp).ifBlank { "No text response." }
                val aiMessageId = resp.id
                val usedUpTokens = resp.usage?.totalTokens?.toLong()
                    ?: estimateCompletedUsage(
                        model = aiModelName,
                        turnText = requestText(message),
                        expectedOutputTokens = estimateTextTokens(responseText),
                        images = images.orEmpty().map { image ->
                            ImageTokenEstimateInput(
                                width = image.width.toInt(),
                                height = image.height.toInt(),
                            )
                        },
                    ).totalTokens.toLong()

                actualUsedUpTokens = usedUpTokens

                database.transactionSuspend {
                    messageDataDb.create(aiMessageId, conversationDBID)
                    userDb.updateTokens(user, (user.tokens - usedUpTokens).coerceAtLeast(0L))
                }

                if (responseText.length <= 4096) {
                    bot.editMessageText(
                        responseText,
                        messageId = processingMessageId,
                        chatId = chatIdLong.toChatId(),
                        replyMarkup = null
                    )
                        .consume()
                } else {
                    val chunks = responseText.chunked(4096)
                    bot.editMessageText(
                        chunks.first(),
                        messageId = processingMessageId,
                        chatId = chatIdLong.toChatId(),
                        replyMarkup = null,
                    ).consume()
                    val chatId = chatIdLong.toChatId()
                    for (chunkIdx in 1 until chunks.size) {
                        bot.sendMessage(chatId, chunks[chunkIdx], replyParameters = ReplyParameters(message.messageId))
                            .consume()
                        delay(1000)
                    }
                }
            } catch (cancelled: CancellationException) {
                val usedUpTokens = actualUsedUpTokens ?: estimateCompletedUsage(
                    model = aiModelName,
                    turnText = requestText(message),
                    expectedOutputTokens = estimateTextTokens(trashText),
                    images = images.orEmpty().map { image ->
                        ImageTokenEstimateInput(
                            width = image.width.toInt(),
                            height = image.height.toInt(),
                        )
                    },
                ).totalTokens.toLong()
                // Not suspend so it will not get canceled
                database.transaction {
                    userDb.updateTokens(user, (user.tokens - usedUpTokens).coerceAtLeast(0L))
                }

                throw cancelled
            } catch (t: Throwable) {
                bot.editMessageText(
                    formatErrorText(t),
                    messageId = processingMessageId,
                    chatId = chatIdLong.toChatId(),
                    replyMarkup = null,
                ).consume()
            } finally {
                releaseGuard(chatIdLong)
            }
        }
    }

    private val trashText = "0".repeat(2000)

    private fun userText(message: Message): String {
        return message.text ?: message.caption ?: ""
    }

    private fun requestText(message: Message): String {
        val raw = userText(message)
        return if (raw.startsWith("/think")) {
            raw.removePrefix("/think").trimStart()
        } else {
            raw
        }
    }

    private fun extractResponseText(resp: CreateResponseResponse): String {
        val assistantText = client.assistantText(resp).trim()
        if (assistantText.isNotEmpty()) {
            return assistantText
        }

        return resp.output
            .filterIsInstance<ResponseOutputMessage>()
            .filter { it.role == Role.ASSISTANT }
            .joinToString("\n") { outputMessage ->
                outputMessage.content.joinToString(separator = "") { content ->
                    when (content) {
                        is ResponseOutputText -> content.text
                        is ResponseRefusal -> content.refusal
                        else -> ""
                    }
                }
            }
            .trim()
    }

    private fun formatErrorText(t: Throwable): String {
        val message = t.message?.trim().orEmpty().ifBlank { t::class.simpleName ?: "unknown error" }
        return "error happened: ${message.take(3900)}"
    }

    private fun pickGroupedMessage(messages: List<Message>): Message {
        return messages.minByOrNull { it.messageId }!!
    }


    private fun pickImages(update: Update): List<PhotoSize>? {
        if (update is MessageUpdate) {
            return update.message.photo?.maxByOrNull { it.width }?.let { listOf(it) }
        }
        val msgs = (update as GroupedMediaUpdate).mediaMessagesGrouped
        if (msgs.first().photo == null) return null
        return msgs.map { msg ->
            msg.photo!!.maxByOrNull { it.width }!!
        }
    }
}
