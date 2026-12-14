package org.openeel.shared.domain.account

import io.ktor.http.Url
import kotlinx.serialization.Serializable

@Serializable
class XapiConfig(
    val apiUrl: Url,
)
