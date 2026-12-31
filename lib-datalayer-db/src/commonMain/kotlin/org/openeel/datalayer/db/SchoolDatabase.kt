package org.openeel.datalayer.db

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.TypeConverters
import org.openeel.datalayer.db.school.opds.OpdsTypeConverters
import org.openeel.datalayer.db.school.opds.daos.OpdsFeedEntityDao
import org.openeel.datalayer.db.school.opds.daos.OpdsFeedMetadataEntityDao
import org.openeel.datalayer.db.school.opds.daos.OpdsGroupEntityDao
import org.openeel.datalayer.db.school.opds.daos.OpdsPublicationEntityDao
import org.openeel.datalayer.db.school.opds.daos.CrawlPublicationQueueItemEntityDao
import org.openeel.datalayer.db.school.opds.daos.PersonPasskeyEntityDao
import org.openeel.datalayer.db.school.opds.daos.ReadiumLinkEntityDao
import org.openeel.datalayer.db.school.opds.daos.ReadiumSubjectEntityDao
import org.openeel.datalayer.db.school.opds.entities.OpdsFacetEntity
import org.openeel.datalayer.db.school.opds.entities.OpdsFeedEntity
import org.openeel.datalayer.db.school.opds.entities.OpdsFeedMetadataEntity
import org.openeel.datalayer.db.school.opds.entities.OpdsGroupEntity
import org.openeel.datalayer.db.school.opds.entities.OpdsPublicationEntity
import org.openeel.datalayer.db.school.opds.entities.CrawlPublicationQueueItemEntity
import org.openeel.datalayer.db.school.opds.entities.ReadiumLinkEntity
import org.openeel.datalayer.db.school.opds.entities.ReadiumSubjectEntity
import org.openeel.datalayer.db.school.SchoolTypeConverters
import org.openeel.datalayer.db.school.daos.AuthTokenEntityDao
import org.openeel.datalayer.db.school.daos.PersonEntityDao
import org.openeel.datalayer.db.school.daos.PersonPasswordEntityDao
import org.openeel.datalayer.db.school.daos.PersonRoleEntityDao
import org.openeel.datalayer.db.school.entities.AuthTokenEntity
import org.openeel.datalayer.db.school.entities.PersonEntity
import org.openeel.datalayer.db.school.entities.PersonPasswordEntity
import org.openeel.datalayer.db.school.entities.PersonRoleEntity
import org.openeel.datalayer.db.shared.SharedConverters
import org.openeel.datalayer.db.shared.daos.LangMapEntityDao
import org.openeel.datalayer.db.shared.entities.LangMapEntity
import org.openeel.datalayer.db.school.daos.IndicatorEntityDao
import org.openeel.datalayer.db.school.daos.ReportEntityDao
import org.openeel.datalayer.db.realm.entities.IndicatorEntity
import org.openeel.datalayer.db.school.daos.ClassEntityDao
import org.openeel.datalayer.db.school.daos.ClassPermissionEntityDao
import org.openeel.datalayer.db.school.daos.EnrollmentEntityDao
import org.openeel.datalayer.db.school.daos.InviteEntityDao
import org.openeel.datalayer.db.school.daos.PersonQrBadgeEntityDao
import org.openeel.datalayer.db.school.daos.PersonRelatedPersonEntityDao
import org.openeel.datalayer.db.school.daos.PullSyncStatusEntityDao
import org.openeel.datalayer.db.school.daos.WriteQueueItemEntityDao
import org.openeel.datalayer.db.school.entities.ClassEntity
import org.openeel.datalayer.db.school.entities.EnrollmentEntity
import org.openeel.datalayer.db.school.entities.PersonQrBadgeEntity
import org.openeel.datalayer.db.school.entities.InviteEntity
import org.openeel.datalayer.db.school.entities.PersonPasskeyEntity
import org.openeel.datalayer.db.school.entities.PersonRelatedPersonEntity
import org.openeel.datalayer.db.school.entities.ReportEntity
import org.openeel.datalayer.db.school.entities.WriteQueueItemEntity
import org.openeel.datalayer.db.school.daos.SchoolPermissionGrantDao
import org.openeel.datalayer.db.school.entities.ClassPermissionEntity
import org.openeel.datalayer.db.school.entities.PullSyncStatusEntity
import org.openeel.datalayer.db.school.entities.SchoolPermissionGrantEntity
import org.openeel.lib.directory.model.Clazz
import org.openeel.lib.directory.model.Enrollment
import org.openeel.lib.xapi.extensions.reportoptions.Indicator
import org.openeel.lib.directory.model.Invite2
import org.openeel.lib.directory.model.Person
import org.openeel.datalayer.school.model.Report


/**
 * Contains realm-specific entities and DAOs
 */
@Database(
    entities = [
        PersonEntity::class,
        PersonRoleEntity::class,
        PersonRelatedPersonEntity::class,
        PersonPasswordEntity::class,
        PersonPasskeyEntity::class,
        AuthTokenEntity::class,
        ReportEntity::class,
        IndicatorEntity::class,
        ClassEntity::class,
        ClassPermissionEntity::class,
        EnrollmentEntity::class,
        WriteQueueItemEntity::class,
        SchoolPermissionGrantEntity::class,
        PullSyncStatusEntity::class,
        PersonQrBadgeEntity::class,
        InviteEntity::class,

        //Shared (used by OPDS)
        LangMapEntity::class,

        //OPDS
        ReadiumLinkEntity::class,
        OpdsPublicationEntity::class,
        ReadiumSubjectEntity::class,
        OpdsFacetEntity::class,
        OpdsGroupEntity::class,
        OpdsFeedEntity::class,
        OpdsFeedMetadataEntity::class,
        CrawlPublicationQueueItemEntity::class,

    ],
    version = 25,
)
@TypeConverters(SharedConverters::class, SchoolTypeConverters::class, OpdsTypeConverters::class)
@ConstructedBy(SchoolDatabaseConstructor::class)
abstract class SchoolDatabase: RoomDatabase() {

    abstract fun getPersonEntityDao(): PersonEntityDao

    abstract fun getPersonPasswordEntityDao(): PersonPasswordEntityDao

    abstract fun getPersonQrBadgeEntityDao(): PersonQrBadgeEntityDao

    abstract fun getPersonPasskeyEntityDao(): PersonPasskeyEntityDao

    abstract fun getAuthTokenEntityDao(): AuthTokenEntityDao

    abstract fun getPersonRoleEntityDao(): PersonRoleEntityDao

    abstract fun getPersonRelatedPersonEntityDao(): PersonRelatedPersonEntityDao

    abstract fun getReportEntityDao(): ReportEntityDao

    abstract fun getIndicatorEntityDao(): IndicatorEntityDao

    abstract fun getClassEntityDao(): ClassEntityDao

    abstract fun getClassPermissionEntityDao(): ClassPermissionEntityDao

    abstract fun getEnrollmentEntityDao(): EnrollmentEntityDao

    abstract fun getWriteQueueItemEntityDao(): WriteQueueItemEntityDao

    abstract fun getInviteEntityDao(): InviteEntityDao

    abstract fun getSchoolPermissionGrantDao(): SchoolPermissionGrantDao

    abstract fun getPullSyncStatusEntityDao(): PullSyncStatusEntityDao

    abstract fun getLangMapEntityDao(): LangMapEntityDao

    abstract fun getOpdsFeedEntityDao(): OpdsFeedEntityDao

    abstract fun getOpdsPublicationEntityDao(): OpdsPublicationEntityDao

    abstract fun getOpdsFeedMetadataEntityDao(): OpdsFeedMetadataEntityDao

    abstract fun getReadiumLinkEntityDao(): ReadiumLinkEntityDao

    abstract fun getReadiumSubjectEntityDao(): ReadiumSubjectEntityDao

    abstract fun getOpdsGroupEntityDao(): OpdsGroupEntityDao

    abstract fun getCrawlPublicationQueueItemEntityDao(): CrawlPublicationQueueItemEntityDao

    companion object {

        val TABLE_IDS = listOf(
            Person.TABLE_ID,
            Report.TABLE_ID,
            Indicator.TABLE_ID,
            Enrollment.TABLE_ID,
            Clazz.TABLE_ID,
            PersonPasskeyEntity.TABLE_ID,
            Invite2.TABLE_ID,
            ReadiumLinkEntity.TABLE_ID,
            OpdsPublicationEntity.TABLE_ID,
            OpdsFacetEntity.TABLE_ID,
            OpdsGroupEntity.TABLE_ID,
            OpdsFeedEntity.TABLE_ID,
            ReadiumSubjectEntity.TABLE_ID,
        )

    }
}

// The Room compiler generates the `actual` implementations.
@Suppress("NO_ACTUAL_FOR_EXPECT", "EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING",
    "KotlinNoActualForExpect", "RedundantSuppression"
)
expect object SchoolDatabaseConstructor : RoomDatabaseConstructor<SchoolDatabase> {
    override fun initialize(): SchoolDatabase
}