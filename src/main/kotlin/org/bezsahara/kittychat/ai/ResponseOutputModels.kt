package org.bezsahara.kittychat.ai

import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonContentPolymorphicSerializer
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

@Serializable(with = ResponseOutputItemSerializer::class)
sealed interface ResponseOutputItem {
    val type: String
    val id: String?
    val status: String?
}

@Serializable
data class ResponseOutputMessage(
    override val id: String? = null,
    val role: Role,
    val content: List<ResponseMessageContent> = emptyList(),
    override val type: String = "message",
    override val status: String? = null,
) : ResponseOutputItem

@Serializable
data class ResponseReasoning(
    override val id: String? = null,
    val summary: List<ResponseReasoningSummaryText> = emptyList(),
    val content: List<ResponseReasoningText> = emptyList(),
    @SerialName("encrypted_content")
    val encryptedContent: String? = null,
    override val type: String = "reasoning",
    override val status: String? = null,
) : ResponseOutputItem

@Serializable
data class ResponseReasoningText(
    val text: String,
    val type: String = "reasoning_text",
)

@Serializable
data class ResponseReasoningSummaryText(
    val text: String,
    val type: String = "summary_text",
)

@Serializable
data class ResponseFunctionCall(
    override val id: String? = null,
    @SerialName("call_id")
    val callId: String? = null,
    val name: String,
    val arguments: String,
    override val type: String = "function_call",
    override val status: String? = null,
) : ResponseOutputItem

@Serializable
data class ResponseFunctionCallOutput(
    override val id: String? = null,
    @SerialName("call_id")
    val callId: String,
    val output: ResponseFunctionCallOutputPayload,
    override val type: String = "function_call_output",
    override val status: String? = null,
) : ResponseOutputItem

@Serializable(with = ResponseFunctionCallOutputPayloadSerializer::class)
sealed interface ResponseFunctionCallOutputPayload

@Serializable
data class StringFunctionCallOutput(
    val value: String,
) : ResponseFunctionCallOutputPayload

@Serializable
data class ContentFunctionCallOutput(
    val items: List<FunctionCallOutputContent>,
) : ResponseFunctionCallOutputPayload

@Serializable(with = FunctionCallOutputContentSerializer::class)
sealed interface FunctionCallOutputContent {
    val type: String
}

@Serializable
data class ResponseWebSearchCall(
    override val id: String? = null,
    val action: ResponseWebSearchAction? = null,
    override val type: String = "web_search_call",
    override val status: String? = null,
) : ResponseOutputItem

@Serializable(with = ResponseWebSearchActionSerializer::class)
sealed interface ResponseWebSearchAction {
    val type: String
}

@Serializable
data class ResponseWebSearchActionSearch(
    val query: String? = null,
    val queries: List<String> = emptyList(),
    val sources: List<ResponseWebSearchSource> = emptyList(),
    override val type: String = "search",
) : ResponseWebSearchAction

@Serializable
data class ResponseWebSearchActionOpenPage(
    val url: String? = null,
    val title: String? = null,
    override val type: String = "open_page",
) : ResponseWebSearchAction

@Serializable
data class ResponseWebSearchActionFindInPage(
    val url: String? = null,
    val pattern: String? = null,
    val matches: List<String> = emptyList(),
    override val type: String = "find_in_page",
) : ResponseWebSearchAction

@Serializable
data class ResponseWebSearchSource(
    val title: String? = null,
    val url: String? = null,
    @SerialName("type")
    val sourceType: String? = null,
    val snippet: String? = null,
)

@Serializable
data class ResponseFileSearchCall(
    override val id: String? = null,
    val queries: List<String> = emptyList(),
    val results: List<ResponseFileSearchResult>? = null,
    override val type: String = "file_search_call",
    override val status: String? = null,
) : ResponseOutputItem

@Serializable
data class ResponseFileSearchResult(
    @SerialName("file_id")
    val fileId: String? = null,
    val filename: String? = null,
    val score: Double? = null,
    val text: String? = null,
    val attributes: Map<String, JsonElement>? = null,
)

@Serializable
data class ResponseCodeInterpreterCall(
    override val id: String? = null,
    val code: String? = null,
    @SerialName("container_id")
    val containerId: String? = null,
    val outputs: List<ResponseCodeInterpreterOutput> = emptyList(),
    override val type: String = "code_interpreter_call",
    override val status: String? = null,
) : ResponseOutputItem

@Serializable(with = ResponseCodeInterpreterOutputSerializer::class)
sealed interface ResponseCodeInterpreterOutput {
    val type: String
}

@Serializable
data class ResponseCodeInterpreterLogs(
    val logs: String,
    override val type: String = "logs",
) : ResponseCodeInterpreterOutput

@Serializable
data class ResponseCodeInterpreterImage(
    val url: String,
    override val type: String = "image",
) : ResponseCodeInterpreterOutput

@Serializable
data class ResponseImageGenerationCall(
    override val id: String? = null,
    val result: String? = null,
    override val type: String = "image_generation_call",
    override val status: String? = null,
) : ResponseOutputItem

@Serializable
data class ResponseSafetyCheck(
    val id: String,
    val code: String? = null,
    val message: String? = null,
)

@Serializable
data class ResponseComputerCall(
    override val id: String? = null,
    @SerialName("call_id")
    val callId: String? = null,
    @SerialName("pending_safety_checks")
    val pendingSafetyChecks: List<ResponseSafetyCheck> = emptyList(),
    override val type: String = "computer_call",
    override val status: String? = null,
) : ResponseOutputItem

@Serializable
data class ResponseComputerCallOutput(
    override val id: String? = null,
    @SerialName("call_id")
    val callId: String,
    val output: ResponseComputerScreenshot,
    @SerialName("acknowledged_safety_checks")
    val acknowledgedSafetyChecks: List<ResponseSafetyCheck> = emptyList(),
    override val type: String = "computer_call_output",
    override val status: String? = null,
) : ResponseOutputItem

@Serializable
data class ResponseComputerScreenshot(
    @SerialName("file_id")
    val fileId: String? = null,
    @SerialName("image_url")
    val imageUrl: String? = null,
    val type: String = "computer_screenshot",
)

@Serializable
data class ResponseWait(
    override val id: String? = null,
    @SerialName("call_id")
    val callId: String? = null,
    override val type: String = "wait",
    override val status: String? = null,
) : ResponseOutputItem

@Serializable
data class CompactionItem(
    override val id: String? = null,
    @SerialName("encrypted_content")
    val encryptedContent: String,
    override val type: String = "compaction",
    override val status: String? = null,
) : ResponseOutputItem

@Serializable(with = ResponseMessageContentSerializer::class)
sealed interface ResponseMessageContent {
    val type: String
}

@Serializable
data class ResponseOutputText(
    val text: String,
    val annotations: List<ResponseOutputTextAnnotation> = emptyList(),
    val logprobs: List<ResponseOutputTextLogprob>? = null,
    override val type: String = "output_text",
) : ResponseMessageContent

@Serializable
data class ResponseRefusal(
    val refusal: String,
    override val type: String = "refusal",
) : ResponseMessageContent

@Serializable(with = ResponseOutputTextAnnotationSerializer::class)
sealed interface ResponseOutputTextAnnotation {
    val type: String
}

@Serializable
data class ResponseFileCitation(
    @SerialName("file_id")
    val fileId: String,
    val filename: String? = null,
    @SerialName("start_index")
    val startIndex: Int? = null,
    @SerialName("end_index")
    val endIndex: Int? = null,
    override val type: String = "file_citation",
) : ResponseOutputTextAnnotation

@Serializable
data class ResponseUrlCitation(
    val url: String,
    val title: String? = null,
    @SerialName("start_index")
    val startIndex: Int? = null,
    @SerialName("end_index")
    val endIndex: Int? = null,
    override val type: String = "url_citation",
) : ResponseOutputTextAnnotation

@Serializable
data class ResponseContainerFileCitation(
    @SerialName("container_id")
    val containerId: String? = null,
    @SerialName("file_id")
    val fileId: String? = null,
    val filename: String? = null,
    @SerialName("start_index")
    val startIndex: Int? = null,
    @SerialName("end_index")
    val endIndex: Int? = null,
    override val type: String = "container_file_citation",
) : ResponseOutputTextAnnotation

@Serializable
data class ResponseFilePathAnnotation(
    @SerialName("file_id")
    val fileId: String? = null,
    val path: String? = null,
    @SerialName("start_index")
    val startIndex: Int? = null,
    @SerialName("end_index")
    val endIndex: Int? = null,
    override val type: String = "file_path",
) : ResponseOutputTextAnnotation

@Serializable
data class ResponseOutputTextLogprob(
    val token: String,
    val logprob: Double? = null,
    val bytes: List<Int>? = null,
    @SerialName("top_logprobs")
    val topLogprobs: List<ResponseOutputTextLogprob>? = null,
)

@Serializable(with = UnknownResponseOutputItemSerializer::class)
data class UnknownResponseOutputItem(
    val raw: JsonObject,
) : ResponseOutputItem {
    override val type: String
        get() = raw.typeValue() ?: "unknown"
    override val id: String?
        get() = raw.stringValue("id")
    override val status: String?
        get() = raw.stringValue("status")
}

@Serializable(with = UnknownResponseMessageContentSerializer::class)
data class UnknownResponseMessageContent(
    val raw: JsonObject,
) : ResponseMessageContent {
    override val type: String
        get() = raw.typeValue() ?: "unknown"
}

@Serializable(with = UnknownResponseOutputTextAnnotationSerializer::class)
data class UnknownResponseOutputTextAnnotation(
    val raw: JsonObject,
) : ResponseOutputTextAnnotation {
    override val type: String
        get() = raw.typeValue() ?: "unknown"
}

@Serializable(with = UnknownResponseWebSearchActionSerializer::class)
data class UnknownResponseWebSearchAction(
    val raw: JsonObject,
) : ResponseWebSearchAction {
    override val type: String
        get() = raw.typeValue() ?: "unknown"
}

@Serializable(with = UnknownResponseCodeInterpreterOutputSerializer::class)
data class UnknownResponseCodeInterpreterOutput(
    val raw: JsonObject,
) : ResponseCodeInterpreterOutput {
    override val type: String
        get() = raw.typeValue() ?: "unknown"
}

@Serializable(with = UnknownResponseFunctionCallOutputPayloadSerializer::class)
data class UnknownResponseFunctionCallOutputPayload(
    val raw: JsonElement,
) : ResponseFunctionCallOutputPayload

object ResponseOutputItemSerializer : JsonContentPolymorphicSerializer<ResponseOutputItem>(ResponseOutputItem::class) {
    override fun selectDeserializer(element: JsonElement): KSerializer<out ResponseOutputItem> {
        return when (element.jsonObject.typeValue()) {
            "message" -> ResponseOutputMessage.serializer()
            "reasoning" -> ResponseReasoning.serializer()
            "function_call" -> ResponseFunctionCall.serializer()
            "function_call_output" -> ResponseFunctionCallOutput.serializer()
            "web_search_call" -> ResponseWebSearchCall.serializer()
            "file_search_call" -> ResponseFileSearchCall.serializer()
            "code_interpreter_call" -> ResponseCodeInterpreterCall.serializer()
            "image_generation_call" -> ResponseImageGenerationCall.serializer()
            "computer_call" -> ResponseComputerCall.serializer()
            "computer_call_output" -> ResponseComputerCallOutput.serializer()
            "wait" -> ResponseWait.serializer()
            "compaction" -> CompactionItem.serializer()
            else -> UnknownResponseOutputItem.serializer()
        }
    }
}

object ResponseMessageContentSerializer : JsonContentPolymorphicSerializer<ResponseMessageContent>(ResponseMessageContent::class) {
    override fun selectDeserializer(element: JsonElement): KSerializer<out ResponseMessageContent> {
        return when (element.jsonObject.typeValue()) {
            "output_text" -> ResponseOutputText.serializer()
            "refusal" -> ResponseRefusal.serializer()
            else -> UnknownResponseMessageContent.serializer()
        }
    }
}

object ResponseOutputTextAnnotationSerializer :
    JsonContentPolymorphicSerializer<ResponseOutputTextAnnotation>(ResponseOutputTextAnnotation::class) {
    override fun selectDeserializer(element: JsonElement): KSerializer<out ResponseOutputTextAnnotation> {
        return when (element.jsonObject.typeValue()) {
            "file_citation" -> ResponseFileCitation.serializer()
            "url_citation" -> ResponseUrlCitation.serializer()
            "container_file_citation" -> ResponseContainerFileCitation.serializer()
            "file_path" -> ResponseFilePathAnnotation.serializer()
            else -> UnknownResponseOutputTextAnnotation.serializer()
        }
    }
}

object ResponseWebSearchActionSerializer :
    JsonContentPolymorphicSerializer<ResponseWebSearchAction>(ResponseWebSearchAction::class) {
    override fun selectDeserializer(element: JsonElement): KSerializer<out ResponseWebSearchAction> {
        return when (element.jsonObject.typeValue()) {
            "search" -> ResponseWebSearchActionSearch.serializer()
            "open_page" -> ResponseWebSearchActionOpenPage.serializer()
            "find_in_page" -> ResponseWebSearchActionFindInPage.serializer()
            else -> UnknownResponseWebSearchAction.serializer()
        }
    }
}

object ResponseCodeInterpreterOutputSerializer :
    JsonContentPolymorphicSerializer<ResponseCodeInterpreterOutput>(ResponseCodeInterpreterOutput::class) {
    override fun selectDeserializer(element: JsonElement): KSerializer<out ResponseCodeInterpreterOutput> {
        return when (element.jsonObject.typeValue()) {
            "logs" -> ResponseCodeInterpreterLogs.serializer()
            "image" -> ResponseCodeInterpreterImage.serializer()
            else -> UnknownResponseCodeInterpreterOutput.serializer()
        }
    }
}

object FunctionCallOutputContentSerializer :
    JsonContentPolymorphicSerializer<FunctionCallOutputContent>(FunctionCallOutputContent::class) {
    override fun selectDeserializer(element: JsonElement): KSerializer<out FunctionCallOutputContent> {
        return when (element.jsonObject.typeValue()) {
            "input_text" -> InputTextContent.serializer()
            "input_image" -> InputImage.serializer()
            "input_file" -> InputFile.serializer()
            else -> throw SerializationException("Unsupported function call output content type: ${element.jsonObject.typeValue()}")
        }
    }
}

object ResponseFunctionCallOutputPayloadSerializer : KSerializer<ResponseFunctionCallOutputPayload> {
    override val descriptor: SerialDescriptor = JsonElement.serializer().descriptor

    override fun deserialize(decoder: Decoder): ResponseFunctionCallOutputPayload {
        val jsonDecoder = decoder as? JsonDecoder ?: throw SerializationException("JSON decoder required")
        val element = jsonDecoder.decodeJsonElement()
        return when (element) {
            is JsonArray -> {
                val items = jsonDecoder.json.decodeFromJsonElement(
                    ListSerializer(FunctionCallOutputContentSerializer),
                    element,
                )
                ContentFunctionCallOutput(items)
            }

            is JsonPrimitive -> {
                if (element.isString) {
                    StringFunctionCallOutput(element.content)
                } else {
                    UnknownResponseFunctionCallOutputPayload(element)
                }
            }

            else -> UnknownResponseFunctionCallOutputPayload(element)
        }
    }

    override fun serialize(encoder: Encoder, value: ResponseFunctionCallOutputPayload) {
        val jsonEncoder = encoder as? JsonEncoder ?: throw SerializationException("JSON encoder required")
        when (value) {
            is StringFunctionCallOutput -> jsonEncoder.encodeJsonElement(JsonPrimitive(value.value))
            is ContentFunctionCallOutput -> jsonEncoder.encodeJsonElement(
                jsonEncoder.json.encodeToJsonElement(
                    ListSerializer(FunctionCallOutputContentSerializer),
                    value.items,
                ),
            )

            is UnknownResponseFunctionCallOutputPayload -> jsonEncoder.encodeJsonElement(value.raw)
        }
    }
}

object UnknownResponseOutputItemSerializer : KSerializer<UnknownResponseOutputItem> {
    override val descriptor: SerialDescriptor = JsonObject.serializer().descriptor

    override fun deserialize(decoder: Decoder): UnknownResponseOutputItem {
        val jsonDecoder = decoder as? JsonDecoder ?: throw SerializationException("JSON decoder required")
        return UnknownResponseOutputItem(jsonDecoder.decodeJsonElement().jsonObject)
    }

    override fun serialize(encoder: Encoder, value: UnknownResponseOutputItem) {
        val jsonEncoder = encoder as? JsonEncoder ?: throw SerializationException("JSON encoder required")
        jsonEncoder.encodeJsonElement(value.raw)
    }
}

object UnknownResponseMessageContentSerializer : KSerializer<UnknownResponseMessageContent> {
    override val descriptor: SerialDescriptor = JsonObject.serializer().descriptor

    override fun deserialize(decoder: Decoder): UnknownResponseMessageContent {
        val jsonDecoder = decoder as? JsonDecoder ?: throw SerializationException("JSON decoder required")
        return UnknownResponseMessageContent(jsonDecoder.decodeJsonElement().jsonObject)
    }

    override fun serialize(encoder: Encoder, value: UnknownResponseMessageContent) {
        val jsonEncoder = encoder as? JsonEncoder ?: throw SerializationException("JSON encoder required")
        jsonEncoder.encodeJsonElement(value.raw)
    }
}

object UnknownResponseOutputTextAnnotationSerializer : KSerializer<UnknownResponseOutputTextAnnotation> {
    override val descriptor: SerialDescriptor = JsonObject.serializer().descriptor

    override fun deserialize(decoder: Decoder): UnknownResponseOutputTextAnnotation {
        val jsonDecoder = decoder as? JsonDecoder ?: throw SerializationException("JSON decoder required")
        return UnknownResponseOutputTextAnnotation(jsonDecoder.decodeJsonElement().jsonObject)
    }

    override fun serialize(encoder: Encoder, value: UnknownResponseOutputTextAnnotation) {
        val jsonEncoder = encoder as? JsonEncoder ?: throw SerializationException("JSON encoder required")
        jsonEncoder.encodeJsonElement(value.raw)
    }
}

object UnknownResponseWebSearchActionSerializer : KSerializer<UnknownResponseWebSearchAction> {
    override val descriptor: SerialDescriptor = JsonObject.serializer().descriptor

    override fun deserialize(decoder: Decoder): UnknownResponseWebSearchAction {
        val jsonDecoder = decoder as? JsonDecoder ?: throw SerializationException("JSON decoder required")
        return UnknownResponseWebSearchAction(jsonDecoder.decodeJsonElement().jsonObject)
    }

    override fun serialize(encoder: Encoder, value: UnknownResponseWebSearchAction) {
        val jsonEncoder = encoder as? JsonEncoder ?: throw SerializationException("JSON encoder required")
        jsonEncoder.encodeJsonElement(value.raw)
    }
}

object UnknownResponseCodeInterpreterOutputSerializer : KSerializer<UnknownResponseCodeInterpreterOutput> {
    override val descriptor: SerialDescriptor = JsonObject.serializer().descriptor

    override fun deserialize(decoder: Decoder): UnknownResponseCodeInterpreterOutput {
        val jsonDecoder = decoder as? JsonDecoder ?: throw SerializationException("JSON decoder required")
        return UnknownResponseCodeInterpreterOutput(jsonDecoder.decodeJsonElement().jsonObject)
    }

    override fun serialize(encoder: Encoder, value: UnknownResponseCodeInterpreterOutput) {
        val jsonEncoder = encoder as? JsonEncoder ?: throw SerializationException("JSON encoder required")
        jsonEncoder.encodeJsonElement(value.raw)
    }
}

object UnknownResponseFunctionCallOutputPayloadSerializer : KSerializer<UnknownResponseFunctionCallOutputPayload> {
    override val descriptor: SerialDescriptor = JsonElement.serializer().descriptor

    override fun deserialize(decoder: Decoder): UnknownResponseFunctionCallOutputPayload {
        val jsonDecoder = decoder as? JsonDecoder ?: throw SerializationException("JSON decoder required")
        return UnknownResponseFunctionCallOutputPayload(jsonDecoder.decodeJsonElement())
    }

    override fun serialize(encoder: Encoder, value: UnknownResponseFunctionCallOutputPayload) {
        val jsonEncoder = encoder as? JsonEncoder ?: throw SerializationException("JSON encoder required")
        jsonEncoder.encodeJsonElement(value.raw)
    }
}

private fun JsonObject.typeValue(): String? {
    return this["type"]?.jsonPrimitive?.contentOrNull
}

private fun JsonObject.stringValue(key: String): String? {
    return this[key]?.jsonPrimitive?.contentOrNull
}
