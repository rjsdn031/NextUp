package lab.p4c.nextup.feature.privacy.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lab.p4c.nextup.R
import lab.p4c.nextup.app.ui.components.ThrottleButton
import lab.p4c.nextup.app.ui.theme.NextUpTheme
import lab.p4c.nextup.app.ui.theme.NextUpThemeTokens
import lab.p4c.nextup.feature.privacy.data.PrivacyConsent

@Composable
fun FirstLaunchPrivacyConsent(viewModel: PrivacyConsentViewModel = hiltViewModel()) {
    val consent by viewModel.consent.collectAsStateWithLifecycle()
    if (consent == PrivacyConsent.NOT_DECIDED) {
        PrivacyConsentDialog(viewModel = viewModel)
    }
}

@Composable
fun PrivacyConsentSettings(viewModel: PrivacyConsentViewModel = hiltViewModel()) {
    val consent by viewModel.consent.collectAsStateWithLifecycle()
    var showConsentDialog by rememberSaveable { mutableStateOf(false) }
    var showWithdrawalDialog by rememberSaveable { mutableStateOf(false) }

    PrivacyConsentSettingsCard(
        isGranted = consent.isGranted,
        isSaving = viewModel.isSaving,
        errorMessage = viewModel.errorMessage,
        onAction = {
            if (consent.isGranted) showWithdrawalDialog = true
            else showConsentDialog = true
        },
    )

    if (showWithdrawalDialog) {
        PrivacyDialog(
            title = stringResource(R.string.privacy_consent_withdraw_confirmation),
            onDismissRequest = { showWithdrawalDialog = false },
        ) {
            PrivacyDialogActions(
                declineText = stringResource(R.string.privacy_consent_withdraw_no),
                confirmText = stringResource(R.string.privacy_consent_withdraw_yes),
                onDecline = { showWithdrawalDialog = false },
                onConfirm = {
                    showWithdrawalDialog = false
                    viewModel.setConsent(false)
                },
            )
        }
    }

    if (showConsentDialog) {
        PrivacyConsentDialog(
            viewModel = viewModel,
            onSaved = { showConsentDialog = false },
            onDismissRequest = { showConsentDialog = false },
        )
    }
}

@Composable
private fun PrivacyConsentSettingsCard(
    isGranted: Boolean,
    isSaving: Boolean,
    errorMessage: String?,
    onAction: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        ListItem(
            headlineContent = { Text(stringResource(R.string.privacy_consent_setting_title)) },
            supportingContent = {
                Text(
                    text = errorMessage ?: stringResource(R.string.privacy_consent_setting_summary),
                    color = if (errorMessage == null) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.error,
                )
            },
            trailingContent = {
                ThrottleButton(
                    enabled = !isSaving,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    colors = if (isGranted) {
                        ButtonDefaults.buttonColors(
                            containerColor = NextUpThemeTokens.colors.surfaceHover,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        ButtonDefaults.buttonColors()
                    },
                    onClick = onAction,
                ) {
                    Text(
                        text = stringResource(
                            if (isGranted) R.string.privacy_consent_withdraw
                            else R.string.privacy_consent_agree,
                        ),
                    )
                }
            },
        )
    }
}

@Composable
private fun PrivacyConsentDialog(
    viewModel: PrivacyConsentViewModel,
    onSaved: () -> Unit = {},
    onDismissRequest: (() -> Unit)? = null,
) {
    PrivacyConsentDialogContent(
        isSaving = viewModel.isSaving,
        errorMessage = viewModel.errorMessage,
        onConsent = { granted -> viewModel.setConsent(granted, onSaved) },
        onDismissRequest = onDismissRequest,
    )
}

@Composable
private fun PrivacyConsentDialogContent(
    isSaving: Boolean,
    errorMessage: String?,
    onConsent: (Boolean) -> Unit,
    onDismissRequest: (() -> Unit)? = null,
) {
    var collectionAgreed by rememberSaveable { mutableStateOf(false) }
    var transferAgreed by rememberSaveable { mutableStateOf(false) }

    PrivacyDialog(
        title = stringResource(R.string.privacy_consent_title),
        onDismissRequest = if (isSaving) null else onDismissRequest,
    ) {
        PrivacyConsentOption(
            text = stringResource(R.string.privacy_consent_collection_label),
            summary = stringResource(R.string.privacy_consent_collection_summary),
            checked = collectionAgreed,
            enabled = !isSaving,
            onCheckedChange = { collectionAgreed = it },
        )
        Spacer(Modifier.height(12.dp))
        PrivacyConsentOption(
            text = stringResource(R.string.privacy_consent_transfer_label),
            summary = stringResource(R.string.privacy_consent_transfer_summary),
            checked = transferAgreed,
            enabled = !isSaving,
            onCheckedChange = { transferAgreed = it },
        )
        PrivacyPolicyLink(modifier = Modifier.align(Alignment.End))
        errorMessage?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = MaterialTheme.colorScheme.error)
        }
        Spacer(Modifier.height(12.dp))
        PrivacyDialogActions(
            declineText = stringResource(R.string.privacy_consent_decline),
            confirmText = stringResource(R.string.privacy_consent_accept),
            onDecline = { onConsent(false) },
            onConfirm = { onConsent(true) },
            enabled = !isSaving,
            confirmEnabled = collectionAgreed && transferAgreed && !isSaving,
        )
    }
}

@Composable
private fun PrivacyDialog(
    title: String,
    onDismissRequest: (() -> Unit)?,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = { onDismissRequest?.invoke() },
        properties = DialogProperties(
            dismissOnBackPress = onDismissRequest != null,
            dismissOnClickOutside = onDismissRequest != null,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 420.dp).padding(horizontal = 16.dp).fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(24.dp))
                content()
            }
        }
    }
}

@Composable
private fun PrivacyDialogActions(
    declineText: String,
    confirmText: String,
    onDecline: () -> Unit,
    onConfirm: () -> Unit,
    enabled: Boolean = true,
    confirmEnabled: Boolean = enabled,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(
            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            shape = MaterialTheme.shapes.medium,
            enabled = enabled,
            onClick = onDecline,
        ) {
            Text(
                text = declineText,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        ThrottleButton(
            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            shape = MaterialTheme.shapes.medium,
            enabled = confirmEnabled,
            onClick = onConfirm,
        ) {
            Text(text = confirmText, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun PrivacyConsentOption(
    text: String,
    summary: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().toggleable(
            value = checked,
            enabled = enabled,
            role = Role.Checkbox,
            onValueChange = onCheckedChange,
        ),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = Icons.Default.Check,
            contentDescription = null,
            tint = if (checked) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.padding(top = 12.dp, end = 8.dp).size(20.dp),
        )
        Column(
            modifier = Modifier.weight(1f).padding(top = 12.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(text, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PrivacyPolicyLink(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val url = stringResource(R.string.privacy_policy_url)
    var cannotOpen by remember { mutableStateOf(false) }

    Column(modifier = modifier) {
        TextButton(onClick = {
            cannotOpen = !openPrivacyPolicy(context, url)
        }) { Text(stringResource(R.string.privacy_policy_link)) }
        if (cannotOpen) PrivacyPolicyUnavailable(url)
    }
}

@Composable
private fun PrivacyPolicyUnavailable(url: String) {
    Text(stringResource(R.string.privacy_policy_browser_unavailable))
    SelectionContainer { Text(url, style = MaterialTheme.typography.bodySmall) }
}

private fun openPrivacyPolicy(context: Context, url: String): Boolean = try {
    context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
    true
} catch (_: ActivityNotFoundException) {
    false
} catch (_: SecurityException) {
    false
}

@Preview
@Composable
fun PrivacyConsentPreview() {
    NextUpTheme {
        PrivacyConsentDialogContent(isSaving = false, errorMessage = null, onConsent = {})
    }
}

@Preview
@Composable
fun PrivacyConsentSettingsPreview() {
    NextUpTheme {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            PrivacyConsentSettingsCard(isGranted = false, isSaving = false, errorMessage = null, onAction = {})
            PrivacyConsentSettingsCard(isGranted = true, isSaving = false, errorMessage = null, onAction = {})
        }
    }
}
