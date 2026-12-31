package org.openeel.datalayer.http.ext

import io.ktor.http.Url
import org.openeel.datalayer.http.school.SchoolUrlBasedDataSource

suspend fun SchoolUrlBasedDataSource.respectEndpointUrl(resourcePath: String): Url {
    return schoolDirectoryEntryResource.resolveRespectExtUrlForSchool(schoolUrl, resourcePath)
}

