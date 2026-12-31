package org.openeel.lib.xapi.nanohttpd.resources

import fi.iki.elonen.NanoHTTPD
import kotlinx.serialization.json.Json
import org.openeel.lib.xapi.XapiResourceFactory
import org.openeel.lib.xapi.nanohttpd.ext.parametersAsKtorParams
import org.openeel.lib.xapi.resources.XapiResource
import org.openeel.lib.xapi.resources.XapiStateResource

class XapiStateResourceResponder(
    resourceFactory: XapiResourceFactory,
    private val json: Json,
) : AbstractXapiDocumentResourceResponder<
    XapiStateResource.MultiDocParams,
    XapiStateResource.SingleDocumentParams,
    XapiStateResource
>(resourceFactory, json) {

    override fun XapiResource.documentResource(): XapiStateResource = this.state

    override fun NanoHTTPD.IHTTPSession.isMultiDocRequest(): Boolean {
        return parameters["stateId"].isNullOrEmpty()
    }

    override fun NanoHTTPD.IHTTPSession.getMultiDocParams(): XapiStateResource.MultiDocParams {
        return XapiStateResource.MultiDocParams.fromParameters(
            params = parametersAsKtorParams(),
            json = json
        )
    }

    override fun NanoHTTPD.IHTTPSession.getSingleDocParams(): XapiStateResource.SingleDocumentParams {
        return XapiStateResource.SingleDocumentParams.fromParameters(
            params = parametersAsKtorParams(),
            json = json
        )
    }
}

