package com.remodex.security.util

import java.util.Base64

fun ByteArray.encodeBase64(): String = Base64.getEncoder().encodeToString(this)

fun String.decodeBase64(): ByteArray = Base64.getDecoder().decode(this)

fun String.encodeBase64(): String = Base64.getEncoder().encodeToString(this.toByteArray())
