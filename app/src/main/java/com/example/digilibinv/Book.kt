package com.example.digilibinv

import com.google.firebase.Timestamp

data class Book(
    val uuid: String = "",
    val title: String = "",
    val author: String? = null,
    val year: Int? = null,
    val publisher: String? = null,
    val condition: String = "",
    val availability: String = "",
    val categories: List<String>? = null,
    val physicalLocation: String? = null,
    val lastUpdated: Timestamp? = null,
    val qrPrinted: Boolean = false
)
