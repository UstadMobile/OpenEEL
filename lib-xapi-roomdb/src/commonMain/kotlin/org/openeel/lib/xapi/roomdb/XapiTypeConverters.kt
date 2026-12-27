package org.openeel.lib.xapi.roomdb

import androidx.room.TypeConverter
import org.openeel.lib.directory.model.StatusEnum
import org.openeel.lib.xapi.model.XapiInteractionTypeEnum
import org.openeel.lib.xapi.remotewritequeue.XapiRemoteWriteQueueItem
import org.openeel.lib.xapi.roomdb.entities.XapiActivityInteractionEntityPropEnum
import org.openeel.lib.xapi.roomdb.entities.XapiActivityLangMapEntryPropEnum
import org.openeel.lib.xapi.roomdb.entities.XapiActorEntityTypeEnum
import org.openeel.lib.xapi.roomdb.entities.XapiStatementContextActivityJoinTypeEnum
import org.openeel.lib.xapi.roomdb.entities.XapiStatementEntityObjectTypeEnum
import kotlin.time.Instant
import kotlin.uuid.Uuid

class XapiTypeConverters {

    @TypeConverter
    fun fromInstant(value: Instant?): Long? = value?.toEpochMilliseconds()

    @TypeConverter
    fun toInstant(value: Long?): Instant? = value?.let { Instant.fromEpochMilliseconds(it) }

    @TypeConverter
    fun fromInstantAsTimestampString(value: InstantAsTimestampString?): String? =
        value?.instant?.toString()

    @TypeConverter
    fun toInstantAsTimestampString(value: String?): InstantAsTimestampString? =
        value?.let { InstantAsTimestampString(Instant.parse(it)) }

    @TypeConverter
    fun fromUuid(value: Uuid?): String? = value?.toString()

    @TypeConverter
    fun toUuid(value: String?): Uuid? = value?.let { Uuid.parse(it) }

    @TypeConverter
    fun fromStatusEnum(value: StatusEnum): Int = value.flag

    @TypeConverter
    fun toStatusEnum(value: Int): StatusEnum = StatusEnum.fromFlag(value)

    @TypeConverter
    fun fromStatementEntityObjectTypeEnum(value: XapiStatementEntityObjectTypeEnum): Int = value.flag

    @TypeConverter
    fun toStatementEntityObjectTypeEnum(value: Int): XapiStatementEntityObjectTypeEnum =
        XapiStatementEntityObjectTypeEnum.fromFlag(value)

    @TypeConverter
    fun fromActivityInteractionEntityPropEnum(value: XapiActivityInteractionEntityPropEnum): Int =
        value.flag

    @TypeConverter
    fun toActivityInteractionEntityPropEnum(value: Int): XapiActivityInteractionEntityPropEnum =
        XapiActivityInteractionEntityPropEnum.fromFlag(value)

    @TypeConverter
    fun fromActivityLangMapEntryPropEnum(value: XapiActivityLangMapEntryPropEnum): Int = value.flag

    @TypeConverter
    fun toActivityLangMapEntryPropEnum(value: Int): XapiActivityLangMapEntryPropEnum =
        XapiActivityLangMapEntryPropEnum.fromFlag(value)

    @TypeConverter
    fun fromXapiInteractionTypeEnum(value: XapiInteractionTypeEnum): Int = value.dbFlag

    @TypeConverter
    fun toXapiInteractionTypeEnum(value: Int): XapiInteractionTypeEnum? =
        XapiInteractionTypeEnum.fromDbFlag(value)

    @TypeConverter
    fun fromActorEntityTypeEnum(value: XapiActorEntityTypeEnum): Int = value.flag

    @TypeConverter
    fun toActorEntityTypeEnum(value: Int): XapiActorEntityTypeEnum =
        XapiActorEntityTypeEnum.fromFlag(value)

    @TypeConverter
    fun fromStatementContextActivityJoinTypeEnum(value: XapiStatementContextActivityJoinTypeEnum): Int =
        value.dbFlag

    @TypeConverter
    fun toStatementContextActivityJoinTypeEnum(value: Int): XapiStatementContextActivityJoinTypeEnum =
        XapiStatementContextActivityJoinTypeEnum.fromDbFlag(value)

    @TypeConverter
    fun fromXapiRemoteWriteQueueItemMethod(value: XapiRemoteWriteQueueItem.Method): Int = value.flag

    @TypeConverter
    fun toXapiRemoteWriteQueueItemMethod(value: Int): XapiRemoteWriteQueueItem.Method =
        XapiRemoteWriteQueueItem.Method.fromFlag(value)

    @TypeConverter
    fun fromXapiRemoteWriteQueueItemResource(value: XapiRemoteWriteQueueItem.Resource): Int = value.flag

    @TypeConverter
    fun toXapiRemoteWriteQueueItemResource(value: Int): XapiRemoteWriteQueueItem.Resource =
        XapiRemoteWriteQueueItem.Resource.fromFlag(value)
}