package org.openeel.shared.domain.school

import io.ktor.http.Url
import org.openeel.datalayer.SchoolDirectoryDataSource
import org.openeel.lib.dataloadstate.ext.dataOrNull
import org.openeel.lib.opds.model.LangMap

/**
 * This is here as a placeholder so the school property can be removed from
 * [org.openeel.shared.domain.account.UserAccount].
 */
class GetSchoolNameUseCase(
    private val schoolUrl: Url,
    private val schoolDirectoryDataSource: SchoolDirectoryDataSource,
) {

    suspend operator fun invoke(): LangMap? {
        return schoolDirectoryDataSource.schoolDirectoryEntryResource
            .getSchoolDirectoryEntryByUrl(schoolUrl).dataOrNull()?.name
    }

}