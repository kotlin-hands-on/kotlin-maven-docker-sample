package org.jetbrains.kotlin.docker

import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.response.respond
import io.ktor.server.routing.get
import io.ktor.server.routing.routing

fun main() {
    embeddedServer(Netty, port = 8080, host = "0.0.0.0") {
        module()
    }.start(wait = true)
}

fun Application.module() {
    install(ContentNegotiation) { json() }

    val repository = TodoRepository().apply {
        add(TodoItem("Buy milk", "2 liters"))
        add(TodoItem("Write docs", "Docker guide"))
        add(TodoItem("Deploy app", "docker compose up"))
    }

    routing {
        get("/todos") {
            call.respond(repository.getAll())
        }
    }
}
