package org.openeel.lib.xapi.roomdb.daos

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import org.openeel.lib.xapi.roomdb.entities.XapiSessionEntity

@Dao
interface XapiSessionEntityDao {

    @Insert
    suspend fun insertAsync(xapiSessionEntity: XapiSessionEntity): Long

    @Query(
        """
        SELECT XapiSessionEntity.*
          FROM XapiSessionEntity
         WHERE XapiSessionEntity.xseUid = :uid
    """
    )
    suspend fun findByUidAsync(uid: Long): XapiSessionEntity?

}