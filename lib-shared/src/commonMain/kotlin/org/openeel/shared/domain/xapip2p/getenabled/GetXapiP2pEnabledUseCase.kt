package org.openeel.shared.domain.xapip2p.getenabled

import org.openeel.shared.domain.xapip2p.XapiP2pHost

class GetXapiP2pEnabledUseCase(
    private val host: XapiP2pHost
) {

    suspend operator fun invoke(): Boolean {
        return host.enabledFlow.value
    }

}