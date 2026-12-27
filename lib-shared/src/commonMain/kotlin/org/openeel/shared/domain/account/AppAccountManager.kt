package org.openeel.shared.domain.account

import com.russhwolf.settings.Settings
import com.russhwolf.settings.set
import io.ktor.http.HttpHeaders
import io.ktor.http.Url
import io.ktor.http.headersOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.serialization.json.Json
import org.koin.core.component.KoinComponent
import org.koin.core.scope.Scope
import org.openeel.credentials.passkey.OpenEelCredential
import org.openeel.shared.domain.account.invite.RedeemInviteRequest
import org.openeel.lib.dataloadstate.DataLoadParams
import org.openeel.datalayer.SchoolDirectoryDataSource
import org.openeel.lib.dataloadstate.ext.dataOrNull
import org.openeel.datalayer.respect.model.SchoolDirectoryEntry
import org.openeel.datalayer.school.PersonDataSource
import org.openeel.datalayer.shared.params.GetListCommonParams
import org.openeel.datalayer.school.SchoolPermissionGrantDataSource
import org.openeel.datalayer.school.model.Person
import org.openeel.datalayer.school.model.PersonRoleEnum
import org.openeel.lib.dataloadstate.DataReadyState
import org.openeel.datalayer.respect.model.OpenEELDirectoryConfig
import org.openeel.lib.directory.resources.PersonDirectoryResource
import org.openeel.lib.directory.resources.ext.findByGuid
import org.openeel.lib.directory.resources.SchoolPermissionGrantResource
import org.openeel.lib.directory.OpenEelDirectory
import org.openeel.lib.directory.model.Person
import org.openeel.lib.directory.model.PersonRoleEnum
import org.openeel.libutil.util.putDebugCrashCustomData
import org.openeel.shared.domain.account.gettokenanduser.GetTokenAndUserProfileWithCredentialUseCase
import org.openeel.shared.domain.account.invite.RedeemInviteUseCase
import org.openeel.shared.domain.school.MakeSchoolPathDirUseCase
import org.openeel.shared.util.di.SchoolDirectoryEntryScopeId
import org.openeel.shared.util.di.UserAccountScopeId
import org.openeel.shared.util.ext.isSameAccount

/**
 *
 * @property accounts all the accounts that the user has signed in. The user can use the account
 *           switcher to switch between them.
 */
class AppAccountManager(
    private val settings: Settings,
    private val json: Json,
    private val tokenManager: TokenManager,
    private val appDataSource: SchoolDirectoryDataSource,
): KoinComponent {

    private val _storedAccounts = MutableStateFlow<List<UserAccount>>(
        value = settings.getStringOrNull(SETTINGS_KEY_STORED_ACCOUNTS)?.let {
            json.decodeFromString(it)
        } ?: emptyList()
    )

    val accounts = _storedAccounts.asStateFlow()

    val activeSession: UserSession?
        get() = _activeSession.value

    private val _activeSession = MutableStateFlow(
        settings.getStringOrNull(SETTINGS_KEY_ACTIVE_SESSION)?.let {
            json.decodeFromString(UserSession.serializer(), it)
        }
    )

    private val coroutineScope = CoroutineScope(Dispatchers.Default + Job())

    /**
     * The active account is the stored account that the user has currently
     * selected (eg the one normally displayed in the top right). The active account is null
     * if the user is not currently signed in.
     */
    val activeAccount: UserAccount?
        get() {
            val activeSessionVal = _activeSession.value ?: return null
            return _storedAccounts.value.firstOrNull {
                it.isSameAccount(activeSessionVal.account)
            }
        }

    val selectedAccountFlow: Flow<UserAccount?> = _storedAccounts.combine(
        _activeSession
    ) { accountList, activeSession ->
        if(activeSession == null) {
            null
        } else {
            accountList.firstOrNull { activeSession.account.isSameAccount(it) }
        }
    }

    val selectedAccountAndPersonFlow: Flow<UserSessionAndPerson?> = channelFlow {
        _activeSession.collectLatest { session ->
            if(session != null) {
                val accountScope = getOrCreateAccountScope(session.account)
                val openEelDirectory: OpenEelDirectory = accountScope.get()

                openEelDirectory.personDirectoryResource.listAsFlow(
                    loadParams = DataLoadParams(),
                    params = PersonDirectoryResource.GetListParams(
                        filterByPersonGuid = session.activePersonUid,
                        includeRelated = true,
                    )
                ).combine(
                    //this could check if shared device mode is enabled at all - avoid running if not
                    //needed
                    flow = openEelDirectory.personDirectoryResource.listAsFlow(
                        loadParams = DataLoadParams(),
                        params = PersonDirectoryResource.GetListParams(
                            filterByPersonGuid = session.account.userGuid,
                            filterByPersonRole = PersonRoleEnum.SHARED_SCHOOL_DEVICE,
                        ),
                    )
                ) { persons, sharedDevice ->
                    Pair(persons, sharedDevice)
                }.collect { (persons, sharedDevice) ->
                    val personsVal = persons.dataOrNull()
                    send(
                        element = personsVal?.firstOrNull {
                            it.guid == session.activePersonUid
                        }?.let { activeProfilePerson ->
                            UserSessionAndPerson(
                                session = session,
                                person = activeProfilePerson,
                                sharedDevice = sharedDevice.dataOrNull()?.firstOrNull(),
                                relatedPersons = personsVal.filterNot {
                                    it.guid == session.activePersonUid
                                },
                            )
                        }
                    )
                }
            }else {
                send(null)
            }
        }
    }.shareIn(coroutineScope, SharingStarted.Eagerly, replay = 1)

    init {
        putDebugCrashCustomData("SelectedAccount", activeAccount.toString())
    }

    /**
     * Login a user with the given credentials
     */
    suspend fun login(
        credential: OpenEelCredential,
        schoolUrl: Url,
    ) : AuthResponse {
        val schoolScopeId = SchoolDirectoryEntryScopeId(schoolUrl, null)
        val schoolScope = getKoin().getOrCreateScope<SchoolDirectoryEntry>(
            schoolScopeId.scopeId
        )

        val authUseCase: GetTokenAndUserProfileWithCredentialUseCase = schoolScope.get()
        val authResponse = authUseCase(credential)

        val schoolDirectoryEntry = appDataSource.schoolDirectoryEntryResource
            .getSchoolDirectoryEntryByUrl(schoolUrl)
            .dataOrNull() ?: throw IllegalStateException()

        val userAccount = UserAccount(
            userGuid = authResponse.person.guid,
            schoolUrl = schoolUrl,
            directoryConfig = schoolDirectoryEntry.directory,
            xapiConfig = XapiConfig(apiUrl = schoolDirectoryEntry.xapi),
        )

        initSession(authResponse, UserSession(userAccount, null))

        return authResponse
    }

    suspend fun startSession(
        authResponse: AuthResponse,
        schoolUrl: Url,
    ) {
        val schoolDirectoryEntry = appDataSource.schoolDirectoryEntryResource
            .getSchoolDirectoryEntryByUrl(schoolUrl)
            .dataOrNull() ?: throw IllegalStateException("School directory entry is unavailable")

        initSession(
            authResponse = authResponse,
            session = UserSession(
                account = UserAccount(
                    userGuid = authResponse.person.guid,
                    schoolUrl = schoolUrl,
                    directoryConfig = schoolDirectoryEntry.directory,
                    xapiConfig = XapiConfig(apiUrl = schoolDirectoryEntry.xapi),
                ),
                profilePersonUid = null,
            ),
        )
    }

    @Suppress("unused")
    /**
     * Register a new user by redeeming an invite.
     * @param redeemInviteRequest the request to redeem the invite
     * @param schoolUrl [Url] of the school on which to register
     * @param useActiveUserAuth true if currently active user's authentication should be used when
     *        making the redeem request. This is required when enabling shared device mode: the
     *        teacher/admin's credentials are required for the invite redeem to go through without
     *        requiring approval. See [RedeemInviteUseCase].
     */
    suspend fun register(
        redeemInviteRequest: RedeemInviteRequest,
        schoolUrl: Url,
        useActiveUserAuth: Boolean,
    ): Person {
        val schoolScopeId = SchoolDirectoryEntryScopeId(
            schoolUrl, null,
        )
        val schoolScope = getKoin().getOrCreateScope<SchoolDirectoryEntry>(
            schoolScopeId.scopeId
        )

        val redeemInviteUseCase: RedeemInviteUseCase = schoolScope.get()
        val authResponse = redeemInviteUseCase(redeemInviteRequest, useActiveUserAuth)

        val schoolDirectoryEntry = appDataSource.schoolDirectoryEntryResource.getSchoolDirectoryEntryByUrl(
            schoolUrl
        ).dataOrNull() ?: throw IllegalStateException()

        initSession(
            authResponse = authResponse,
            session = UserSession(
                account = UserAccount(
                    userGuid = authResponse.person.guid,
                    schoolUrl = schoolUrl,
                    directoryConfig = schoolDirectoryEntry.directory,
                    xapiConfig = XapiConfig(apiUrl = schoolDirectoryEntry.xapi),
                ),
                profilePersonUid = null,
            )
        )

        return authResponse.person
    }

    private suspend fun initSession(
        authResponse: AuthResponse,
        session: UserSession,
    ) {
        val schoolScope: Scope = getKoin().getOrCreateScope<SchoolDirectoryEntry>(
            SchoolDirectoryEntryScopeId(
                schoolUrl = session.account.schoolUrl,
                accountPrincipalId = null,
            ).scopeId
        )
        tokenManager.storeToken(session.account.scopeId, authResponse.token)

        val accountScope = getOrCreateAccountScope(session.account)

        if (session.account.directoryConfig is OpenEELDirectoryConfig) {
            val openEelDirectory: OpenEelDirectory = accountScope.get()

            //Ensure the active user is loaded into the database
            openEelDirectory.personDirectoryResource.list(
                loadParams = DataLoadParams(),
                params = PersonDirectoryResource.GetListParams(
                    filterByPersonGuid = authResponse.person.guid,
                    includeRelated = true,
                )
            )

            //Load school permission grants (rules)
            requireNotNull(openEelDirectory.schoolPermissionGrantResource).list(
                DataLoadParams(), SchoolPermissionGrantResource.GetListParams()
            ).dataOrNull() ?: throw IllegalStateException("Could not load permission grants")
        }

        //now we can get the datalayer by creating a UserAccount scope
        val mkDirUseCase: MakeSchoolPathDirUseCase? = schoolScope.getOrNull()
        mkDirUseCase?.invoke()

        _activeSession.value = session

        if(!_storedAccounts.value.any { it.isSameAccount(session.account) }) {
            val newValue = _storedAccounts.updateAndGet { prev ->
                listOf(session.account) + prev
            }

            settings[SETTINGS_KEY_STORED_ACCOUNTS] = json.encodeToString(newValue)
        }

        settings[SETTINGS_KEY_ACTIVE_SESSION] = json.encodeToString(session)

        putDebugCrashCustomData("SelectedAccount", activeAccount.toString())
    }


    /**
     * Remove the given account from the list of stored accounts. If the given account is also the
     * used for the active session, the session is ended and the active session will be null (e.g.
     * when the user logs out).
     */
    @Suppress("RedundantSuspendModifier") //Likely needs to be suspended to communicate to server
    suspend fun removeAccount(account: UserAccount) {
        _activeSession.update { prev ->
            if(prev?.account?.isSameAccount(account) == true )
                null
            else
                prev
        }

        val accountScope = getOrCreateAccountScope(account)
        accountScope.close()

        tokenManager.removeToken(account.scopeId)

        val storedAccountsToCommit = _storedAccounts.updateAndGet { prev ->
            prev.filterNot {
                it.isSameAccount(account)
            }
        }

        settings[SETTINGS_KEY_STORED_ACCOUNTS] = json.encodeToString(storedAccountsToCommit)

        val accountsOnRealmScope = accounts.value.count {
            it.schoolUrl == account.schoolUrl
        }

        if(accountsOnRealmScope == 0) {
            //close it
            val schoolScopeId = SchoolDirectoryEntryScopeId(
                schoolUrl = account.schoolUrl, accountPrincipalId = null
            )
            val schoolScope = getKoin().getScopeOrNull(schoolScopeId.scopeId)
            schoolScope?.close()
        }

    }

    /**
     * Logs in a user on a shared device by switching to an existing profile without creating a new account.
     *
     * This function is specifically designed for shared device scenarios where:
     * - Users scan a QR code to access the device
     * - We want to switch to their existing profile rather than creating a new account
     * - The device remains shared but the active user context changes
     **/
    suspend fun loginAsProfileOnSharedDevice(
        credential: OpenEelCredential,
        schoolUrl: Url,
    ): AuthResponse {
        val schoolScopeId = SchoolDirectoryEntryScopeId(schoolUrl, null)
        val schoolScope = getKoin().getOrCreateScope<SchoolDirectoryEntry>(
            schoolScopeId.scopeId
        )

        val authUseCase: GetTokenAndUserProfileWithCredentialUseCase = schoolScope.get()
        val authResponse = authUseCase(credential)

        switchProfile(authResponse.person.guid)

        return authResponse
    }

    fun switchAccount(account: UserAccount) {
        if(!_storedAccounts.value.any { it.isSameAccount(account) }) {
            throw IllegalArgumentException("switchAccount: account not stored/available")
        }

        val newSession = UserSession(account, null)
        _activeSession.value = newSession
        settings[SETTINGS_KEY_ACTIVE_SESSION] = json.encodeToString(newSession)
        putDebugCrashCustomData("SelectedAccount", activeAccount.toString())
    }

    /**
     * When the RespectAccount scope is created it MUST be linked to the parent school scope.
     */
    fun getOrCreateAccountScope(account: UserAccount): Scope {
        return getKoin().getOrCreateScope<UserAccount>(account.scopeId)
    }

    fun requireActiveAccountScope(): Scope {
        return activeAccount?.let { getOrCreateAccountScope(it) }
            ?: throw IllegalStateException("require scope for selected account: no account selected")
    }

    fun requireActiveSchoolUrl(): Url {
        return activeAccount?.schoolUrl
            ?: throw IllegalStateException("require school url for active account: no account selected")
    }

    fun getAccountByScope(
        userAccountScopeId: UserAccountScopeId
    ): UserAccount {
        return accounts.value.firstOrNull {
            it.schoolUrl == userAccountScopeId.schoolUrl &&
                    it.userGuid == userAccountScopeId.accountPrincipalId?.guid
        } ?: throw IllegalArgumentException("Account not found $userAccountScopeId")
    }


    /**
     * Sometimes the active person is NOT the account holder; e.g.:
     * a) When a session is started for a child using a parent account
     * b) When a session is started using shared device mode.
     *
     * @param personUid the person to switch to e.g. the PersonUid for the child when a session is
     *        started using the parents profile or the self-selected student in shared device mode.
     */
    suspend fun switchProfile(
        personUid: String,
        isParentInitiatedChildSession: Boolean = false
    ) {
        val currentSession = _activeSession.value
            ?: throw IllegalStateException("switchProfile: no active session")

        if(!_storedAccounts.value.any { it.isSameAccount(currentSession.account) }) {
            throw IllegalArgumentException("switchProfile: account not stored/available")
        }

        val accountScope = getOrCreateAccountScope(currentSession.account)
        val openEelDirectory: OpenEelDirectory = accountScope.get()

        val personInDb = openEelDirectory.personDirectoryResource.list(
            loadParams = DataLoadParams(
                requestHeaders = headersOf(
                    HttpHeaders.CacheControl to listOf("only-if-cached"),
                )
            ),
            params = PersonDataSource.GetListParams(
                common = GetListCommonParams(guid = personUid)
            ),
        )

        if(personInDb !is DataReadyState) {
            val personLoaded = openEelDirectory.personDirectoryResource.list(
                loadParams = DataLoadParams(),
                params = PersonDataSource.GetListParams(
                    common = GetListCommonParams(guid = personUid)
                ),
            )

            if(personLoaded !is DataReadyState)
                throw IllegalStateException("SwitchProfile: could not load personUid $personUid into local db")
        }

        val newSession = currentSession.copy(
            profilePersonUid = personUid,
            isParentInitiatedChildSession = isParentInitiatedChildSession
        )
        _activeSession.value = newSession
        settings[SETTINGS_KEY_ACTIVE_SESSION] = json.encodeToString(newSession)

        putDebugCrashCustomData("SelectedAccount", activeAccount.toString())
    }


    companion object {

        const val SETTINGS_KEY_STORED_ACCOUNTS = "accountmanager-storedaccounts"

        const val SETTINGS_KEY_ACTIVE_SESSION = "accountmanager-activesession"
    }
}
