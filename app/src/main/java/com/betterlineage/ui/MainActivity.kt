package com.betterlineage.ui

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.betterlineage.core.Prefs
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val colorScheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                dynamicDarkColorScheme(context)
            } else {
                darkColorScheme()
            }

            MaterialTheme(colorScheme = colorScheme) {
                BetterLineageApp()
            }
        }
    }
}

@Composable
fun BetterLineageApp() {
    val context = LocalContext.current
    val prefs = remember { Prefs.getAppPrefs(context) }

    var appLang by remember {
        mutableStateOf(prefs.getString(Prefs.KEY_APP_LANG, "system") ?: "system")
    }
    var langMenuExpanded by remember { mutableStateOf(false) }

    val isRu = when (appLang) {
        "ru" -> true
        "en" -> false
        else -> Locale.getDefault().language == "ru"
    }

    var selectedTab by remember { mutableIntStateOf(0) }

    var statusBarStyle by remember {
        mutableStateOf(prefs.getString(Prefs.KEY_STATUSBAR_STYLE, Prefs.STYLE_LEGACY) ?: Prefs.STYLE_LEGACY)
    }
    var shadeHeaderLegacy by remember {
        mutableStateOf(prefs.getBoolean(Prefs.KEY_SHADE_HEADER_LEGACY, true))
    }
    var controlCenterEnabled by remember {
        mutableStateOf(prefs.getBoolean(Prefs.KEY_CONTROL_CENTER, true))
    }
    var hideBottomLock by remember {
        mutableStateOf(prefs.getBoolean(Prefs.KEY_HIDE_BOTTOM_LOCK, true))
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "BetterLineage",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "by SIXSTICCCC",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box {
                        FilledTonalIconButton(
                            onClick = { langMenuExpanded = true },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Language,
                                contentDescription = "Language"
                            )
                        }

                        DropdownMenu(
                            expanded = langMenuExpanded,
                            onDismissRequest = { langMenuExpanded = false },
                            shape = RoundedCornerShape(18.dp),
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                        ) {
                            LangMenuItem("System Default", appLang == "system") {
                                appLang = "system"
                                prefs.edit().putString(Prefs.KEY_APP_LANG, "system").apply()
                                langMenuExpanded = false
                            }
                            LangMenuItem("Р СѓСЃСЃРєРёР№", appLang == "ru") {
                                appLang = "ru"
                                prefs.edit().putString(Prefs.KEY_APP_LANG, "ru").apply()
                                langMenuExpanded = false
                            }
                            LangMenuItem("English", appLang == "en") {
                                appLang = "en"
                                prefs.edit().putString(Prefs.KEY_APP_LANG, "en").apply()
                                langMenuExpanded = false
                            }
                        }
                    }

                    FilledTonalIconButton(
                        onClick = {
                            try {
                                Runtime.getRuntime().exec(arrayOf("su", "-c", "killall com.android.systemui"))
                            } catch (_: Exception) {
                            }
                        },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Restart SystemUI"
                        )
                    }
                }
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 0.dp
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = {
                        Icon(
                            if (selectedTab == 0) Icons.Rounded.ViewAgenda else Icons.Outlined.ViewAgenda,
                            contentDescription = null
                        )
                    },
                    label = { Text(if (isRu) "РЎС‚Р°С‚СѓСЃ-Р±Р°СЂ" else "Status Bar") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = {
                        Icon(
                            if (selectedTab == 1) Icons.Rounded.Tune else Icons.Outlined.Tune,
                            contentDescription = null
                        )
                    },
                    label = { Text(if (isRu) "РЁС‚РѕСЂРєР°" else "Control") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = {
                        Icon(
                            if (selectedTab == 2) Icons.Rounded.Lock else Icons.Outlined.Lock,
                            contentDescription = null
                        )
                    },
                    label = { Text(if (isRu) "Р­РєСЂР°РЅ Р±Р»РѕРє." else "Lock Screen") }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when (selectedTab) {
                0 -> StatusBarSection(
                    isRu = isRu,
                    selectedStyle = statusBarStyle,
                    onSelectStyle = {
                        statusBarStyle = it
                        prefs.edit().putString(Prefs.KEY_STATUSBAR_STYLE, it).apply()
                    },
                    shadeHeaderLegacy = shadeHeaderLegacy,
                    onToggleShadeHeader = {
                        shadeHeaderLegacy = it
                        prefs.edit().putBoolean(Prefs.KEY_SHADE_HEADER_LEGACY, it).apply()
                    }
                )

                1 -> ControlCenterSection(
                    isRu = isRu,
                    enabled = controlCenterEnabled,
                    onToggle = {
                        controlCenterEnabled = it
                        prefs.edit().putBoolean(Prefs.KEY_CONTROL_CENTER, it).apply()
                    }
                )

                2 -> LockScreenSection(
                    isRu = isRu,
                    hideBottomLock = hideBottomLock,
                    onToggleHideLock = {
                        hideBottomLock = it
                        prefs.edit().putBoolean(Prefs.KEY_HIDE_BOTTOM_LOCK, it).apply()
                    }
                )
            }
        }
    }
}

@Composable
private fun LangMenuItem(title: String, selected: Boolean, onClick: () -> Unit) {
    DropdownMenuItem(
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title)
                if (selected) {
                    Spacer(Modifier.width(16.dp))
                    Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
        },
        onClick = onClick
    )
}

@Composable
private fun StatusBarSection(
    isRu: Boolean,
    selectedStyle: String,
    onSelectStyle: (String) -> Unit,
    shadeHeaderLegacy: Boolean,
    onToggleShadeHeader: (Boolean) -> Unit
) {
    SectionCard(
        title = if (isRu) "РљРѕРјРїРѕРЅРѕРІРєР° СЃС‚Р°С‚СѓСЃ-Р±Р°СЂР°" else "Status Bar Layout",
        subtitle = if (isRu) "Р’С‹Р±РµСЂРёС‚Рµ СЂР°СЃРїРѕР»РѕР¶РµРЅРёРµ С‡Р°СЃРѕРІ Рё РёРЅРґРёРєР°С‚РѕСЂРѕРІ" else "Choose clock and signal alignment"
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PreviewOptionCard(
                label = "Legacy",
                selected = selectedStyle == Prefs.STYLE_LEGACY,
                modifier = Modifier.weight(1f),
                onClick = { onSelectStyle(Prefs.STYLE_LEGACY) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.SignalCellularAlt, null, Modifier.size(12.dp))
                        Spacer(Modifier.width(2.dp))
                        Icon(Icons.Rounded.Wifi, null, Modifier.size(12.dp))
                    }
                    Text("09:41", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Icon(Icons.Rounded.BatteryChargingFull, null, Modifier.size(13.dp))
                }
            }

            PreviewOptionCard(
                label = "Stock",
                selected = selectedStyle == Prefs.STYLE_STOCK,
                modifier = Modifier.weight(1f),
                onClick = { onSelectStyle(Prefs.STYLE_STOCK) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("09:41", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Wifi, null, Modifier.size(12.dp))
                        Icon(Icons.Rounded.SignalCellularAlt, null, Modifier.size(12.dp))
                        Icon(Icons.Rounded.BatteryChargingFull, null, Modifier.size(13.dp))
                    }
                }
            }
        }
    }

    SwitchCard(
        title = if (isRu) "Р§Р°СЃС‹ РїРѕ С†РµРЅС‚СЂСѓ РІ С€Р°РїРєРµ С€С‚РѕСЂРєРё" else "Centered Clock in Shade Header",
        subtitle = if (isRu) "Р’С‹СЂР°РІРЅРёРІР°РµС‚ С‡Р°СЃС‹ РІ РѕРґРёРЅ СЂСЏРґ СЃ РґР°С‚РѕР№ Рё Р±Р»РѕРєРёСЂСѓРµС‚ РёС… СЂР°СЃС‚СЏР¶РµРЅРёРµ" else "Aligns shade clock with date and locks font scaling",
        checked = shadeHeaderLegacy,
        onCheckedChange = onToggleShadeHeader
    )
}

@Composable
private fun ControlCenterSection(
    isRu: Boolean,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit
) {
    SwitchCard(
        title = if (isRu) "РџСѓРЅРєС‚ СѓРїСЂР°РІР»РµРЅРёСЏ (Material You)" else "Control Center (Material You)",
        subtitle = if (isRu) "РЎРІР°Р№Рї СЃРІРµСЂС…Сѓ СЃРїСЂР°РІР° РѕС‚РєСЂС‹РІР°РµС‚ РјРѕРґСѓР»СЊРЅСѓСЋ РїР°РЅРµР»СЊ РІ СЃС‚РёР»Рµ Android 17" else "Swipe top-right for modular Android 17 quick panel",
        checked = enabled,
        onCheckedChange = onToggle
    )

    SectionCard(
        title = if (isRu) "РџСЂРµРІСЊСЋ СЃРµС‚РєРё" else "Grid Preview",
        subtitle = if (isRu) "РЎРІСЏР·РЅРѕСЃС‚СЊ 2Г—2, РјРµРґРёР°РїР»РµРµСЂ Рё РІРµСЂС‚РёРєР°Р»СЊРЅС‹Рµ СЃР»Р°Р№РґРµСЂС‹" else "2Г—2 connectivity, media widget & vertical sliders"
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().height(74.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.size(22.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
                        Box(Modifier.size(22.dp).background(MaterialTheme.colorScheme.secondaryContainer, CircleShape))
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (isRu) "РњРµРґРёР°РїР»РµРµСЂ" else "Media", style = MaterialTheme.typography.labelMedium)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().height(42.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                repeat(4) { idx ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(
                                if (idx == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                                RoundedCornerShape(12.dp)
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun LockScreenSection(
    isRu: Boolean,
    hideBottomLock: Boolean,
    onToggleHideLock: (Boolean) -> Unit
) {
    SwitchCard(
        title = if (isRu) "РЎРєСЂС‹С‚СЊ РЅРёР¶РЅРёР№ Р·Р°РјРѕРє" else "Hide Bottom Lock Icon",
        subtitle = if (isRu) "РЈР±РёСЂР°РµС‚ РёРєРѕРЅРєСѓ Р·Р°РјРєР° СЃРЅРёР·Сѓ Рё РїРµСЂРµРЅРѕСЃРёС‚ РµС‘ РІ С†РµРЅС‚СЂ СЃС‚Р°С‚СѓСЃ-Р±Р°СЂР°" else "Hides bottom lock icon and shows compact lock in status bar",
        checked = hideBottomLock,
        onCheckedChange = onToggleHideLock
    )
}

@Composable
private fun SectionCard(
    title: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            content()
        }
    }
}

@Composable
private fun PreviewOptionCard(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    previewContent: @Composable () -> Unit
) {
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    val bgColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(bgColor)
            .border(if (selected) 2.dp else 1.dp, borderColor, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        previewContent()
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            RadioButton(selected = selected, onClick = null, modifier = Modifier.size(18.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            )
        }
    }
}

@Composable
private fun SwitchCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        onClick = { onCheckedChange(!checked) },
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 16.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = checked, onCheckedChange = null)
        }
    }
}
