package org.openeel.app.view.manageuser.sharefeedback

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import org.openeel.shared.viewmodel.manageuser.sharefeedback.ShareFeedbackViewModel
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Whatsapp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.openeel.shared.generated.resources.ic_stethoscope
import org.openeel.shared.generated.resources.Res
import org.openeel.shared.generated.resources.email_the_developers
import org.openeel.shared.generated.resources.public_forum
import org.openeel.shared.generated.resources.message_on_whatsapp
import org.openeel.shared.generated.resources.share_diagnostic_information

@Composable
fun ShareFeedbackScreen(
    viewModel: ShareFeedbackViewModel
) {
    ShareFeedbackScreen(
        onClickWhatsApp = viewModel::onClickWhatsApp,
        onClickEmail = viewModel::onClickEmail,
        onClickPublicForum = viewModel::onClickPublicForum,
        onClickShareDiagnostics = viewModel::onClickShareDiagnostics,
    )
}

@Composable
fun ShareFeedbackScreen(
    onClickWhatsApp: () -> Unit,
    onClickEmail: () -> Unit,
    onClickPublicForum: () -> Unit,
    onClickShareDiagnostics: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
    ) {

        ListItem(
            modifier = Modifier.clickable {
                onClickWhatsApp()
            },
            headlineContent = { Text(stringResource(Res.string.message_on_whatsapp)) },
            leadingContent = {
                Icon(imageVector = Icons.Outlined.Whatsapp, contentDescription = null)
            }
        )

        ListItem(
            modifier = Modifier.clickable {
                onClickEmail()
            },
            headlineContent = { Text(stringResource(Res.string.email_the_developers)) },
            leadingContent = {
                Icon(imageVector = Icons.Outlined.Email, contentDescription = null)
            }
        )

        ListItem(
            modifier = Modifier.clickable {
                onClickPublicForum()
            },
            headlineContent = { Text(stringResource(Res.string.public_forum)) },
            leadingContent = {
                Icon(imageVector = Icons.Outlined.People, contentDescription = null)
            }
        )

        HorizontalDivider()

        ListItem(
            modifier = Modifier.clickable {
                onClickShareDiagnostics()
            },
            headlineContent = { Text(stringResource(Res.string.share_diagnostic_information)) },
            leadingContent = {
                Icon(painter = painterResource(Res.drawable.ic_stethoscope), contentDescription = null)
            }
        )
    }
}
