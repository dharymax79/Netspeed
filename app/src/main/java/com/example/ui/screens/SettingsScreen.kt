package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppThemeMode
import com.example.data.model.DataLimitPeriod
import com.example.data.model.DataLimitScope
import com.example.data.model.QuotaStatus
import com.example.data.model.SpeedUnit
import com.example.data.model.StatusBarSpeedMode
import com.example.data.model.UserPreferences
import com.example.data.monitor.DataAlertNotifier
import com.example.data.monitor.SpeedFormatter
import com.example.ui.components.DataLimitConfigDialog
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    quotaStatus: QuotaStatus,
    snackbarHostState: SnackbarHostState,
    onSetSpeedUnit: (SpeedUnit) -> Unit,
    onSetLiveNotification: (Boolean) -> Unit,
    onSetShowUsageInNotif: (Boolean) -> Unit,
    onSetQuietWhenOffline: (Boolean) -> Unit,
    onSetStatusBarSpeedMode: (StatusBarSpeedMode) -> Unit,
    onSetAutoStartOnBoot: (Boolean) -> Unit,
    onSetThemeMode: (AppThemeMode) -> Unit,
    onSetDataLimitEnabled: (Boolean) -> Unit,
    onUpdateDataLimitConfig: (Long, DataLimitPeriod, DataLimitScope) -> Unit,
    onResetAlertCycle: () -> Unit,
    onResetSessionPeaks: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showLimitDialog by remember { mutableStateOf(false) }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            onSetLiveNotification(true)
        }
    }

    val peaksResetMsg = stringResource(R.string.session_peaks_reset_done)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            // Section 1: Data Usage Limit & 80%/100% Alerts
            item {
                SettingsCard(title = "حد استهلاك البيانات والتنبيهات") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "تفعيل تنبيهات حد الاستهلاك",
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Text(
                                text = "إرسال إشعار تلقائي عند الوصول إلى 80% أو 100% من الحد المحدد",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = preferences.dataLimitEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && !DataAlertNotifier.hasNotificationPermission(context) &&
                                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                                ) {
                                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                onSetDataLimitEnabled(enabled)
                            },
                            modifier = Modifier.testTag("switch_data_limit_enabled"),
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(10.dp))

                    val periodLabel = if (preferences.dataLimitPeriod == DataLimitPeriod.DAILY) "يومي" else "شهري"
                    val scopeLabel = if (preferences.dataLimitScope == DataLimitScope.MOBILE_ONLY) "بيانات الهاتف فقط" else "الكل (Wi-Fi + الهاتف)"

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "الحد الحالي: $periodLabel • $scopeLabel",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = "${SpeedFormatter.formatDataSize(quotaStatus.usedBytes)} / ${SpeedFormatter.formatDataSize(preferences.dataLimitBytes)} (${quotaStatus.percentage}%)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }

                        Button(
                            onClick = { showLimitDialog = true },
                            modifier = Modifier.testTag("settings_edit_data_limit_button"),
                        ) {
                            Text("ضبط الحد")
                        }
                    }

                    if (preferences.dataLimitEnabled && (quotaStatus.alert80Triggered || quotaStatus.alert100Triggered)) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                onResetAlertCycle()
                                scope.launch {
                                    snackbarHostState.showSnackbar("تم إعادة تعيين حالة التنبيهات للدورة الحالية")
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reset_alert_cycle_button"),
                        ) {
                            Text("إعادة تعيين تنبيهات الدورة الحالية")
                        }
                    }
                }
            }

            // Section 2: Live Status Bar Notification
            item {
                SettingsCard(title = stringResource(R.string.section_notification)) {
                    SettingsSwitchRow(
                        title = stringResource(R.string.pref_live_notif),
                        subtitle = stringResource(R.string.pref_live_notif_desc),
                        checked = preferences.liveNotificationEnabled,
                        testTag = "switch_live_notification",
                        onCheckedChange = { enabled ->
                            if (enabled && !DataAlertNotifier.hasNotificationPermission(context) &&
                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                            ) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onSetLiveNotification(enabled)
                            }
                        },
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    SettingsSwitchRow(
                        title = stringResource(R.string.pref_show_usage_in_notif),
                        subtitle = stringResource(R.string.pref_show_usage_in_notif_desc),
                        checked = preferences.showUsageInNotification,
                        testTag = "switch_show_usage_notif",
                        onCheckedChange = onSetShowUsageInNotif,
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    SettingsSwitchRow(
                        title = stringResource(R.string.pref_hide_when_offline),
                        subtitle = stringResource(R.string.pref_hide_when_offline_desc),
                        checked = preferences.quietWhenOffline,
                        testTag = "switch_quiet_offline",
                        onCheckedChange = onSetQuietWhenOffline,
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    SettingsSwitchRow(
                        title = "التشغيل التلقائي بعد إعادة تشغيل الهاتف",
                        subtitle = "إبقاء عداد السرعة ظاهراً في الشريط العلوي تلقائياً عند تشغيل الجهاز",
                        checked = preferences.autoStartOnBoot,
                        testTag = "switch_auto_start_boot",
                        onCheckedChange = onSetAutoStartOnBoot,
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    Text(
                        text = "قيمة العداد في شريط الحالة العلوي (جوار الساعة)",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = preferences.statusBarSpeedMode == StatusBarSpeedMode.DOWNLOAD_ONLY,
                            onClick = { onSetStatusBarSpeedMode(StatusBarSpeedMode.DOWNLOAD_ONLY) },
                            label = { Text("التحميل فقط (↓)") },
                            modifier = Modifier.testTag("statusbar_download_chip"),
                        )
                        FilterChip(
                            selected = preferences.statusBarSpeedMode == StatusBarSpeedMode.TOTAL_COMBINED,
                            onClick = { onSetStatusBarSpeedMode(StatusBarSpeedMode.TOTAL_COMBINED) },
                            label = { Text("الإجمالي (↓ + ↑)") },
                            modifier = Modifier.testTag("statusbar_total_chip"),
                        )
                    }
                }
            }

            // Section 3: Measurement Units
            item {
                SettingsCard(title = stringResource(R.string.section_units)) {
                    RadioOptionRow(
                        title = stringResource(R.string.unit_bytes),
                        selected = preferences.speedUnit == SpeedUnit.BYTES_PER_SEC,
                        testTag = "unit_bytes_option",
                        onClick = { onSetSpeedUnit(SpeedUnit.BYTES_PER_SEC) },
                    )
                    RadioOptionRow(
                        title = stringResource(R.string.unit_bits),
                        selected = preferences.speedUnit == SpeedUnit.BITS_PER_SEC,
                        testTag = "unit_bits_option",
                        onClick = { onSetSpeedUnit(SpeedUnit.BITS_PER_SEC) },
                    )
                }
            }

            // Section 4: Theme Appearance
            item {
                SettingsCard(title = stringResource(R.string.section_appearance)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = preferences.themeMode == AppThemeMode.DARK,
                            onClick = { onSetThemeMode(AppThemeMode.DARK) },
                            label = { Text(stringResource(R.string.theme_dark)) },
                            modifier = Modifier.testTag("theme_dark_chip"),
                        )
                        FilterChip(
                            selected = preferences.themeMode == AppThemeMode.LIGHT,
                            onClick = { onSetThemeMode(AppThemeMode.LIGHT) },
                            label = { Text(stringResource(R.string.theme_light)) },
                            modifier = Modifier.testTag("theme_light_chip"),
                        )
                        FilterChip(
                            selected = preferences.themeMode == AppThemeMode.SYSTEM,
                            onClick = { onSetThemeMode(AppThemeMode.SYSTEM) },
                            label = { Text("تلقائي") },
                            modifier = Modifier.testTag("theme_system_chip"),
                        )
                    }
                }
            }

            // Section 5: Reset Session Peaks
            item {
                OutlinedButton(
                    onClick = {
                        onResetSessionPeaks()
                        scope.launch {
                            snackbarHostState.showSnackbar(peaksResetMsg)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reset_session_peaks_button"),
                ) {
                    Text(stringResource(R.string.reset_session_peaks))
                }
            }
        }
    }

    if (showLimitDialog) {
        DataLimitConfigDialog(
            initialLimitBytes = preferences.dataLimitBytes,
            initialPeriod = preferences.dataLimitPeriod,
            initialScope = preferences.dataLimitScope,
            onDismiss = { showLimitDialog = false },
            onSave = { bytes, period, scopeChoice ->
                onUpdateDataLimitConfig(bytes, period, scopeChoice)
                showLimitDialog = false
            },
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
private fun RadioOptionRow(
    title: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(start = 6.dp),
        )
    }
}
