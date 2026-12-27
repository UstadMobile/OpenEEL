package org.openeel.lib.xapi.roomdb

import kotlinx.serialization.json.Json
import org.openeel.datalayer.UidNumberMapper
import org.openeel.lib.xapi.resources.local.XapiActivitiesResourceLocal
import org.openeel.lib.xapi.resources.local.XapiActivityProfileResourceLocal
import org.openeel.lib.xapi.resources.local.XapiAgentProfileResourceLocal
import org.openeel.lib.xapi.resources.local.XapiAgentsResourceLocal
import org.openeel.lib.xapi.resources.local.XapiResourceLocal
import org.openeel.lib.xapi.resources.local.XapiStateResourceLocal
import org.openeel.lib.xapi.resources.local.XapiStatementsResourceLocal

class XapiResourceDb(
    private val xapiDb: XapiDatabase,
    private val uidNumberMapper: UidNumberMapper,
    private val json: Json,
): XapiResourceLocal {

    override val statements: XapiStatementsResourceLocal by lazy {
        XapiStatementsResourceDb(
            xapiDb = xapiDb,
            uidNumberMapper = uidNumberMapper,
            xapiActivitiesResourceLocal = activities,
            xapiAgentsResourceLocal = agents,
            json = json,
        )
    }

    override val agents: XapiAgentsResourceLocal by lazy {
        XapiAgentsResourceDb(
            xapiDb = xapiDb,
            uidNumberMapper = uidNumberMapper,
        )
    }

    override val activities: XapiActivitiesResourceLocal by lazy{
        XapiActivitiesResourceDb(
            xapiDb = xapiDb,
            uidNumberMapper = uidNumberMapper,
            json = json,
        )
    }

    override val activityProfile: XapiActivityProfileResourceLocal by lazy {
        XapiActivityProfileResourceDb(
            xapiDb = xapiDb,
            json = json,
        )
    }

    override val agentProfile: XapiAgentProfileResourceLocal by lazy {
        XapiAgentProfileResourceDb(
            xapiDb = xapiDb,
            json = json,
        )
    }

    override val state: XapiStateResourceLocal by lazy {
        XapiStateResourceDb(
            xapiDb = xapiDb,
            json = json,
        )
    }

    override fun close() {
        xapiDb.close()
    }
}