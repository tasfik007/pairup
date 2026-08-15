package com.pairup

class Greeting {
    private val platform = getPlatform()

    fun greet(): String = "Hello from ${platform.name}!"
}
