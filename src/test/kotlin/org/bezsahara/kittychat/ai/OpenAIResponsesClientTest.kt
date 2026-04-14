package org.bezsahara.kittychat.ai

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlin.test.assertTrue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class OpenAIResponsesClientTest {

    @Test
    fun `encodeMessages keeps required type fields`() {
        val client = OpenAIResponsesClient(
            apiKey = "test-key",
            engine = MockEngine { error("No request expected") },
        )

        val payload = client.encodeMessages(
            listOf(
                InputMessage.user("x"),
            ),
        ).toString()

        assertTrue(payload.contains(""""type":"message""""))
        assertTrue(payload.contains(""""type":"input_text""""))

        client.close()
    }

    @Test
    fun `createTextTurn keeps v1 path`() = runBlocking {
        var seenUrl: String? = null
        val engine = MockEngine { request ->
            seenUrl = request.url.toString()
            respond(
                content = """{"id":"resp_1","output":[]}""",
                status = HttpStatusCode.OK,
                headers = Headers.build {
                    append(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                },
            )
        }

        OpenAIResponsesClient(
            apiKey = "test-key",
            baseUrl = "https://api.openai.com/v1",
            engine = engine,
        ).use { client ->
            client.createTextTurn(
                model = "gpt-5.4",
                userText = "x",
            )
        }

        assertEquals("https://api.openai.com/v1/responses", seenUrl)
    }

    @Test
    fun `image flow uses v1 files and responses paths`() = runBlocking {
        val seenUrls = mutableListOf<String>()
        val engine = MockEngine { request ->
            seenUrls += request.url.toString()
            val payload = when (request.url.encodedPath) {
                "/v1/files" -> """{"id":"file_1"}"""
                "/v1/responses" -> """{"id":"resp_1","output":[]}"""
                else -> error("Unexpected path: ${request.url}")
            }
            respond(
                content = payload,
                status = HttpStatusCode.OK,
                headers = Headers.build {
                    append(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                },
            )
        }

        OpenAIResponsesClient(
            apiKey = "test-key",
            baseUrl = "https://api.openai.com/v1",
            engine = engine,
        ).use { client ->
            val image = client.uploadImage(
                bytes = byteArrayOf(1),
                filename = "tiny.jpg",
                mimeType = "image/jpeg",
            )

            client.createTextTurn(
                model = "gpt-5.4",
                userText = "x",
                images = listOf(image),
            )
        }

        assertEquals(
            listOf(
                "https://api.openai.com/v1/files",
                "https://api.openai.com/v1/responses",
            ),
            seenUrls,
        )
    }

    @Test
    fun `createTextTurn applies configured timeout`() = runBlocking {
        val engine = MockEngine {
            delay(200)
            respond(
                content = """{"id":"resp_1","output":[]}""",
                status = HttpStatusCode.OK,
                headers = Headers.build {
                    append(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                },
            )
        }

        OpenAIResponsesClient(
            apiKey = "test-key",
            baseUrl = "https://api.openai.com/v1",
            engine = engine,
        ).use { client ->
            assertFailsWith<HttpRequestTimeoutException> {
                client.createTextTurn(
                    model = "gpt-5.4",
                    userText = "x",
                    requestTimeoutMillis = 50,
                )
            }
        }
        Unit
    }
}
