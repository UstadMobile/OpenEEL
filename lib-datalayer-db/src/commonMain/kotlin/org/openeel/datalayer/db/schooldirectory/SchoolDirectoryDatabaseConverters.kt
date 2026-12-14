package org.openeel.datalayer.db.schooldirectory

import androidx.room.TypeConverter
import kotlinx.serialization.json.Json
import org.openeel.datalayer.respect.model.DirectoryConfig

class SchoolDirectoryDatabaseConverters {

    @TypeConverter
    fun toDirectoryConfig(str: String): DirectoryConfig {
        return Json.decodeFromString(str)
    }

    @TypeConverter
    fun fromDirectoryConfig(directoryConfig: DirectoryConfig): String {
        return Json.encodeToString(directoryConfig)
    }

}