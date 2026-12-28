package org.openeel.lib.xapi.roomdb.ext

fun <T> List<T>.takeIfNotEmpty(): List<T>? = takeIf { it.isNotEmpty() }

fun <T: Any> List<T>.appendIfNotNull(
    other: List<T>?
): List<T> {
    return if(other != null) {
        this + other
    }else {
        this
    }
}

fun <K: Any, V: Any> Map<K, V>.takeIfNotEmpty() = this.ifEmpty { null }

fun List<Map<String ,String>>.mergeLangMap() : Map<String, String>? {
    return buildMap {
        this@mergeLangMap.forEach {
            putAll(it)
        }
    }.takeIfNotEmpty()
}
