package org.jetbrains.kotlin.docker

class TodoRepository {
    private val todos = mutableListOf<TodoItem>()

    fun add(item: TodoItem) {
        todos.add(item)
    }

    fun getAll(): List<TodoItem> = todos.toList()
}
