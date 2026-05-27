package com.sitoappy.model

data class WebApp(
    val id: String,
    val name: String,
    val url: String,
    val iconFile: String,
    val addedAt: Long = System.currentTimeMillis()
)
