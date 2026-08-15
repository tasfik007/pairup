package com.pairup

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
