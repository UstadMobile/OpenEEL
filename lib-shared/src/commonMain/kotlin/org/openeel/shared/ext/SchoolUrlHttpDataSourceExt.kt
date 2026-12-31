package org.openeel.shared.ext

import io.ktor.http.Url

suspend fun SchoolUrlBasedDataSource.respectEndpointUrl(resourcePath: String): Url {
    return schoolDirectoryEntryResource.resolveRespectExtUrlForSchool(schoolUrl, resourcePath)
}

