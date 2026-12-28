package org.openeel.lib.xapi.roomdb.ext

fun Int.hasFlag(flag: Int): Boolean = (this and flag) == flag
