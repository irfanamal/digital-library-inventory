package com.example.digilibinv

import java.security.SecureRandom

object ShortIdGenerator {
    // Alphabet excluding confusing characters: 0, O, 1, I, L
    private const val ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"
    private val random = SecureRandom()

    fun generate(length: Int = 10): String {
        val sb = StringBuilder(length)
        for (i in 0 until length) {
            sb.append(ALPHABET[random.nextInt(ALPHABET.length)])
        }
        return sb.toString()
    }
}
