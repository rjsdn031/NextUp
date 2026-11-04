package lab.p4c.nextup.feature.settings.ui.experiment

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import lab.p4c.nextup.app.ui.components.ThrottleButton
import lab.p4c.nextup.app.ui.components.ThrottleIconButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExperimentInfoScreen(
    navController: NavController,
    vm: ExperimentInfoViewModel = hiltViewModel()
) {
    val info by vm.info.collectAsState()
    val uiState by vm.uiState.collectAsState()
    val userId by vm.userId.collectAsState()

    var name by remember { mutableStateOf("") }
    var age by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("") }
    var isEditing by remember { mutableStateOf(true) }

    val hasSaved = info != null
    val isBusy = uiState.isSaving

    val isFormValid = name.trim().isNotEmpty() &&
            age.toIntOrNull() != null &&
            gender.isNotBlank()

    LaunchedEffect(info) {
        info?.let {
            name = it.name
            age = it.age.toString()
            gender = when (it.gender) {
                "\uB0A8\uC131" -> "Male"
                "\uC5EC\uC131" -> "Female"
                "\uAE30\uD0C0" -> "Other"
                else -> it.gender
            }
            isEditing = false
        } ?: run {
            isEditing = true
        }
    }

    val canEdit = isEditing && !isBusy

    val primaryButtonText = when {
        !hasSaved -> "Save"
        isEditing -> "Save"
        else -> "Edit"
    }

    val primaryButtonEnabled = when {
        isBusy -> false
        hasSaved && !isEditing -> true
        else -> isFormValid
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Participant Information") },
                navigationIcon = {
                    ThrottleIconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null
                        )
                    }
                }
            )
        }
    ) { inner ->
        Column(
            modifier = Modifier
                .padding(inner)
                .padding(16.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            userId?.let { id ->
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Participant ID",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "ID: $id",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                enabled = canEdit,
                label = { Text("Name") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = age,
                onValueChange = { age = it },
                enabled = canEdit,
                label = { Text("Age") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                GenderButton(
                    text = "Male",
                    selected = gender == "Male",
                    onClick = { gender = "Male" },
                    modifier = Modifier.weight(1f),
                    enabled = canEdit
                )

                GenderButton(
                    text = "Female",
                    selected = gender == "Female",
                    onClick = { gender = "Female" },
                    modifier = Modifier.weight(1f),
                    enabled = canEdit
                )

                GenderButton(
                    text = "Other",
                    selected = gender == "Other",
                    onClick = { gender = "Other" },
                    modifier = Modifier.weight(1f),
                    enabled = canEdit
                )
            }

            uiState.errorMessage?.let { msg ->
                Text(
                    text = msg,
                    color = MaterialTheme.colorScheme.error
                )
            }

            ThrottleButton(
                onClick = {
                    if (hasSaved && !isEditing) {
                        isEditing = true
                    } else {
                        vm.save(name, age, gender)
                    }
                },
                enabled = primaryButtonEnabled,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (isBusy) "Saving..." else primaryButtonText)
            }
        }
    }
}
