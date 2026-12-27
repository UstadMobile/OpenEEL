package org.openeel.lib.xapi.roomdb

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.TypeConverters
import org.openeel.lib.xapi.roomdb.daos.XapiActivityEntityDao
import org.openeel.lib.xapi.roomdb.daos.XapiActivityExtensionDao
import org.openeel.lib.xapi.roomdb.daos.XapiActivityInteractionDao
import org.openeel.lib.xapi.roomdb.daos.XapiActivityLangMapEntryDao
import org.openeel.lib.xapi.roomdb.daos.XapiActivityProfileDocumentDao
import org.openeel.lib.xapi.roomdb.daos.XapiActivityProfileDocumentShaDao
import org.openeel.lib.xapi.roomdb.daos.XapiActorDao
import org.openeel.lib.xapi.roomdb.daos.XapiAgentProfileDocumentDao
import org.openeel.lib.xapi.roomdb.daos.XapiAgentProfileDocumentShaDao
import org.openeel.lib.xapi.roomdb.daos.XapiGroupMemberActorJoinDao
import org.openeel.lib.xapi.roomdb.daos.XapiRemoteWriteQueueItemEntityDao
import org.openeel.lib.xapi.roomdb.daos.XapiSessionEntityDao
import org.openeel.lib.xapi.roomdb.daos.XapiStateDocumentDao
import org.openeel.lib.xapi.roomdb.daos.XapiStateDocumentShaDao
import org.openeel.lib.xapi.roomdb.daos.XapiStatementContextActivityJoinDao
import org.openeel.lib.xapi.roomdb.daos.XapiStatementEntityDao
import org.openeel.lib.xapi.roomdb.daos.XapiStatementEntityJsonDao
import org.openeel.lib.xapi.roomdb.daos.XapiVerbDao
import org.openeel.lib.xapi.roomdb.daos.XapiVerbLangMapEntryDao
import org.openeel.lib.xapi.roomdb.entities.XapiActivityEntity
import org.openeel.lib.xapi.roomdb.entities.XapiActivityExtensionEntity
import org.openeel.lib.xapi.roomdb.entities.XapiActivityInteractionEntity
import org.openeel.lib.xapi.roomdb.entities.XapiActivityLangMapEntry
import org.openeel.lib.xapi.roomdb.entities.XapiActivityProfileDocumentEntity
import org.openeel.lib.xapi.roomdb.entities.XapiActivityProfileDocumentShaEntity
import org.openeel.lib.xapi.roomdb.entities.XapiActorEntity
import org.openeel.lib.xapi.roomdb.entities.XapiAgentProfileDocumentEntity
import org.openeel.lib.xapi.roomdb.entities.XapiAgentProfileDocumentShaEntity
import org.openeel.lib.xapi.roomdb.entities.XapiGroupMemberActorJoin
import org.openeel.lib.xapi.roomdb.entities.XapiRemoteWriteQueueItemEntity
import org.openeel.lib.xapi.roomdb.entities.XapiSessionEntity
import org.openeel.lib.xapi.roomdb.entities.XapiStateDocumentEntity
import org.openeel.lib.xapi.roomdb.entities.XapiStateDocumentShaEntity
import org.openeel.lib.xapi.roomdb.entities.XapiStatementContextActivityJoin
import org.openeel.lib.xapi.roomdb.entities.XapiStatementEntity
import org.openeel.lib.xapi.roomdb.entities.XapiStatementEntityJson
import org.openeel.lib.xapi.roomdb.entities.XapiVerbEntity
import org.openeel.lib.xapi.roomdb.entities.XapiVerbLangMapEntry

@Database(
    entities = [
        XapiActivityEntity::class,
        XapiActivityExtensionEntity::class,
        XapiActivityInteractionEntity::class,
        XapiActivityLangMapEntry::class,
        XapiActorEntity::class,
        XapiGroupMemberActorJoin::class,
        XapiStatementContextActivityJoin::class,
        XapiStatementEntity::class,
        XapiStatementEntityJson::class,
        XapiVerbEntity::class,
        XapiVerbLangMapEntry::class,
        XapiSessionEntity::class,
        XapiActivityProfileDocumentEntity::class,
        XapiActivityProfileDocumentShaEntity::class,
        XapiAgentProfileDocumentEntity::class,
        XapiAgentProfileDocumentShaEntity::class,
        XapiStateDocumentEntity::class,
        XapiStateDocumentShaEntity::class,
        XapiRemoteWriteQueueItemEntity::class,
    ],
    version = 1,
)
@TypeConverters(XapiTypeConverters::class)
@ConstructedBy(XapiDatabaseConstructor::class)
abstract class XapiDatabase : RoomDatabase() {

    abstract fun getActivityEntityDao(): XapiActivityEntityDao

    abstract fun getActivityExtensionDao(): XapiActivityExtensionDao

    abstract fun getActivityInteractionDao(): XapiActivityInteractionDao

    abstract fun getActivityLangMapEntryDao(): XapiActivityLangMapEntryDao

    abstract fun getStatementContextActivityJoinDao(): XapiStatementContextActivityJoinDao

    abstract fun getStatementDao(): XapiStatementEntityDao

    abstract fun getStatementEntityJsonDao(): XapiStatementEntityJsonDao

    abstract fun getActorDao(): XapiActorDao

    abstract fun getGroupMemberActorJoinDao(): XapiGroupMemberActorJoinDao

    abstract fun getVerbDao(): XapiVerbDao

    abstract fun getVerbLangMapEntryDao(): XapiVerbLangMapEntryDao

    abstract fun getXapiSessionEntityDao(): XapiSessionEntityDao

    abstract fun getActivityProfileDocumentDao(): XapiActivityProfileDocumentDao

    abstract fun getActivityProfileDocumentShaDao(): XapiActivityProfileDocumentShaDao

    abstract fun getAgentProfileDocumentDao(): XapiAgentProfileDocumentDao

    abstract fun getAgentProfileDocumentShaDao(): XapiAgentProfileDocumentShaDao

    abstract fun getStateDocumentDao(): XapiStateDocumentDao

    abstract fun getStateDocumentShaDao(): XapiStateDocumentShaDao

    abstract fun getXapiRemoteWriteQueueItemEntityDao(): XapiRemoteWriteQueueItemEntityDao
}

@Suppress(
    "NO_ACTUAL_FOR_EXPECT",
    "EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING",
    "KotlinNoActualForExpect",
    "RedundantSuppression",
)
expect object XapiDatabaseConstructor : RoomDatabaseConstructor<XapiDatabase> {
    override fun initialize(): XapiDatabase
}