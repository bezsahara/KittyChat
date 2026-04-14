package org.bezsahara.kittychat.ai

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.timeout
import io.ktor.client.request.accept
import io.ktor.client.request.delete
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import java.io.Closeable

class OpenAIResponsesClient(
    private val apiKey: String,
    private val baseUrl: String = "https://api.openai.com/v1",
    private val json: Json = DEFAULT_JSON,
    engine: HttpClientEngine? = null,
) : Closeable {

    private val normalizedBaseUrl = baseUrl.trimEnd('/') + "/"

    private val client: HttpClient =
        if (engine == null) {
            HttpClient(CIO) { installCommon() }
        } else {
            HttpClient(engine) { installCommon() }
        }

    /**
     * Configures the underlying Ktor [HttpClient] with JSON serialization, default headers,
     * and the base URL for all OpenAI API requests.
     *
     * This method is used during client construction and is applied to both the default CIO-based
     * client and any caller-provided engine.
     */
    private fun io.ktor.client.HttpClientConfig<*>.installCommon() {
        expectSuccess = false

        install(HttpTimeout)

        install(ContentNegotiation) {
            json(json)
        }

        defaultRequest {
            url(normalizedBaseUrl)
            header(HttpHeaders.Authorization, "Bearer $apiKey")
            accept(ContentType.Application.Json)
        }
    }

    /**
     * Creates a new response using a single user text message as input.
     *
     * This is the simplest entry point for normal chat-style usage. The provided [userText] is
     * wrapped into an OpenAI-compatible input message and sent to the `/responses` endpoint.
     *
     * If [previousResponseId] is provided, the request continues an existing server-side response
     * chain. When [compactThreshold] is set, server-side compaction metadata is included so the
     * platform can compact the stored conversation once it grows large enough.
     *
     * @param model The model identifier, for example `gpt-5`.
     * @param userText The plain text message to send as the user input.
     * @param instructions Optional instructions sent alongside this request.
     * @param previousResponseId Optional ID of the previous response to continue from.
     * @param store Whether OpenAI should store the response state server-side.
     * @param truncation Controls model-side truncation behavior for the request.
     * @param compactThreshold Optional server-side compaction threshold.
     * @param requestTimeoutMillis Optional per-call request timeout in milliseconds.
     * @return The raw OpenAI response object.
     * @throws OpenAIHttpException If the API returns a non-success HTTP status.
     */
    suspend fun createTextTurn(
        model: String,
        userText: String,
        images: List<InputImage> = emptyList(),
        instructions: String? = null,
        previousResponseId: String? = null,
        background: Boolean = false,
        store: Boolean = true,
        truncation: Truncation = Truncation.DISABLED,
        reasoning: ReasoningConfig? = null,
        tools: List<WebSearchTool>? = null,
        compactThreshold: Int? = null,
        requestTimeoutMillis: Long? = null,
    ): CreateResponseResponse {
        val input = encodeMessages(listOf(InputMessage.user(userText, images)))
        val request = CreateResponseRequest(
            model = model,
            input = input,
            instructions = instructions,
            previousResponseId = previousResponseId,
            background = background,
            store = store,
            truncation = truncation,
            reasoning = reasoning,
            tools = tools,
            contextManagement = compactThreshold?.let {
                listOf(ContextManagementEntry(compactThreshold = it))
            },
        )
        return post("responses", request, requestTimeoutMillis)
    }

    /**
     * Creates a new response from a fully prepared input window.
     *
     * Use this when you already have a list of serialized input items represented as [JsonObject]s,
     * for example when replaying or rebuilding a stateless conversation window manually.
     *
     * Unlike [createTextTurn], this method does not construct the message list for you.
     *
     * @param model The model identifier, for example `gpt-5`.
     * @param inputWindow The full input payload to send as the request input window.
     * @param instructions Optional instructions sent alongside this request.
     * @param store Whether OpenAI should store the response state server-side.
     * @param truncation Controls model-side truncation behavior for the request.
     * @param compactThreshold Optional server-side compaction threshold.
     * @param requestTimeoutMillis Optional per-call request timeout in milliseconds.
     * @return The raw OpenAI response object.
     * @throws OpenAIHttpException If the API returns a non-success HTTP status.
     */
    suspend fun createFromInputWindow(
        model: String,
        inputWindow: List<JsonObject>,
        instructions: String? = null,
        background: Boolean = false,
        store: Boolean = false,
        truncation: Truncation = Truncation.DISABLED,
        reasoning: ReasoningConfig? = null,
        tools: List<WebSearchTool>? = null,
        compactThreshold: Int? = null,
        requestTimeoutMillis: Long? = null,
    ): CreateResponseResponse {
        val request = CreateResponseRequest(
            model = model,
            input = JsonArray(inputWindow),
            instructions = instructions,
            background = background,
            store = store,
            truncation = truncation,
            reasoning = reasoning,
            tools = tools,
            contextManagement = compactThreshold?.let {
                listOf(ContextManagementEntry(compactThreshold = it))
            },
        )
        return post("responses", request, requestTimeoutMillis)
    }

    /**
     * Sends an input window to OpenAI's compaction endpoint.
     *
     * This is useful for stateless flows where you manage the conversation window yourself and want
     * OpenAI to return a compacted representation that preserves relevant context in less space.
     *
     * @param model The model identifier, for example `gpt-5`.
     * @param inputWindow The input items to compact.
     * @return The compacted response payload returned by the API.
     * @throws OpenAIHttpException If the API returns a non-success HTTP status.
     */
    suspend fun compact(
        model: String,
        inputWindow: List<JsonObject>,
    ): CompactedResponse {
        val request = CompactResponseRequest(
            model = model,
            input = inputWindow,
        )
        return post("responses/compact", request)
    }

    /**
     * Serializes a list of [InputMessage] values into a JSON array compatible with the Responses API.
     *
     * This is a helper for callers who want to build request input windows manually before sending
     * them through [createFromInputWindow] or other custom flows.
     *
     * @param messages The messages to serialize.
     * @return A [JsonArray] containing the encoded message objects.
     */
    fun encodeMessages(messages: List<InputMessage>): JsonArray {
        val elements = messages.map {
            json.encodeToJsonElement(InputMessage.serializer(), it)
        }
        return JsonArray(elements)
    }

    /**
     * Extracts and decodes output items of type `"message"` from a raw response output list.
     *
     * Any output item whose `type` field is not `"message"` is ignored.
     *
     * @param output The raw `output` field from a response.
     * @return A list of decoded [ResponseOutputMessage] items.
     */
    fun decodeOutputMessages(output: List<ResponseOutputItem>): List<ResponseOutputMessage> {
        return output.filterIsInstance<ResponseOutputMessage>()
    }

    /**
     * Extracts and decodes output items of type `"compaction"` from a raw response output list.
     *
     * Any output item whose `type` field is not `"compaction"` is ignored.
     *
     * @param output The raw `output` field from a response.
     * @return A list of decoded [CompactionItem] objects.
     */
    fun decodeCompactionItems(output: List<ResponseOutputItem>): List<CompactionItem> {
        return output.filterIsInstance<CompactionItem>()
    }

    /**
     * Collects all assistant text fragments from the response and concatenates them into a single string.
     *
     * This helper only looks at decoded output messages whose role is [Role.ASSISTANT], and only
     * includes content items whose type is `"output_text"`.
     *
     * @param response The response returned by the OpenAI Responses API.
     * @return The combined assistant text, with separate assistant messages joined by newline.
     */
    fun assistantText(response: CreateResponseResponse): String {
        return decodeOutputMessages(response.output)
            .filter { it.role == Role.ASSISTANT }
            .joinToString("\n") { message ->
                message.content
                    .filterIsInstance<ResponseOutputText>()
                    .joinToString(separator = "") { it.text }
            }
    }

    /**
     * Closes the underlying Ktor HTTP client and releases its resources.
     */
    override fun close() {
        client.close()
    }

    /**
     * Sends a POST request with the given [payload] to the specified API [path] and deserializes
     * the successful response body into [T].
     *
     * If the server returns a non-success status code, this method attempts to decode the standard
     * OpenAI error envelope and throws [OpenAIHttpException].
     *
     * @param path The API path relative to [baseUrl].
     * @param payload The request body object to serialize and send.
     * @return The deserialized response body.
     * @throws OpenAIHttpException If the API returns a non-success HTTP status.
     */
    private suspend inline fun <reified T> post(path: String, payload: Any, requestTimeoutMillis: Long? = null): T {
        val response = client.post(endpoint(path)) {
            applyRequestTimeout(requestTimeoutMillis)
            contentType(ContentType.Application.Json)
            setBody(payload)
        }

        return decodeResponse(response)
    }

    suspend fun uploadFile(
        bytes: ByteArray,
        filename: String,
        contentType: ContentType = ContentType.Application.OctetStream,
        purpose: OpenAIFilePurpose = OpenAIFilePurpose.USER_DATA,
    ): OpenAIFile {
        val response = client.post(endpoint("files")) {
            headers.remove(HttpHeaders.ContentType)
            setBody(
                MultiPartFormDataContent(
                    formData {
                        append("purpose", purpose.wireValue)
                        append(
                            key = "file",
                            value = bytes,
                            headers = Headers.build {
                                append(HttpHeaders.ContentType, contentType.toString())
                                append(HttpHeaders.ContentDisposition, "filename=\"$filename\"")
                            },
                        )
                    },
                ),
            )
        }

        return decodeResponse(response)
    }

    suspend fun uploadFile(
        bytes: ByteArray,
        filename: String,
        mimeType: String,
        purpose: OpenAIFilePurpose = OpenAIFilePurpose.USER_DATA,
    ): OpenAIFile {
        return uploadFile(
            bytes = bytes,
            filename = filename,
            contentType = ContentType.parse(mimeType),
            purpose = purpose,
        )
    }

    suspend fun uploadImage(
        bytes: ByteArray,
        filename: String,
        contentType: ContentType,
        detail: String? = null,
        purpose: OpenAIFilePurpose = OpenAIFilePurpose.VISION,
    ): InputImage {
        val file = uploadFile(
            bytes = bytes,
            filename = filename,
            contentType = contentType,
            purpose = purpose,
        )
        return InputImage.file(file.id, detail)
    }

    suspend fun uploadImage(
        bytes: ByteArray,
        filename: String,
        mimeType: String,
        detail: String? = null,
        purpose: OpenAIFilePurpose = OpenAIFilePurpose.VISION,
    ): InputImage {
        return uploadImage(
            bytes = bytes,
            filename = filename,
            contentType = ContentType.parse(mimeType),
            detail = detail,
            purpose = purpose,
        )
    }

    suspend fun retrieveFile(fileId: String): OpenAIFile {
        val response = client.get(endpoint("files/$fileId"))
        return decodeResponse(response)
    }

    suspend fun deleteFile(fileId: String): DeleteFileResponse {
        val response = client.delete(endpoint("files/$fileId"))
        return decodeResponse(response)
    }

    suspend fun deleteResponse(responseId: String): JsonObject {
        val response = client.delete(endpoint("responses/$responseId"))

        ensureSuccess(response)

        return json.parseToJsonElement(response.bodyAsText()).jsonObject
    }

    suspend fun cancelResponse(responseId: String): CreateResponseResponse {
        val response = client.post(endpoint("responses/$responseId/cancel"))
        return decodeResponse(response)
    }

    private fun endpoint(path: String): String = path.trimStart('/')

    private fun HttpRequestBuilder.applyRequestTimeout(requestTimeoutMillis: Long?) {
        if (requestTimeoutMillis == null) {
            return
        }
        require(requestTimeoutMillis > 0) {
            "requestTimeoutMillis must be positive"
        }
        timeout {
            this.requestTimeoutMillis = requestTimeoutMillis
        }
    }

    private suspend inline fun <reified T> decodeResponse(response: HttpResponse): T {
        ensureSuccess(response)
        return response.body()
    }

    private suspend fun ensureSuccess(response: HttpResponse) {
        if (!response.status.isSuccess()) {
            val raw = response.bodyAsText()
            val parsed = runCatching { json.decodeFromString(ErrorEnvelope.serializer(), raw) }.getOrNull()
            val message = parsed?.error?.message ?: "OpenAI request failed with HTTP ${response.status.value}"
            throw OpenAIHttpException(
                statusCode = response.status.value,
                message = message,
                responseBody = raw,
            )
        }
    }
}

class ResponsesSession(
    private val api: OpenAIResponsesClient,
    private val model: String,
    private val instructions: String? = null,
    private val background: Boolean = false,
    private val store: Boolean = true,
    private val truncation: Truncation = Truncation.DISABLED,
    private val reasoning: ReasoningConfig? = null,
    private val tools: List<WebSearchTool>? = null,
    private val compactThreshold: Int? = null,
    private val requestTimeoutMillis: Long? = null,
) {
    var previousResponseId: String? = null
        private set

    suspend fun send(
        userText: String,
        images: List<InputImage> = emptyList(),
    ): CreateResponseResponse {
        val response = api.createTextTurn(
            model = model,
            userText = userText,
            images = images,
            instructions = instructions, // resend every turn
            previousResponseId = previousResponseId,
            background = background,
            store = store,
            truncation = truncation,
            reasoning = reasoning,
            tools = tools,
            compactThreshold = compactThreshold,
            requestTimeoutMillis = requestTimeoutMillis,
        )
        previousResponseId = response.id
        return response
    }

    fun reset() {
        previousResponseId = null
    }

    suspend fun cancelCurrent(): CreateResponseResponse {
        val responseId = requireNotNull(previousResponseId) {
            "Cannot cancel response before a response has been created"
        }
        return api.cancelResponse(responseId)
    }
}
