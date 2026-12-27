package org.openeel.lib.xapi.roomdb.ext

fun <T> List<T>.takeIfNotEmpty(): List<T>? = takeIf { it.isNotEmpty() }