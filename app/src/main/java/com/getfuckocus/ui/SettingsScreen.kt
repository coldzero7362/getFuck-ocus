package com.getfuckocus.ui

import com.getfuckocus.ui.components.CassetteNameplate
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.getfuckocus.ui.theme.DigitStyle
import com.getfuckocus.ui.theme.Skin
import com.getfuckocus.ui.theme.SkinState
import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.compose.material.icons.filled.LocationOn
import androidx.core.app.ActivityCompat
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import com.getfuckocus.ui.components.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.getfuckocus.container
import com.getfuckocus.hasPermission
import com.getfuckocus.lock.BlockerServiceStatus
import com.getfuckocus.lock.NotificationHelper
import com.getfuckocus.ui.components.FocusCard
import com.getfuckocus.ui.components.FocusNotice
import com.getfuckocus.ui.components.FocusSectionLabel
import com.getfuckocus.ui.components.FocusStatusBadge
import com.getfuckocus.ui.components.FocusSwitch
import com.getfuckocus.ui.components.FocusTopBar
import com.getfuckocus.ui.components.Tone
import com.getfuckocus.ui.theme.Chrome
import com.getfuckocus.ui.theme.ChromeShapes
import com.getfuckocus.ui.theme.Dimens
import com.getfuckocus.ui.theme.PixelIcons
import com.getfuckocus.ui.theme.bevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import com.getfuckocus.ui.components.FocusButton
import com.getfuckocus.ui.components.FocusButtonStyle
import com.getfuckocus.ui.components.FocusChip
import com.getfuckocus.ui.components.FocusDialog
import java.time.LocalDate
import com.getfuckocus.task.TaskSchedule

/**
 * 설정. 잠금 관리 · 앱 관리 · 권한 · 기타 네 묶음으로 나누고,
 * 항목마다 지금 상태(켜짐/꺼짐, 개수)를 배지로 바로 보여 준다.
 */
@Composable
fun SettingsScreen(onBack: () -> Unit, onOpenAllowedApps: () -> Unit) {
    val context = LocalContext.current
    val container = context.container
    val serviceEnabled = rememberBlockerServiceEnabled()
    // 잠금 예외 앱 화면과 같은 기준: 설치된 앱 중 허용한 것만 센다 (기본 목록에는 없는 앱도 있다)
    var allowedCount by remember { mutableStateOf<Int?>(null) }
    var resumes by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        resumes++
        onPauseOrDispose { }
    }
    LaunchedEffect(resumes) {
        val allowed = container.whitelist.userPackages()
        allowedCount = withContext(Dispatchers.Default) {
            container.whitelist.launchableApps().count { it.packageName in allowed }
        }
    }

    fun notificationsAllowed() = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        context.hasPermission(Manifest.permission.POST_NOTIFICATIONS)
    var notificationsGranted by remember { mutableStateOf(notificationsAllowed()) }
    var cameraGranted by remember { mutableStateOf(context.hasPermission(Manifest.permission.CAMERA)) }
    var locationGranted by remember { mutableStateOf(context.hasPermission(Manifest.permission.ACCESS_FINE_LOCATION)) }
    // 시스템 설정에서 권한을 바꾸고 돌아오면 다시 확인한다
    LifecycleResumeEffect(Unit) {
        notificationsGranted = notificationsAllowed()
        cameraGranted = context.hasPermission(Manifest.permission.CAMERA)
        locationGranted = context.hasPermission(Manifest.permission.ACCESS_FINE_LOCATION)
        onPauseOrDispose { }
    }
    val notificationPermission = rememberPermissionRequest { granted ->
        notificationsGranted = granted
        if (granted && serviceEnabled) NotificationHelper.showServiceActive(context)
    }
    val cameraPermission = rememberPermissionRequest { cameraGranted = it }
    val locationPermission = rememberPermissionRequest { locationGranted = it }

    Scaffold(topBar = { FocusTopBar(title = "설정", onBack = onBack) }) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(Dimens.screenPadding),
            verticalArrangement = Arrangement.spacedBy(Dimens.cardGap),
        ) {
            item { FocusSectionLabel("잠금 관리") }
            item {
                FocusCard(Modifier.fillMaxWidth()) {
                    SettingHeader(
                        icon = PixelIcons.Shield,
                        title = "잠금 서비스",
                        description = "마감을 놓쳤을 때 앱을 잠그거나 억제 화면을 띄워요",
                        badge = { OnOffBadge(serviceEnabled) },
                    ) {
                        // 접근성 설정은 시스템 화면에서만 바꿀 수 있어서 스위치는 그 화면으로 보내는 역할만 한다
                        FocusSwitch(checked = serviceEnabled, onCheckedChange = { BlockerServiceStatus.openSettings(context) })
                    }
                    if (!serviceEnabled) {
                        // 바로 위 스위치가 켜는 역할을 하므로 안내에는 버튼을 따로 달지 않는다
                        FocusNotice(
                            "꺼져 있으면 마감을 놓쳐도 잠금이나 억제 화면 없이 알림만 와요",
                            tone = Tone.Warning,
                        )
                    }
                    Text(
                        "TIP. 지금 열린 앱 이름만 확인해요. 화면 내용과 입력한 글자는 읽지 않고 기기 밖으로도 보내지 않아요",
                        style = MaterialTheme.typography.bodySmall,
                        color = Chrome.chromeIndigo,
                    )
                }
            }

            item { VacationCard() }

            item { FocusSectionLabel("앱 관리") }
            item {
                NavigationCard(
                    icon = PixelIcons.Apps,
                    title = "잠금 예외 앱",
                    description = "잠금 중에도 열 수 있는 앱을 골라요",
                    badge = { allowedCount?.let { FocusStatusBadge("${it}개 허용", Tone.Info, icon = PixelIcons.Apps) } },
                    onClick = onOpenAllowedApps,
                )
            }

            // 권한은 앱이 직접 끌 수 없어서, 허용 전에는 요청하고 허용 뒤에는 시스템 설정 화면으로 보낸다
            item { FocusSectionLabel("권한") }
            item {
                Text(
                    "TIP. 허용한 권한은 누르면 시스템 설정에서 끌 수 있어요",
                    style = MaterialTheme.typography.bodySmall,
                    color = Chrome.carbon,
                )
            }
            item {
                PermissionCard(
                    icon = PixelIcons.Bell,
                    title = "알림",
                    description = "시작·마감 알림과 잠금 상태를 알려 줘요",
                    granted = notificationsGranted,
                    deniedWarning = "알림이 꺼져 있으면 마감이 다가와도 알 수 없어요",
                    onClick = {
                        if (notificationsGranted) openNotificationSettings(context)
                        else notificationPermission(Manifest.permission.POST_NOTIFICATIONS)
                    },
                )
            }
            item {
                PermissionCard(
                    icon = PixelIcons.Camera,
                    title = "카메라",
                    description = "사진 인증 과제를 찍을 때만 써요",
                    granted = cameraGranted,
                    deniedWarning = "카메라가 없으면 사진 인증을 할 수 없어요",
                    onClick = {
                        if (cameraGranted) openAppDetails(context)
                        else cameraPermission(Manifest.permission.CAMERA)
                    },
                )
            }
            item {
                PermissionCard(
                    icon = Icons.Default.LocationOn,
                    title = "위치",
                    description = "장소를 확인하는 인증 때만 한 번 재요. 백그라운드 위치는 쓰지 않아요",
                    granted = locationGranted,
                    deniedWarning = "위치가 없으면 장소를 확인하는 인증을 할 수 없어요",
                    onClick = {
                        if (locationGranted) openAppDetails(context)
                        else locationPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                    },
                )
            }

            item { FocusSectionLabel("화면 스킨") }
            item { SkinPicker() }

            item { FocusSectionLabel("기타") }
            item {
                NavigationCard(
                    icon = PixelIcons.Info,
                    title = "앱 정보 · 삭제",
                    description = "시스템 앱 정보 화면을 열어요. 언제든 지울 수 있어요",
                    onClick = { openAppDetails(context) },
                )
            }
            item { CassetteNameplate() }
        }
    }
}

/**
 * 권한 하나. 허용 전에는 누르면 권한을 요청하고, 허용 뒤에는 시스템 설정 화면을 연다
 * (권한을 거두는 것은 시스템 화면에서만 할 수 있다).
 */
@Composable
private fun PermissionCard(
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    deniedWarning: String,
    onClick: () -> Unit,
) {
    FocusCard(Modifier.fillMaxWidth(), onClick = onClick) {
        SettingHeader(
            icon = icon,
            title = title,
            description = description,
            badge = { OnOffBadge(granted, onText = "허용됨", offText = "허용 안 함") },
        ) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = Chrome.chromeIndigo,
                modifier = Modifier.size(28.dp),
            )
        }
        if (!granted) {
            FocusNotice(deniedWarning, tone = Tone.Warning, icon = icon, actionLabel = "허용", onAction = onClick)
        }
    }
}

private fun openAppDetails(context: Context) {
    context.startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
}

private fun openNotificationSettings(context: Context) {
    context.startActivity(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
}

/**
 * 권한 요청 결과를 받는다. 두 번 거절해서 시스템이 더 묻지 않으면(다시 묻기 안내도 없으면)
 * 요청 창이 뜨지 않으므로, 앱 정보 화면을 열어 직접 켤 수 있게 한다.
 */
@Composable
private fun rememberPermissionRequest(onResult: (Boolean) -> Unit): (permission: String) -> Unit {
    val context = LocalContext.current
    var requested by remember { mutableStateOf<String?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        onResult(granted)
        val permission = requested
        val activity = context.findActivity()
        if (!granted && permission != null && activity != null &&
            !ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
        ) {
            openAppDetails(context)
        }
    }
    return { permission ->
        requested = permission
        launcher.launch(permission)
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** 아이콘 칸 + 제목·설명 + 상태 배지 + 오른쪽 조작부 */
@Composable
private fun SettingHeader(
    icon: ImageVector,
    title: String,
    description: String,
    badge: (@Composable () -> Unit)? = null,
    trailing: @Composable () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        SettingIcon(icon)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(description, style = MaterialTheme.typography.bodySmall, color = Chrome.chromeIndigo)
            badge?.let {
                Spacer(Modifier.height(2.dp))
                it()
            }
        }
        Spacer(Modifier.width(8.dp))
        trailing()
    }
}

@Composable
private fun NavigationCard(
    icon: ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit,
    badge: (@Composable () -> Unit)? = null,
) {
    FocusCard(Modifier.fillMaxWidth(), onClick = onClick) {
        SettingHeader(icon = icon, title = title, description = description, badge = badge) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = Chrome.chromeIndigo,
                modifier = Modifier.size(28.dp),
            )
        }
    }
}

/** 게임 메뉴 아이콘 칸: 라이트 블루 판에 점 아이콘 */
@Composable
private fun SettingIcon(icon: ImageVector) {
    Box(
        Modifier
            .size(44.dp)
            .clip(ChromeShapes.small)
            .background(Chrome.sky)
            .bevel(shadowWidth = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = Chrome.carbon, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun OnOffBadge(on: Boolean, onText: String = "켜짐", offText: String = "꺼짐") {
    if (on) FocusStatusBadge(onText, Tone.Success, icon = Icons.Default.CheckCircle)
    else FocusStatusBadge(offText, Tone.Danger, icon = Icons.Default.Close)
}

/**
 * 휴가 모드. 끝나는 날을 고르면 15분 뒤부터 그날 끝까지 모든 과제가 쉰다.
 * 휴가 중에는 끝나는 날을 바꾸거나 바로 끝낼 수 있다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VacationCard() {
    val container = LocalContext.current.container
    val periods by container.vacation.periods.collectAsState()
    val today = LocalDate.now()
    // periods가 바뀌면 다시 그린다
    val status = remember(periods, today) { container.vacation.status(today) }
    var asking by remember { mutableStateOf<LocalDate?>(null) }
    var picking by remember { mutableStateOf(false) }
    val presets = listOf("오늘만" to today, "3일" to today.plusDays(2), "1주일" to today.plusDays(6))

    FocusCard(Modifier.fillMaxWidth()) {
        SettingHeader(
            icon = Icons.Default.Home,
            title = "휴가 모드",
            description = "정한 날까지 모든 과제를 쉬어요. 알림·잠금이 멈추고 연속 기록은 끊기지 않아요",
            badge = {
                when {
                    status == null -> OnOffBadge(false)
                    status.active -> FocusStatusBadge("${vacationDateLabel(status.period.untilDay, today)}까지", Tone.Success, icon = Icons.Default.Home)
                    else -> {
                        val at = java.time.Instant.ofEpochMilli(status.period.startsAtMillis).atZone(java.time.ZoneId.systemDefault())
                        FocusStatusBadge("${TaskSchedule.formatMinute(at.hour * 60 + at.minute)}부터", Tone.Info, icon = PixelIcons.Hourglass)
                    }
                }
            },
        ) {}
        Text(
            if (status == null) "언제까지 쉴까요?" else "끝나는 날 바꾸기",
            style = MaterialTheme.typography.labelLarge,
            color = Chrome.chromeIndigo,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            presets.forEach { (label, day) ->
                FocusChip(
                    label,
                    selected = status?.period?.untilDay == day,
                    onClick = { if (status == null) asking = day else container.vacation.start(day) },
                    modifier = Modifier.weight(1f),
                )
            }
            FocusChip(
                "날짜",
                selected = status != null && presets.none { it.second == status.period.untilDay },
                onClick = { picking = true },
                leadingIcon = Icons.Default.DateRange,
                modifier = Modifier.weight(1f),
            )
        }
        if (status != null) {
            FocusButton(
                if (status.active) "휴가 끝내기" else "휴가 취소",
                onClick = { container.vacation.end() },
                modifier = Modifier.fillMaxWidth(),
                style = FocusButtonStyle.Outline,
                height = 48.dp,
            )
        }
        Text(
            "TIP. 켜고 15분 뒤부터 쉬어요. 그때 걸려 있던 잠금도 풀려요. 이미 놓친 회차는 기록에 그대로 남아요",
            style = MaterialTheme.typography.bodySmall,
            color = Chrome.chromeIndigo,
        )
    }

    asking?.let { day ->
        FocusDialog(
            title = "${vacationDateLabel(day, today)}까지 쉴까요?",
            onDismiss = { asking = null },
            confirmText = "휴가 시작",
            onConfirm = {
                container.vacation.start(day)
                asking = null
            },
        ) {
            Text(
                "15분 뒤부터 ${vacationDateLabel(day, today)} 끝까지 모든 과제의 알림·잠금·억제 화면이 멈춰요. " +
                    "연속 기록은 끊기지 않고, 언제든 일찍 끝낼 수 있어요.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }

    if (picking) {
        val zone = java.time.ZoneOffset.UTC
        val state = rememberDatePickerState(
            initialSelectedDateMillis = (status?.period?.untilDay ?: today.plusDays(2)).atStartOfDay(zone).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    val d = java.time.Instant.ofEpochMilli(utcTimeMillis).atZone(zone).toLocalDate()
                    return !d.isBefore(today) && !d.isAfter(today.plusDays(MAX_VACATION_DAYS))
                }
            },
        )
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    picking = false
                    state.selectedDateMillis?.let {
                        val day = java.time.Instant.ofEpochMilli(it).atZone(zone).toLocalDate()
                        if (status == null) asking = day else container.vacation.start(day)
                    }
                }) { Text("고르기") }
            },
            dismissButton = { TextButton(onClick = { picking = false }) { Text("취소") } },
        ) {
            DatePicker(state = state, title = null, headline = null, showModeToggle = false)
        }
    }
}

/** 휴가는 길어야 두 달. 그보다 오래 쉴 거면 과제를 끄는 편이 맞다 */
private const val MAX_VACATION_DAYS = 60L

/** 화면 스킨 고르기. 고르는 즉시 앱 전체(잠금 화면 포함) 색과 부품 모양이 바뀐다 */
@Composable
private fun SkinPicker() {
    val context = LocalContext.current
    val current = SkinState.skin
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        Skin.entries.forEach { skin ->
            SkinTile(
                skin = skin,
                selected = skin == current,
                onClick = { SkinState.set(context, skin) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** 스킨 한 장: 그 스킨의 바탕·패널·화면·강조 색을 작은 견본으로 보여 준다 */
@Composable
private fun SkinTile(skin: Skin, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val p = when (skin) {
        Skin.NEWTRO -> NewtroSwatch
        Skin.CASSETTE -> CassetteSwatch
    }
    Column(
        modifier = modifier
            .clip(ChromeShapes.small)
            .background(p[0])
            .border(if (selected) 3.dp else 1.dp, if (selected) Chrome.signal else Chrome.hairline, ChromeShapes.small)
            .clickable(role = Role.RadioButton, onClickLabel = "${skin.label} 스킨 쓰기", onClick = onClick)
            .semantics {
                this.selected = selected
                contentDescription = "${skin.label} 스킨"
            }
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // 견본: 패널 띠 + 화면 칸 + 강조 키
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth().height(36.dp)) {
            Box(Modifier.weight(1f).fillMaxHeight().clip(ChromeShapes.control).background(p[1]))
            Box(
                Modifier.weight(1.4f).fillMaxHeight().clip(ChromeShapes.control).background(p[2]),
                contentAlignment = Alignment.Center,
            ) {
                Text("12:00", style = DigitStyle, color = p[3])
            }
            Box(Modifier.weight(0.8f).fillMaxHeight().clip(ChromeShapes.control).background(p[4]))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                skin.label,
                style = MaterialTheme.typography.titleSmall,
                color = p[5],
                modifier = Modifier.weight(1f),
            )
            if (selected) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = p[5], modifier = Modifier.size(18.dp))
            }
        }
        Text(skin.caption, style = MaterialTheme.typography.bodySmall, color = p[5].copy(alpha = 0.8f))
    }
}

// 견본 색: 바탕, 패널, 화면, 화면 글자, 강조, 글자 (스킨과 상관없이 그 스킨의 실제 색으로 보여 준다)
private val NewtroSwatch = listOf(
    Color(0xFF8094C5), Color(0xFFA5BCE5), Color(0xFF171E35), Color(0xFFF49A24), Color(0xFFF49A24), Color(0xFF171E35),
)
private val CassetteSwatch = listOf(
    Color(0xFFD6CDB8), Color(0xFF2B2620), Color(0xFF0E120F), Color(0xFF7DFF9E), Color(0xFFE0662A), Color(0xFF2B2620),
)

