package org.openeel.shared.domain.account.invite

import io.ktor.http.Url
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.Json
import org.koin.core.component.KoinComponent
import org.openeel.credentials.passkey.CreatePasskeyUseCase
import org.openeel.credentials.passkey.OpenEelPasskeyCredential
import org.openeel.credentials.passkey.OpenEelPasswordCredential
import org.openeel.credentials.passkey.OpenEelQRBadgeCredential
import org.openeel.credentials.passkey.OpenEelUserHandle
import org.openeel.credentials.passkey.request.GetPasskeyProviderInfoUseCase
import org.openeel.datalayer.AuthenticatedUserPrincipalId
import org.openeel.lib.directory.OpenEelDirectoryLocal
import org.openeel.datalayer.UidNumberMapper
import org.openeel.datalayer.db.SchoolDatabase
import org.openeel.datalayer.db.school.adapters.toEntity
import org.openeel.datalayer.db.school.adapters.toModel
import org.openeel.datalayer.school.adapters.toPersonPasskey
import org.openeel.lib.directory.ext.accepterEnrollmentRole
import org.openeel.lib.directory.ext.accepterPersonRole
import org.openeel.datalayer.school.ext.copyWithInviteInfo
import org.openeel.lib.directory.ext.isApprovalRequiredNow
import org.openeel.datalayer.school.model.AuthToken
import org.openeel.lib.directory.model.ClassInvite
import org.openeel.lib.directory.model.ClassInviteModeEnum
import org.openeel.lib.directory.model.Enrollment
import org.openeel.lib.directory.model.EnrollmentRoleEnum
import org.openeel.lib.directory.model.Invite2
import org.openeel.lib.directory.model.NewUserInvite
import org.openeel.lib.directory.model.PersonRoleEnum
import org.openeel.lib.directory.model.PersonStatusEnum
import org.openeel.lib.directory.model.StatusEnum
import org.openeel.lib.dataloadstate.throwable.withHttpStatus
import org.openeel.lib.xapi.resources.XapiResource
import org.openeel.libutil.ext.randomString
import org.openeel.shared.domain.account.AuthResponse
import org.openeel.shared.domain.account.authwithpassword.GetTokenAndUserProfileWithCredentialDbImpl
import org.openeel.shared.domain.account.gettokenanduser.GetTokenAndUserProfileWithCredentialUseCase
import org.openeel.shared.domain.account.setpassword.EncryptPersonPasswordUseCase
import org.openeel.shared.domain.account.username.checkusernameunique.CheckUsernameUniqueUseCase
import org.openeel.shared.domain.enrollments.UpdateClazzStudentXapiGroupUseCase
import org.openeel.shared.domain.school.SchoolPrimaryKeyGenerator
import org.openeel.shared.util.di.OpenEelDirectoryLocalProvider
import org.openeel.shared.util.di.XapiResourceForUserProvider
import org.openeel.shared.util.toPerson
import kotlin.time.Clock

/**
 * Server-side use case that handles redeeming an invite: that is when a (new) user client signing up
 * provies both a) invite info and code and b) information about the account they want to create (
 * name, gender, username, password/passkey, etc).
 */
class RedeemInviteUseCaseDb(
    private val schoolDb: SchoolDatabase,
    private val uidNumberMapper: UidNumberMapper,
    private val schoolUrl: Url,
    private val schoolPrimaryKeyGenerator: SchoolPrimaryKeyGenerator,
    private val getTokenAndUserProfileUseCase: GetTokenAndUserProfileWithCredentialUseCase,
    private val xapiResourceProvider: XapiResourceForUserProvider,
    private val openEelDirectoryLocalProvider: OpenEelDirectoryLocalProvider,
    private val json: Json,
    private val getPasskeyProviderInfoUseCase: GetPasskeyProviderInfoUseCase,
    private val encryptPersonPasswordUseCase: EncryptPersonPasswordUseCase,
    private val checkUsernameUniqueUseCase: CheckUsernameUniqueUseCase,
) : RedeemInviteUseCase, KoinComponent {

    override suspend fun invoke(
        redeemRequest: RedeemInviteRequest,
        useActiveUserAuth: Boolean
    ): AuthResponse {
        val inviteFromDb = schoolDb.getInviteEntityDao().getInviteByInviteCode(
            redeemRequest.code
        )?.toModel()
            ?: throw IllegalArgumentException("invite not found for code: ${redeemRequest.code}")
                .withHttpStatus(404)

        val accountGuid = redeemRequest.account.guid

        val isSharedDeviceInvite =
            redeemRequest.invite.accepterPersonRole == PersonRoleEnum.SHARED_SCHOOL_DEVICE
        val approvalRequired = if (isSharedDeviceInvite && useActiveUserAuth) {
            false
        } else {
            inviteFromDb.isApprovalRequiredNow()
        }
        val accountPerson = redeemRequest.accountPersonInfo.toPerson(
            role = redeemRequest.invite.accepterPersonRole,
            username = redeemRequest.account.username,
            guid = accountGuid,
        ).copy(
            status = if(approvalRequired){
                PersonStatusEnum.PENDING_APPROVAL
            }else {
                PersonStatusEnum.ACTIVE
            },
        ).let {
            if(approvalRequired) {
                it.copyWithInviteInfo(
                    invite = redeemRequest.invite,
                    deviceInfo = redeemRequest.deviceInfo
                )
            }else {
                it
            }
        }

        val authenticatedPrincipleId = AuthenticatedUserPrincipalId(accountGuid)
        val xapiResource = xapiResourceProvider(
            schoolUrl = schoolUrl, user = authenticatedPrincipleId,
        )
        val openEelDirectory = openEelDirectoryLocalProvider(
            schoolUrl = schoolUrl, user = authenticatedPrincipleId,
        )

        if(accountPerson.username?.let { checkUsernameUniqueUseCase(it) } != true) {
            throw IllegalArgumentException("Username not unique anymore")
                .withHttpStatus(400)
        }

        openEelDirectory.personDirectoryResource.updateLocal(listOf(accountPerson))

        val enrollmentRole = inviteFromDb.accepterEnrollmentRole(approvalRequired)
        if(enrollmentRole != null && inviteFromDb is ClassInvite
                && inviteFromDb.inviteMode != ClassInviteModeEnum.VIA_PARENT
        ) {
            openEelDirectory.enrollmentDirectoryResource.updateLocal(
                listOf(
                    Enrollment(
                        uid = schoolPrimaryKeyGenerator.primaryKeyGenerator.nextId(
                            Enrollment.TABLE_ID
                        ).toString(),
                        classUid = inviteFromDb.classUid,
                        personUid = accountPerson.guid,
                        role = enrollmentRole,
                        beginDate = Clock.System.now().toLocalDateTime(
                            TimeZone.currentSystemDefault()
                        ).date
                    )
                )
            )

            if(enrollmentRole == EnrollmentRoleEnum.STUDENT) {
                val updateXapiGroupUseCase = UpdateClazzStudentXapiGroupUseCase(
                    openEelDirectory = openEelDirectory,
                    xapiResource = xapiResource,
                    authenticatedUserPrincipalId = authenticatedPrincipleId,
                    schoolUrl = schoolUrl,
                )
                updateXapiGroupUseCase(inviteFromDb.classUid)
            }
        }

        val credential = redeemRequest.account.credential

        val authResponse = when (credential) {
            is OpenEelPasswordCredential -> {
                requireNotNull(openEelDirectory.personPasswordResource).store(
                    listOf(
                        encryptPersonPasswordUseCase(
                            EncryptPersonPasswordUseCase.Request(
                                personGuid = accountGuid,
                                password = credential.password,
                            )
                        )
                    )
                )

                getTokenAndUserProfileUseCase(credential)
            }

            is OpenEelPasskeyCredential -> {
                val passkeyCreatedResult = CreatePasskeyUseCase.PasskeyCreatedResult(
                    openEelUserHandle = OpenEelUserHandle(
                        personUidNum = uidNumberMapper(accountGuid),
                        schoolUrl = schoolUrl
                    ),
                    authenticationResponseJSON = credential.passkeyWebAuthNResponse,
                    passkeyProviderInfo = getPasskeyProviderInfoUseCase(
                        credential.passkeyWebAuthNResponse.response.authenticatorData
                    )
                )

                requireNotNull(openEelDirectory.personPasskeyResource).store(
                    listOf(
                        passkeyCreatedResult.toPersonPasskey(
                            json = json,
                            personGuid = accountPerson.guid,
                            deviceName = redeemRequest.deviceName ?: "Unknown device type",
                        )
                    )
                )

                val token = AuthToken(
                    accessToken = randomString(32),
                    timeCreated = System.currentTimeMillis(),
                    ttl = GetTokenAndUserProfileWithCredentialDbImpl.TOKEN_DEFAULT_TTL,
                )

                val personGuidHash = uidNumberMapper(accountPerson.guid)
                schoolDb.getAuthTokenEntityDao().insert(
                    token.toEntity(
                        pGuid = accountPerson.guid,
                        pGuidHash = personGuidHash,
                        deviceInfo = redeemRequest.deviceInfo,
                    )
                )

                AuthResponse(
                    token = token,
                    person = accountPerson,
                )
            }

            is OpenEelQRBadgeCredential -> {
                throw IllegalArgumentException("Using a QR code badge to redeem invite for new account not yet supported")
            }
            null -> {
                // Handle shared school device case - no credential needed
                // For shared devices, we just create the person account without authentication credentials
                val token = AuthToken(
                    accessToken = randomString(32),
                    timeCreated = System.currentTimeMillis(),
                    ttl = GetTokenAndUserProfileWithCredentialDbImpl.TOKEN_DEFAULT_TTL,
                )

                val personGuidHash = uidNumberMapper(accountPerson.guid)
                schoolDb.getAuthTokenEntityDao().insert(
                    token.toEntity(
                        pGuid = accountPerson.guid,
                        pGuidHash = personGuidHash,
                        deviceInfo = redeemRequest.deviceInfo,
                    )
                )

                AuthResponse(
                    token = token,
                    person = accountPerson,
                )
            }
        }
        markFirstUserInviteAsDeleted(inviteFromDb, openEelDirectory)

        return authResponse
    }
    /**
     * Deletes the invite if it's a first user invite (firstUser = true)
     * This ensures the first user invite can never be used again after the first user signs up
     */
    private suspend fun markFirstUserInviteAsDeleted(
        redeemedInvite: Invite2,
        openEelDirectory: OpenEelDirectoryLocal
    ) {
        // Check if this is a NewUserInvite with firstUser = true
        if (redeemedInvite is NewUserInvite && redeemedInvite.firstUser) {

            val deletedInvite = redeemedInvite.copy(
                status = StatusEnum.TO_BE_DELETED,
                lastModified = Clock.System.now()
            )

            requireNotNull(openEelDirectory.inviteResource).store(listOf(deletedInvite))
        }
    }
}
