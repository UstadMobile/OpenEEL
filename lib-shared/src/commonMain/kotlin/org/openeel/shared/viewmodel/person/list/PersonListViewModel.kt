package org.openeel.shared.viewmodel.person.list

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.component.KoinScopeComponent
import org.koin.core.component.inject
import org.koin.core.scope.Scope
import org.openeel.datalayer.SchoolDataSource
import org.openeel.datalayer.school.adapters.asListDetails
import org.openeel.datalayer.school.domain.GetWritableRolesListUseCase
import org.openeel.datalayer.school.model.composites.PersonListDetails
import org.openeel.lib.dataloadstate.DataLoadParams
import org.openeel.lib.dataloadstate.DataLoadState
import org.openeel.lib.dataloadstate.DataLoadingState
import org.openeel.lib.dataloadstate.ext.dataOrNull
import org.openeel.lib.dataloadstate.ext.map
import org.openeel.lib.directory.OpenEelDirectory
import org.openeel.lib.directory.model.Person
import org.openeel.lib.directory.model.PersonRoleEnum
import org.openeel.lib.directory.model.PersonStatusEnum
import org.openeel.lib.directory.resources.PersonDirectoryResource
import org.openeel.lib.directory.resources.ext.findByGuid
import org.openeel.shared.domain.account.AppAccountManager
import org.openeel.shared.domain.account.invite.ApproveOrDeclineInviteRequestUseCase
import org.openeel.shared.ext.debounceAfterFirstEmission
import org.openeel.shared.ext.resultExpected
import org.openeel.shared.ext.tryOrShowSnackbarOnError
import org.openeel.shared.generated.resources.Res
import org.openeel.shared.generated.resources.add_new_person
import org.openeel.shared.generated.resources.invite_person
import org.openeel.shared.generated.resources.people
import org.openeel.shared.generated.resources.select_person
import org.openeel.shared.navigation.InvitePerson
import org.openeel.shared.navigation.NavCommand
import org.openeel.shared.navigation.NavResultReturner
import org.openeel.shared.navigation.PersonDetail
import org.openeel.shared.navigation.PersonEdit
import org.openeel.shared.navigation.PersonList
import org.openeel.shared.navigation.sendResultIfResultExpected
import org.openeel.shared.util.ext.asUiText
import org.openeel.shared.viewmodel.OpenEelViewModel
import org.openeel.shared.viewmodel.app.appstate.AppBarSearchUiState
import org.openeel.shared.viewmodel.app.appstate.ExpandableFabIcon
import org.openeel.shared.viewmodel.app.appstate.ExpandableFabItem
import org.openeel.shared.viewmodel.app.appstate.ExpandableFabUiState
import org.openeel.shared.viewmodel.app.appstate.SnackBarDispatcher
import kotlin.time.Duration.Companion.milliseconds


data class PersonListUiState(
    val persons: DataLoadState<List<PersonListDetails>> = DataLoadingState(),
    val showAddPersonItem: Boolean = false,
    val showInvitePersonItem: Boolean = false,
    val isPendingExpanded: Boolean = true,
    val showInvite: Boolean = false,
    val pendingPersons: DataLoadState<List<Person>> = DataLoadingState(),
    val writableRoles: List<PersonRoleEnum> = emptyList(),
) {


    fun showApproveOption(role: PersonRoleEnum): Boolean {
        return role in writableRoles
    }

}

@OptIn(FlowPreview::class)
class PersonListViewModel(
    savedStateHandle: SavedStateHandle,
    accountManager: AppAccountManager,
    private val resultReturner: NavResultReturner,
    private val snackBarDispatcher: SnackBarDispatcher,
) : OpenEelViewModel(savedStateHandle), KoinScopeComponent {

    override val scope: Scope = accountManager.requireActiveAccountScope()

    private val openEelDirectory: OpenEelDirectory by inject()

    private val personDirectory: PersonDirectoryResource by inject()

    private val _uiState = MutableStateFlow(PersonListUiState())

    val uiState = _uiState.asStateFlow()

    private val route: PersonList = savedStateHandle.toRoute()

    private val getWritableRolesListUseCase: GetWritableRolesListUseCase by inject()

    private val approveOrDeclineInviteRequestUseCase: ApproveOrDeclineInviteRequestUseCase by inject()

    init {
        _appUiState.update {
            it.copy(
                title = if(!route.resultExpected) {
                    Res.string.people.asUiText()
                }else {
                    Res.string.select_person.asUiText()
                },
                expandableFabState = ExpandableFabUiState(
                    visible = false,
                    items = listOf(
                        ExpandableFabItem(
                            icon = ExpandableFabIcon.INVITE,
                            text =  Res.string.invite_person.asUiText(),
                            onClick = ::onClickInvitePerson,
                        ),
                        ExpandableFabItem(
                            icon = ExpandableFabIcon.ADD,
                            text = Res.string.add_new_person.asUiText(),
                            onClick = ::onClickAdd,
                        )
                    )
                ),
                searchState = AppBarSearchUiState(
                    visible = true,
                    searchText = "",
                    onSearchTextChanged = ::onSearchTextChanged
                ),
                showBackButton = route.resultExpected,
                hideBottomNavigation = route.resultExpected,
                userAccountIconVisible = !route.resultExpected,
            )
        }

        viewModelScope.launch {
            accountManager.selectedAccountAndPersonFlow.collect { selectedAcct ->
                val writableRoles = selectedAcct?.person?.roles?.firstOrNull()?.let {
                    getWritableRolesListUseCase(it.roleEnum)
                } ?: emptyList()

                val canAddPerson = !personDirectory.isReadOnly() && writableRoles.isNotEmpty()
                _uiState.update { it.copy(writableRoles = writableRoles) }

                val canInvitePerson = canAddPerson || route.inviteUid != null

                _appUiState.update { prev ->
                    prev.copy(
                        expandableFabState = prev.expandableFabState.copy(
                            visible = canAddPerson && !route.resultExpected
                        )
                    )
                }

                _uiState.update {
                    it.copy(
                        showAddPersonItem = canAddPerson && route.resultExpected,
                        showInvitePersonItem = !personDirectory.isReadOnly()
                                && !route.hideInvite && canInvitePerson
                                && route.resultExpected,
                    )
                }
            }
        }

        viewModelScope.launch {
            _appUiState.map { it.searchState.searchText }
                .distinctUntilChanged()
                .debounceAfterFirstEmission(SEARCH_DEBOUNCE_TIME.milliseconds)
                .collectLatest {
                    openEelDirectory.personDirectoryResource.listAsFlow(
                        loadParams = DataLoadParams(),
                        params = PersonDirectoryResource.GetListParams(
                            filterByName = _appUiState.value.searchState.searchText.takeIf { it.isNotBlank() },
                            filterByPersonRole = route.filterByRole,
                            filterByPersonStatus = PersonStatusEnum.ACTIVE,
                            excludeByPersonRole = PersonRoleEnum.SHARED_SCHOOL_DEVICE,
                        )
                    ).map { state ->
                        state.map { persons -> persons.map { it.asListDetails() } }
                    }.collect { state ->
                        _uiState.update { it.copy(persons = state) }
                    }
                }
        }

        _uiState.update {
            it.copy(
                showInvite = !personDirectory.isReadOnly()
                        && !route.hideInvite && (route.filterByRole != null||route.addToClassUid!=null)
            )
        }

        viewModelScope.launch {
            openEelDirectory.personDirectoryResource.listAsFlow(
                loadParams = DataLoadParams(),
                params = PersonDirectoryResource.GetListParams(
                    filterByPersonStatus = PersonStatusEnum.PENDING_APPROVAL,
                    excludeByPersonRole = PersonRoleEnum.SHARED_SCHOOL_DEVICE,
                )
            ).collect { state ->
                _uiState.update { it.copy(pendingPersons = state) }
            }
        }
    }

    fun onTogglePendingInvites() {
        _uiState.update {
            it.copy(isPendingExpanded = !it.isPendingExpanded)
        }
    }

    fun onSearchTextChanged(text: String) {
        _appUiState.update {
            it.copy(
                searchState = it.searchState.copy(searchText = text)
            )
        }
    }

    fun onClickItem(person: PersonListDetails) {
        if(route.resultExpected) {
            viewModelScope.launch {
                resultReturner.sendResultIfResultExpected(
                    route = route,
                    navCommandFlow = _navCommandFlow,
                    result = openEelDirectory.personDirectoryResource.findByGuid(
                        loadParams = DataLoadParams(),
                        guid = person.guid,
                    ).dataOrNull(),
                )
            }
        }else {
            _navCommandFlow.tryEmit(
                NavCommand.Navigate(PersonDetail(person.guid))
            )
        }
    }


    fun onClickAcceptOrDismissInvite(
        person: Person,
        approved: Boolean,
    ) {
        viewModelScope.launch {
            snackBarDispatcher.tryOrShowSnackbarOnError {
                approveOrDeclineInviteRequestUseCase(
                    personUid = person.guid,
                    approved = approved,
                )
            }
        }
    }

    fun onClickAdd() {
        _navCommandFlow.tryEmit(
            NavCommand.Navigate(
                PersonEdit.create(
                    null,
                    resultDest = route.resultDest,
                    presetRole = route.filterByRole
                )
            )
        )
    }

    fun onClickInvitePerson() {
        _navCommandFlow.tryEmit(
            NavCommand.Navigate(
                InvitePerson.create(
                    invitePersonOptions = if(route.inviteUid != null) {
                        InvitePerson.ClassInviteOptions(
                            inviteUid = route.inviteUid
                        )
                    }else {
                        InvitePerson.NewUserInviteOptions(
                            presetRole = route.filterByRole
                        )
                    }
                )
            )
        )
    }


    companion object {

        const val SEARCH_DEBOUNCE_TIME = 500
    }

}