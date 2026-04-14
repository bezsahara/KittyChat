@file:OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)

package org.bezsahara.kittychat.ai

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject


val DEFAULT_JSON = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    encodeDefaults = false
    prettyPrint = false
}

@Serializable
enum class Role {
    @SerialName("user")
    USER,

    @SerialName("assistant")
    ASSISTANT,

    @SerialName("system")
    SYSTEM,

    @SerialName("developer")
    DEVELOPER
}

@Serializable
enum class Truncation {
    @SerialName("auto")
    AUTO,

    @SerialName("disabled")
    DISABLED
}

@Serializable
enum class OpenAIFilePurpose(val wireValue: String) {
    @SerialName("assistants")
    ASSISTANTS("assistants"),

    @SerialName("assistants_output")
    ASSISTANTS_OUTPUT("assistants_output"),

    @SerialName("batch")
    BATCH("batch"),

    @SerialName("batch_output")
    BATCH_OUTPUT("batch_output"),

    @SerialName("fine-tune")
    FINE_TUNE("fine-tune"),

    @SerialName("fine-tune-results")
    FINE_TUNE_RESULTS("fine-tune-results"),

    @SerialName("vision")
    VISION("vision"),

    @SerialName("user_data")
    USER_DATA("user_data")
}

@Serializable
data class InputTextContent(
    val text: String,
    @EncodeDefault
    override val type: String = "input_text",
) : FunctionCallOutputContent {
    fun toJsonObject(json: Json = DEFAULT_JSON): JsonObject {
        return json.encodeToJsonElement(serializer(), this).jsonObject
    }
}

@Serializable
data class InputImage(
    @SerialName("image_url")
    val imageUrl: String? = null,
    @SerialName("file_id")
    val fileId: String? = null,
    val detail: String? = null,
    @EncodeDefault
    override val type: String = "input_image",
) : FunctionCallOutputContent {
    init {
        require((imageUrl != null) != (fileId != null)) {
            "InputImage requires exactly one of imageUrl or fileId"
        }
    }

    fun toJsonObject(json: Json = DEFAULT_JSON): JsonObject {
        return json.encodeToJsonElement(serializer(), this).jsonObject
    }

    companion object {
        fun url(imageUrl: String, detail: String? = null) = InputImage(
            imageUrl = imageUrl,
            detail = detail,
        )

        fun file(fileId: String, detail: String? = null) = InputImage(
            fileId = fileId,
            detail = detail,
        )
    }
}

@Serializable
data class InputFile(
    @SerialName("file_data")
    val fileData: String? = null,
    @SerialName("file_id")
    val fileId: String? = null,
    @SerialName("file_url")
    val fileUrl: String? = null,
    val filename: String? = null,
    @EncodeDefault
    override val type: String = "input_file",
) : FunctionCallOutputContent {
    init {
        require(listOf(fileData, fileId, fileUrl).count { it != null } == 1) {
            "InputFile requires exactly one of fileData, fileId, or fileUrl"
        }
    }

    fun toJsonObject(json: Json = DEFAULT_JSON): JsonObject {
        return json.encodeToJsonElement(serializer(), this).jsonObject
    }

    companion object {
        fun data(fileData: String, filename: String? = null) = InputFile(
            fileData = fileData,
            filename = filename,
        )

        fun file(fileId: String, filename: String? = null) = InputFile(
            fileId = fileId,
            filename = filename,
        )

        fun url(fileUrl: String, filename: String? = null) = InputFile(
            fileUrl = fileUrl,
            filename = filename,
        )
    }
}

object InputContent {
    fun text(text: String): JsonObject = InputTextContent(text).toJsonObject()

    fun imageUrl(imageUrl: String, detail: String? = null): JsonObject {
        return InputImage.url(imageUrl, detail).toJsonObject()
    }

    fun imageFile(fileId: String, detail: String? = null): JsonObject {
        return InputImage.file(fileId, detail).toJsonObject()
    }
}

@Serializable
data class InputMessage(
    val role: Role,
    val content: List<JsonObject>,
    @EncodeDefault
    val type: String = "message",
    val phase: String? = null,
) {
    companion object {
        fun user(text: String, images: List<InputImage> = emptyList()) = InputMessage(
            role = Role.USER,
            content = buildList {
                add(InputContent.text(text))
                addAll(images.map { it.toJsonObject() })
            },
        )

        fun user(content: List<JsonObject>) = InputMessage(
            role = Role.USER,
            content = content,
        )

        fun developer(text: String) = InputMessage(
            role = Role.DEVELOPER,
            content = listOf(InputContent.text(text)),
        )

        fun system(text: String) = InputMessage(
            role = Role.SYSTEM,
            content = listOf(InputContent.text(text)),
        )
    }
}

@Serializable
data class ContextManagementEntry(
    @EncodeDefault
    val type: String = "compaction",
    @SerialName("compact_threshold")
    val compactThreshold: Int,
)

@Serializable
data class ReasoningConfig(
    val effort: String? = null,
    val summary: String? = null,
) {
    companion object {
        val Auto = ReasoningConfig(
            effort = "medium",
            summary = "auto"
        )
    }
}

@Serializable
data class WebSearchFilters(
    @SerialName("allowed_domains")
    val allowedDomains: List<String>? = null,
)

@Serializable
data class WebSearchUserLocation(
    @EncodeDefault
    val type: String = "approximate",
    val city: String? = null,
    val country: String? = null,
    val region: String? = null,
    val timezone: String? = null,
)

@Serializable
data class WebSearchTool(
    @EncodeDefault
    val type: String = "web_search",
    val filters: WebSearchFilters? = null,
    @SerialName("search_context_size")
    val searchContextSize: String? = null,
    @SerialName("user_location")
    val userLocation: WebSearchUserLocation? = null,
    @SerialName("external_web_access")
    val externalWebAccess: Boolean? = null,
) {
    companion object {
        fun browsing(
            allowedDomains: List<String>? = null,
            searchContextSize: String? = null,
            userLocation: WebSearchUserLocation? = null,
            externalWebAccess: Boolean? = null,
        ) = WebSearchTool(
            filters = allowedDomains?.let { WebSearchFilters(allowedDomains = it) },
            searchContextSize = searchContextSize,
            userLocation = userLocation,
            externalWebAccess = externalWebAccess,
        )

        val Default = browsing()
    }
}

@Serializable
data class CreateResponseRequest(
    val model: String,
    val input: JsonElement? = null,
    val instructions: String? = null,
    @SerialName("previous_response_id")
    val previousResponseId: String? = null,
    val background: Boolean? = null,
    val store: Boolean? = true,
    val truncation: Truncation? = null,
    val reasoning: ReasoningConfig? = null,
    val tools: List<WebSearchTool>? = null,
    @SerialName("context_management")
    val contextManagement: List<ContextManagementEntry>? = null,
)

@Serializable
data class CompactResponseRequest(
    val model: String,
    val input: List<JsonObject>,
)

@Serializable
data class ResponseError(
    val code: String? = null,
    val message: String? = null,
)

@Serializable
data class ErrorEnvelope(
    val error: ResponseError? = null,
)

@Serializable
data class OpenAIFile(
    val id: String,
    @SerialName("object")
    val objectType: String? = null,
    val bytes: Long? = null,
    @SerialName("created_at")
    val createdAt: Long? = null,
    @SerialName("expires_at")
    val expiresAt: Long? = null,
    val filename: String? = null,
    val purpose: OpenAIFilePurpose? = null,
    val status: String? = null,
    @SerialName("status_details")
    val statusDetails: String? = null,
)

@Serializable
data class DeleteFileResponse(
    val id: String,
    val deleted: Boolean,
    @SerialName("object")
    val objectType: String? = null,
)

@Serializable
data class InputTokensDetails(
    @SerialName("cached_tokens")
    val cachedTokens: Int? = null,
)

@Serializable
data class OutputTokensDetails(
    @SerialName("reasoning_tokens")
    val reasoningTokens: Int? = null,
)

@Serializable
data class Usage(
    @SerialName("input_tokens")
    val inputTokens: Int? = null,
    @SerialName("output_tokens")
    val outputTokens: Int? = null,
    @SerialName("total_tokens")
    val totalTokens: Int? = null,
    @SerialName("input_tokens_details")
    val inputTokensDetails: InputTokensDetails? = null,
    @SerialName("output_tokens_details")
    val outputTokensDetails: OutputTokensDetails? = null,
)

@Serializable
data class CreateResponseResponse(
    val id: String,
    val status: String? = null,
    val model: String? = null,
    val error: ResponseError? = null,
    val usage: Usage? = null,
    val background: Boolean? = null,
    @SerialName("previous_response_id")
    val previousResponseId: String? = null,
    val output: List<ResponseOutputItem> = emptyList(),
)

@Serializable
data class CompactedResponse(
    val id: String,
    val output: List<ResponseOutputItem> = emptyList(),
    val usage: Usage? = null,
    val `object`: String? = null,
    @SerialName("created_at")
    val createdAt: Long? = null,
)

class OpenAIHttpException(
    val statusCode: Int,
    override val message: String,
    val responseBody: String,
) : RuntimeException(message)
