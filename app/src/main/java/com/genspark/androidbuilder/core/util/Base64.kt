package com.genspark.androidbuilder.core.util

import java.util.Base64

/**
 * GitHub's Repository Contents API expects file content to be base64 encoded.
 * RFC 4648 with NO line wrapping — Retrofit's converter will accept the
 * encoded string directly when content type is application/json.
 */
object Base64 {
    fun encodeUtf8(value: String): String =
        Base64.getEncoder().withoutPadding().encodeToString(value.toByteArray(Charsets.UTF_8))

    fun encodeBytes(bytes: ByteArray): String =
        Base64.getEncoder().withoutPadding().encodeToString(bytes)

    fun decodeToBytes(value: String): ByteArray =
        Base64.getDecoder().decode(value)
}
