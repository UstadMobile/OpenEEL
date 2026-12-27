package org.openeel.lib.xapi.roomdb.ext

import org.openeel.lib.xapi.roomdb.entities.XapiActivityLangMapEntry

fun List<XapiActivityLangMapEntry>.toLangMap(
    predicate: (XapiActivityLangMapEntry) -> Boolean
): Map<String, String> {
    return this.filter(predicate).associate {
        it.almeLangCode to it.almeValue
    }
}