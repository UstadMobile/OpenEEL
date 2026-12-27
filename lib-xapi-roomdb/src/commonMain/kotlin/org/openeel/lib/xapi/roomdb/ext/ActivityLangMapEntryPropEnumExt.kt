package org.openeel.lib.xapi.roomdb.ext

import org.openeel.lib.xapi.roomdb.entities.XapiActivityInteractionEntityPropEnum
import org.openeel.lib.xapi.roomdb.entities.XapiActivityLangMapEntryPropEnum

/**
 *
 */
val XapiActivityLangMapEntryPropEnum.isActivityProp: Boolean
    get() = this == XapiActivityLangMapEntryPropEnum.NAME ||
            this == XapiActivityLangMapEntryPropEnum.DESCRIPTION


val XapiActivityLangMapEntryPropEnum.interactionProp: XapiActivityInteractionEntityPropEnum?
    get() = when(this) {
        XapiActivityLangMapEntryPropEnum.CHOICES_INTERACTIONS -> XapiActivityInteractionEntityPropEnum.CHOICES
        XapiActivityLangMapEntryPropEnum.SCALE_INTERACTIONS -> XapiActivityInteractionEntityPropEnum.SCALE
        XapiActivityLangMapEntryPropEnum.SOURCE_INTERACTIONS -> XapiActivityInteractionEntityPropEnum.SOURCE
        XapiActivityLangMapEntryPropEnum.TARGET_INTERACTIONS -> XapiActivityInteractionEntityPropEnum.TARGET
        XapiActivityLangMapEntryPropEnum.STEPS_INTERACTIONS -> XapiActivityInteractionEntityPropEnum.STEPS
        else -> null
    }


