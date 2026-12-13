package org.openeel.shared.viewmodel.person.setusernameandpassword

import androidx.lifecycle.SavedStateHandle
import androidx.navigation.toRoute
import io.github.aakira.napier.Napier
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.koin.core.component.KoinScopeComponent
import org.koin.core.component.inject
import org.koin.core.scope.Scope
import org.openeel.lib.dataloadstate.DataLoadParams
import org.openeel.lib.dataloadstate.ext.dataOrNull
import org.openeel.lib.directory.OpenEelDirectory
import org.openeel.lib.directory.resources.ext.findByGuid
import org.openeel.shared.domain.account.AppAccountManager
import org.openeel.shared.domain.account.setpassword.EncryptPersonPasswordUseCase
import org.openeel.shared.domain.account.validatepassword.ValidatePasswordUseCase
import org.openeel.shared.generated.resources.Res
import org.openeel.shared.generated.resources.save
import org.openeel.shared.generated.resources.set_password
import org.openeel.shared.navigation.CreateAccountSetPassword
import org.openeel.shared.navigation.ManageAccount
import org.openeel.shared.navigation.NavCommand
import org.openeel.shared.navigation.PersonDetail
import org.openeel.shared.resources.UiText
import org.openeel.shared.util.exception.getUiTextOrGeneric
import org.openeel.shared.util.ext.asUiText
import org.openeel.shared.viewmodel.OpenEelViewModel
import org.openeel.shared.viewmodel.app.appstate.ActionBarButtonUiState
import kotlin.time.Clock

data class CreateAccountSetPasswordUiState(
    val password: String = "",
    val passwordErr: UiText? = null,
)

class CreateAccountSetPasswordViewModel(
    savedStateHandle: SavedStateHandle,
    accountManager: AppAccountManager,
    private val validatePasswordUseCase: ValidatePasswordUseCase,
    private val encryptPersonPasswordUseCase: EncryptPersonPasswordUseCase
) : OpenEelViewModel(savedStateHandle), KoinScopeComponent {

    override val scope: Scope = accountManager.requireActiveAccountScope()

    private val openEelDirectory: OpenEelDirectory by inject()

    private val route: CreateAccountSetPassword = savedStateHandle.toRoute()

    private val _uiState = MutableStateFlow(CreateAccountSetPasswordUiState())

    val uiState = _uiState.asStateFlow()

    init {
        _appUiState.update {
            it.copy(
                title = Res.string.set_password.asUiText(),
                hideBottomNavigation = true,
                actionBarButtonState = ActionBarButtonUiState(
                    text = Res.string.save.asUiText(),
                    visible = true,
                    onClick = ::onClickSave
                )
            )
        }
    }

    fun onPasswordChanged(password: String) {
        _uiState.update { it.copy(password = password) }
    }

    fun onClickSave() {
        try {
            validatePasswordUseCase(uiState.value.password)
        } catch (t: Throwable) {
            _uiState.update { it.copy(passwordErr = t.getUiTextOrGeneric()) }
            return
        }

        launchWithLoadingIndicator {
            try {
                requireNotNull(openEelDirectory.personPasswordResource).store(
                    listOf(
                        encryptPersonPasswordUseCase(
                            EncryptPersonPasswordUseCase.Request(
                                personGuid = route.guid,
                                password = uiState.value.password
                            )
                        )
                    )
                )

                route.username?.let { username ->
                    val person = openEelDirectory.personDirectoryResource.findByGuid(
                        DataLoadParams(), route.guid
                    ).dataOrNull() ?: throw IllegalStateException("Person not found")

                    openEelDirectory.personDirectoryResource.store(
                        listOf(
                            person.copy(
                                username = username,
                                lastModified = Clock.System.now(),
                            )
                        )
                    )
                }

                _navCommandFlow.tryEmit(
                    NavCommand.Navigate(
                        ManageAccount(guid = route.guid),
                        popUpToClass = PersonDetail::class,
                        popUpToInclusive = true,
                    )
                )

            } catch (e: Throwable) {
                Napier.e("Error saving password and username", e)
            }
        }
    }
}