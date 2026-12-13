package com.bcds.wms.feature.floor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.bcds.wms.core.designsystem.component.BcdsCard
import com.bcds.wms.core.designsystem.component.BcdsOutlinedButton
import com.bcds.wms.core.designsystem.component.BcdsScreen
import com.bcds.wms.core.designsystem.component.InitialsAvatar
import com.bcds.wms.core.designsystem.component.KeyValueRow
import com.bcds.wms.core.designsystem.component.ScreenPadding
import com.bcds.wms.core.designsystem.component.SectionHeader
import com.bcds.wms.core.data.auth.DemoAuthRepository
import com.bcds.wms.core.data.auth.UserProfile
import com.bcds.wms.core.data.session.SessionManager
import com.bcds.wms.core.data.session.SessionState
import com.bcds.wms.core.data.settings.AccountSettings
import com.bcds.wms.core.data.settings.ThemeMode
import com.bcds.wms.core.data.settings.UserPreferences
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val preferences: UserPreferences,
    private val session: SessionManager,
) : ViewModel() {
    val settings = preferences.watch().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AccountSettings())
    val profile: UserProfile?
        get() = (session.state.value as? SessionState.SignedIn)?.profile

    fun setTheme(mode: ThemeMode) = viewModelScope.launch { preferences.setThemeMode(mode) }
    fun setContrast(enabled: Boolean) = viewModelScope.launch { preferences.setHighContrast(enabled) }
    fun setPower(power: Int) = viewModelScope.launch { preferences.setRfidPower(power) }
    fun setBeep(enabled: Boolean) = viewModelScope.launch { preferences.setScanBeep(enabled) }
    fun setVibrate(enabled: Boolean) = viewModelScope.launch { preferences.setScanVibrate(enabled) }
    fun setName(name: String) = viewModelScope.launch { preferences.setDisplayName(name) }
    fun signOut() = session.signOut()
}

@Composable
fun SettingsRoute(
    preferences: UserPreferences,
    session: SessionManager,
    onBack: () -> Unit,
    viewModel: SettingsViewModel = viewModel { SettingsViewModel(preferences, session) },
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val profile = viewModel.profile
    val shownName = settings.displayName.ifBlank { profile?.fullName ?: "Floor worker" }
    BcdsScreen("Settings", "This account and device", onBack) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BcdsCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    InitialsAvatar(shownName, size = 48.dp)
                    Column(Modifier.weight(1f)) {
                        Text(shownName, style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (profile?.userId == DemoAuthRepository.PROFILE.userId) DemoAuthRepository.EMAIL else "Work account",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            "${profile?.role?.name ?: "STANDARD"} · ${profile?.storeName ?: "MAIN"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            SectionHeader("Account")
            OutlinedTextField(
                value = settings.displayName,
                onValueChange = viewModel::setName,
                label = { Text("Display name") },
                placeholder = { Text(profile?.fullName ?: "Floor worker") },
                supportingText = { Text("Shown on Home.") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            SectionHeader("Appearance")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.themeMode == mode,
                        onClick = { viewModel.setTheme(mode) },
                        label = {
                            Text(
                                when (mode) {
                                    ThemeMode.SYSTEM -> "System"
                                    ThemeMode.LIGHT -> "Light"
                                    ThemeMode.DARK -> "Dark"
                                },
                            )
                        },
                    )
                }
            }
            SettingSwitch(
                title = "High contrast",
                body = "Darker status colours and stronger outlines. Uses the light high-contrast theme.",
                checked = settings.highContrast,
                onChecked = viewModel::setContrast,
            )
            SectionHeader("Scanner")
            BcdsCard {
                KeyValueRow("RFID power", "${settings.rfidPower}")
                Slider(
                    value = settings.rfidPower.toFloat(),
                    onValueChange = { viewModel.setPower(it.toInt()) },
                    valueRange = 10f..30f,
                )
            }
            SettingSwitch("Scan beep", "Play a sound when a code is accepted.", settings.scanBeep, viewModel::setBeep)
            SettingSwitch("Vibrate", "Vibrate when a code is accepted.", settings.scanVibrate, viewModel::setVibrate)
            SectionHeader("Session")
            Text(
                "This handheld signs you out after 15 minutes with no use.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            BcdsOutlinedButton(onClick = viewModel::signOut, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Text("  Sign out")
            }
            Button(onClick = onBack, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) { Text("Done") }
        }
    }
}

@Composable
private fun SettingSwitch(title: String, body: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    BcdsCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = checked, onCheckedChange = onChecked)
        }
    }
}
