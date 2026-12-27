package org.openeel.app.view.sharedschooldevice.login

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import org.openeel.app.components.OpenEelPersonAvatar
import org.openeel.datalayer.db.school.ext.fullName
import org.openeel.lib.directory.model.Person
import org.openeel.lib.dataloadstate.ext.dataOrNull
import org.openeel.datalayer.school.PersonDataSource
import org.openeel.datalayer.school.model.Person
import org.openeel.lib.dataloadstate.ext.dataOrNull
import org.openeel.shared.viewmodel.sharedschooldevice.login.LoginSelectStudentUiState
import org.openeel.shared.viewmodel.sharedschooldevice.login.LoginSelectStudentViewModel

@Composable
fun LoginSelectStudentScreen(
    viewModel: LoginSelectStudentViewModel,
) {
    val uiState by viewModel.uiState.collectAsState()
    LoginSelectStudentScreen(
        uiState = uiState,
        onClickStudent = viewModel::onClickStudent,
    )
}

@Composable
fun LoginSelectStudentScreen(
    uiState: LoginSelectStudentUiState,
    onClickStudent: (Person) -> Unit,
) {
    val students = uiState.students.dataOrNull().orEmpty()

    LazyColumn(modifier = Modifier.fillMaxSize()) {
        items(
            items = students,
            key = { it.guid },
            contentType = { PersonDataSource.ENDPOINT_NAME },
        ) { student ->
            ListItem(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onClickStudent(student)
                    },

                leadingContent = {
                    OpenEelPersonAvatar(name = student.fullName())
                },

                headlineContent = {
                    Text(text = student.fullName())
                }
            )
        }
    }
}
