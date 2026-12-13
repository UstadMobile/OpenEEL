package org.openeel.shared.util.ext

import org.jetbrains.compose.resources.StringResource
import org.openeel.lib.directory.model.ClassInvite
import org.openeel.lib.directory.model.ClassInviteModeEnum
import org.openeel.lib.directory.model.FamilyMemberInvite
import org.openeel.lib.directory.model.Invite2
import org.openeel.lib.directory.model.NewUserInvite
import org.openeel.lib.directory.model.PersonRoleEnum

val Invite2.roleLabel: StringResource
    get() = when(this) {
        is NewUserInvite -> this.role.label

        is ClassInvite -> if(this.inviteMode == ClassInviteModeEnum.VIA_PARENT) {
            PersonRoleEnum.PARENT.label
        }else {
            this.role.label
        }

        is FamilyMemberInvite -> {
            PersonRoleEnum.PARENT.label
        }
    }
