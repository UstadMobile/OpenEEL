package org.openeel.lib.xapi.roomdb.ext

import org.openeel.lib.xapi.roomdb.entities.XapiActorEntity


/**
 * Shorthand to differentiate between an anonymous (e.g. group) and an identified group
 * as per the xAPI spec.
 */
fun XapiActorEntity.isAnonymous(): Boolean {
    return (actorOpenid == null && actorMbox == null && actorAccountName == null && actorMbox_sha1sum == null)
}
