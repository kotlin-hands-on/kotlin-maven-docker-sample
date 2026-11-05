package org.jetbrains.kotlin.docker

import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.call.body
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.testing.testApplication
import kotlin.test.Test
import kotlin.test.assertEquals

class TodosRouteTest {

    @Test
    fun `GET todos returns the todo list`() = testApplication {
        application { module() }

        client = createClient {
            install(ContentNegotiation) { json() }
        }

        val response = client.get("/todos")
        assertEquals(HttpStatusCode.OK, response.status)

        val items: List<TodoItem> = response.body()
        assertEquals(3, items.size)
        assertEquals("Buy milk", items.first().title)
    }
}
