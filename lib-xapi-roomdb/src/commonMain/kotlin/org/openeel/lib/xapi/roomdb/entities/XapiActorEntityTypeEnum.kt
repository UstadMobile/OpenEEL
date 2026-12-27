package org.openeel.lib.xapi.roomdb.entities

enum class XapiActorEntityTypeEnum(val flag: Int) {

    AGENT(XapiEntityObjectTypeFlags.AGENT),
    GROUP(XapiEntityObjectTypeFlags.GROUP);

    companion object {

        fun fromFlag(value: Int): XapiActorEntityTypeEnum {
            return entries.first { it.flag == value }
        }
    }

}