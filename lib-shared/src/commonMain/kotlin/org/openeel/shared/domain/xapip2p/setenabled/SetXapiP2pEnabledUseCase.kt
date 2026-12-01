package org.openeel.shared.domain.xapip2p.setenabled

import org.openeel.shared.domain.xapip2p.XapiP2pHost

class SetXapiP2pEnabledUseCase(
    private val host: XapiP2pHost,
) {

    suspend operator fun invoke(
        enabled: Boolean
    ) {
        host.enabledFlow.value = enabled
    }


}