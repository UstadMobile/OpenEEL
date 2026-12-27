package org.openeel.datalayer.http

import io.ktor.client.HttpClient
import io.ktor.http.Url
import kotlinx.serialization.json.Json
import org.openeel.datalayer.AuthTokenProvider
import org.openeel.datalayer.SchoolDataSource
import org.openeel.datalayer.networkvalidation.BaseDataSourceValidationHelper
import org.openeel.datalayer.networkvalidation.ExtendedDataSourceValidationHelper
import org.openeel.datalayer.schooldirectory.SchoolDirectoryEntryResource

class SchoolDataSourceHttpClient(
    private val schoolUrl: Url,
    private val schoolDirectoryEntryResource: SchoolDirectoryEntryResource,
    private val httpClient: HttpClient,
    private val tokenProvider: AuthTokenProvider,
    private val validationHelper: ExtendedDataSourceValidationHelper,
    private val json: Json,
    private val defaultAppCatalogUrl: String?,
    private val opdsFeedValidationHelper: BaseDataSourceValidationHelper? = null,
    private val opdsPublicationValidationHelper: BaseDataSourceValidationHelper? = null,
) : SchoolDataSource {


}