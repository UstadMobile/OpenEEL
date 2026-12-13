package org.openeel.lib.directory.ext

import org.openeel.lib.directory.model.Enrollment
import org.openeel.lib.directory.model.EnrollmentRoleEnum

fun Enrollment.copyAsApproved(): Enrollment {
    val currentRole = role
    return copy(
        role = when (currentRole) {
            EnrollmentRoleEnum.PENDING_TEACHER -> EnrollmentRoleEnum.TEACHER
            EnrollmentRoleEnum.PENDING_STUDENT -> EnrollmentRoleEnum.STUDENT
            else -> currentRole
        }
    )
}