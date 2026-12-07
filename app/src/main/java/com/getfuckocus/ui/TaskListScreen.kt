package com.getfuckocus.ui

import com.getfuckocus.ui.components.CassetteNameplate
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.Paint
import android.graphics.BlurMaskFilter
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.foundation.Canvas
import com.getfuckocus.ui.components.CrtAlert
import com.getfuckocus.ui.components.PlateKey
import com.getfuckocus.ui.theme.SkinState
import com.getfuckocus.ui.theme.phosphorGlow
import com.getfuckocus.ui.theme.scanlines
import androidx.compose.foundation.shape.RoundedCornerShape
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import com.getfuckocus.ui.components.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.getfuckocus.container
import com.getfuckocus.data.TaskEntity
import com.getfuckocus.data.VerifyMethod
import com.getfuckocus.data.fenceRadiusMeters
import com.getfuckocus.data.MissAction
import com.getfuckocus.data.requiredLabels
import com.getfuckocus.hasPermission
import com.getfuckocus.lock.BlockerServiceStatus
import com.getfuckocus.lock.LockActivity
import com.getfuckocus.lock.LockState
import com.getfuckocus.task.History
import com.getfuckocus.task.PassIndex
import com.getfuckocus.task.TaskSchedule
import com.getfuckocus.ui.components.FocusButton
import com.getfuckocus.ui.components.FocusButtonStyle
import com.getfuckocus.ui.components.FocusCard
import com.getfuckocus.ui.components.FocusDialog
import com.getfuckocus.ui.components.FocusEmptyState
import com.getfuckocus.ui.components.FocusFab
import com.getfuckocus.ui.components.FocusIconButton
import com.getfuckocus.ui.components.FocusNotice
import com.getfuckocus.ui.components.FocusPlayButton
import com.getfuckocus.ui.components.FocusProgressBar
import com.getfuckocus.ui.components.FocusSectionLabel
import com.getfuckocus.ui.components.FocusStatBox
import com.getfuckocus.ui.components.FocusTab
import com.getfuckocus.ui.components.FocusTopBar
import com.getfuckocus.ui.components.Tone
import com.getfuckocus.ui.theme.Chrome
import com.getfuckocus.ui.theme.DigitStyle
import com.getfuckocus.ui.theme.Dimens
import com.getfuckocus.ui.theme.PixelIcons
import com.getfuckocus.ui.theme.TaskIcon
import com.getfuckocus.ui.components.TaskIconMark
import com.getfuckocus.ui.components.TaskAchievementStrip
import com.getfuckocus.ui.theme.bevel
import com.getfuckocus.task.VacationPeriod
import java.time.LocalDate
import com.getfuckocus.ui.theme.ChromeShapes
import com.getfuckocus.ui.theme.plate
import com.getfuckocus.ui.theme.recessed
import androidx.compose.ui.unit.sp
import com.getfuckocus.ui.theme.circleBevel
import com.getfuckocus.verify.CheckInResult
import com.getfuckocus.verify.Verdict
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.LaunchedEffect
import java.time.Duration
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DATE_FORMAT = DateTimeFormatter.ofPattern("M월 d일 EEEE", Locale.KOREAN)

@Composable
fun TaskListScreen(
    onAdd: () -> Unit,
    onEdit: (Long) -> Unit,
    onCapture: (Long) -> Unit,
    onCheckScreen: (Long) -> Unit,
    onSettings: () -> Unit,
    onHistory: () -> Unit,
) {
    val context = LocalContext.current
    val container = context.container
    val dao = container.taskDao
    val now = rememberNow()

    // 아직 못 읽은 것(null)과 정말 비어 있는 것을 구분해, 첫 프레임에 "아직 과제가 없어요"가 번쩍이지 않게 한다
    val loadedTasks by remember { dao.observeAll() }.collectAsState(initial = null)
    val tasks = loadedTasks.orEmpty()
    val today = now.toLocalDate()
    val recentKeys = remember(today) { TaskSchedule.candidateDates(now).map(TaskSchedule::dayKey) }
    val passed by remember(recentKeys) { dao.observePassed(recentKeys) }.collectAsState(initial = emptyList())
    val lock by container.lockController.state.collectAsState()
    val serviceEnabled = rememberBlockerServiceEnabled()

    val passedSet = remember(passed) { passed.toSet() }
    // 휴가는 켜고 15분 뒤부터 효과가 나므로 매번 다시 묻는다 (now가 1초마다 바뀐다)
    val vacationPeriods by container.vacation.periods.collectAsState()
    val vacationStatus = container.vacation.status(today)
    val vacationPlan = container.vacation.enforcedPlan()
    val vacationActive = vacationStatus?.active == true
    LaunchedEffect(vacationActive) {
        if (vacationActive) withContext(Dispatchers.Default) { container.deadlineEvaluator.releaseForVacation() }
    }
    val entries = tasks.map { it to taskStatus(it, now, passedSet, vacationPlan) }
    // 연속 달성은 기록이 바뀌거나 날짜·휴가가 바뀔 때만 다시 센다 (매초 다시 셀 필요가 없다)
    val records by remember { dao.observePassRecords() }.collectAsState(initial = emptyList())
    val streaks = remember(records, tasks, today, vacationPeriods) {
        val passes = PassIndex(records, container.vacation.plan())
        tasks.associate { it.id to History.streak(it, now, passes) }
    }
    val achievementRows by remember { container.achievementDao.observeAll() }.collectAsState(initial = emptyList())
    val achievements = remember(achievementRows) {
        achievementRows.groupBy({ it.taskId }, { it.milestone }).mapValues { it.value.toSet() }
    }
    val scope = rememberCoroutineScope()
    var confirmStart by remember { mutableStateOf<TaskEntity?>(null) }

    // 탭·위치 체크는 홈에서 바로 한다. 통과하면 카드가 곧바로 "완료"로 바뀌므로 따로 알리지 않고, 실패할 때만 이유를 보여 준다
    var checkFailure by remember { mutableStateOf<Pair<String, List<String>>?>(null) }
    // 장소 밖이라 실패하면 대화상자 대신 지도로 거리를 보여 주는 화면을 띄운다
    var placeMiss by remember { mutableStateOf<Pair<TaskEntity, CheckInResult>?>(null) }
    var rechecking by remember { mutableStateOf(false) }
    var waitingForLocation by remember { mutableStateOf<TaskEntity?>(null) }
    fun runCheckIn(task: TaskEntity) = scope.launch {
        val result = container.verificationFlow.checkIn(task)
        val fail = result.verdict as? Verdict.Fail
        when {
            fail == null -> placeMiss = null
            result.placeMiss != null -> placeMiss = task to result
            else -> {
                placeMiss = null
                checkFailure = task.title to fail.reasons
            }
        }
    }
    val locationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        waitingForLocation?.let { task ->
            if (granted) runCheckIn(task) else checkFailure = task.title to listOf("위치 권한이 없어 장소를 확인할 수 없어요")
        }
        waitingForLocation = null
    }
    /** 인증 방식에 맞게: 사진은 촬영 화면, NFC·스크린샷은 체크 화면, 탭·위치는 그 자리에서 체크 */
    fun verify(task: TaskEntity) {
        when (task.verifyMethod) {
            VerifyMethod.PHOTO -> onCapture(task.id)
            VerifyMethod.NFC, VerifyMethod.SCREENSHOT -> onCheckScreen(task.id)
            VerifyMethod.LOCATION ->
                if (!context.hasPermission(Manifest.permission.ACCESS_FINE_LOCATION)) {
                    waitingForLocation = task
                    locationPermission.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                } else {
                    runCheckIn(task)
                }
            VerifyMethod.TAP -> runCheckIn(task)
        }
    }

    // 맨 위 큰 카드에 올릴 과제: 잠금 > 진행 중(마감 빠른 순) > 다음 시작
    val inProgress = entries.filter { it.second is TaskStatus.InProgress }
        .minByOrNull { (it.second as TaskStatus.InProgress).deadline }
    val upcoming = entries.filter { it.second is TaskStatus.Upcoming }
        .minByOrNull { (it.second as TaskStatus.Upcoming).startsAt }
    val currentLock = lock
    val focus = if (currentLock != null) null else inProgress ?: upcoming
    val heroTaskId = currentLock?.taskId ?: focus?.first?.id
    val others = entries.filter { it.first.id != heroTaskId }

    Scaffold(
        topBar = {
            FocusTopBar(
                title = "오늘의 과제",
                subtitle = now.format(DATE_FORMAT),
                subtitleTrailing = TaskSchedule.formatMinute(now.hour * 60 + now.minute),
                actions = {
                    FocusIconButton(Icons.Default.DateRange, contentDescription = "기록", onClick = onHistory)
                    FocusIconButton(Icons.Default.Settings, contentDescription = "설정", onClick = onSettings)
                },
            )
        },
        floatingActionButton = {
            FocusFab(Icons.Default.Add, contentDescription = "과제 추가", onClick = onAdd)
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(
                start = Dimens.screenPadding,
                top = Dimens.screenPadding,
                end = Dimens.screenPadding,
                bottom = Dimens.fabClearance,
            ),
            verticalArrangement = Arrangement.spacedBy(Dimens.cardGap),
        ) {
            // 큰 경고 배너 대신 한 줄 상태 안내
            if (!serviceEnabled) {
                item {
                    FocusNotice(
                        title = "잠금 서비스 꺼짐",
                        text = "마감을 놓쳐도 앱이 잠기지 않아요",
                        tone = Tone.Warning,
                        icon = PixelIcons.Shield,
                        actionLabel = "켜기",
                        onAction = { BlockerServiceStatus.openSettings(context) },
                    )
                }
            }
            vacationStatus?.let { v ->
                item {
                    val until = vacationDateLabel(v.period.untilDay, today)
                    FocusNotice(
                        title = if (v.active) "휴가 중 · ${until}까지" else "${hhmm(v.period.startsAt(now))}부터 휴가",
                        text = if (v.active) "알림도 잠금도 쉬어요. 연속 기록은 그대로예요"
                        else "${until}까지 쉬어요. 15분 뒤부터 알림·잠금이 멈춰요",
                        tone = Tone.Success,
                        icon = Icons.Default.Home,
                        actionLabel = if (v.active) "끝내기" else "취소",
                        onAction = { container.vacation.end() },
                    )
                }
            }
            if (tasks.isNotEmpty()) item { TodayProgressStrip(entries, now) }
            when {
                currentLock != null -> item {
                    val lockTask = tasks.firstOrNull { it.id == currentLock.taskId }
                    LockHeroCard(
                        lock = currentLock,
                        method = lockTask?.verifyMethod ?: VerifyMethod.PHOTO,
                        autoReleaseRemaining = container.lockController.autoReleaseRemaining(currentLock),
                        onVerifyNow = { lockTask?.let(::verify) ?: onCapture(currentLock.taskId) },
                        onOpenLock = { context.startActivity(LockActivity.intent(context)) },
                    )
                }
                focus != null -> item {
                    val (task, status) = focus
                    HeroCard(
                        task = task,
                        status = status,
                        now = now,
                        streak = streaks[task.id] ?: 0,
                        achievements = achievements[task.id].orEmpty(),
                        onEdit = { onEdit(task.id) },
                        onStartNow = { confirmStart = task },
                        onVerify = { verify(task) },
                    )
                }
                tasks.isNotEmpty() -> item { DaySummaryCard(entries, onVacation = vacationActive) }
            }
            if (loadedTasks?.isEmpty() == true) {
                item {
                    FocusEmptyState(
                        title = "아직 과제가 없어요",
                        body = "시작 시각과 인증 방법을 정해 첫 과제를 만들어 보세요",
                        icon = PixelIcons.Flag,
                        actionLabel = "첫 과제 만들기",
                        onAction = onAdd,
                    )
                }
            }
            if (others.isNotEmpty()) {
                item {
                    FocusSectionLabel(
                        if (heroTaskId != null) "다른 과제" else "오늘의 과제",
                        count = others.size,
                    )
                }
            }
            items(others, key = { it.first.id }) { (task, status) ->
                TaskCard(
                    task = task,
                    status = status,
                    now = now,
                    lockedByThis = currentLock?.taskId == task.id,
                    streak = streaks[task.id] ?: 0,
                    achievements = achievements[task.id].orEmpty(),
                    onVerify = { verify(task) },
                    onEdit = { onEdit(task.id) },
                    onStartNow = { confirmStart = task },
                )
            }
            if (loadedTasks?.isNotEmpty() == true) item { CassetteNameplate() }
        }
    }

    confirmStart?.let { task ->
        val deadline = now.plusMinutes(task.durationMinutes.toLong())
        FocusDialog(
            title = "지금 바로 시작할까요?",
            onDismiss = { confirmStart = null },
            confirmText = "시작",
            onConfirm = {
                confirmStart = null
                scope.launch { dao.markStarted(task.id, System.currentTimeMillis()) }
            },
        ) {
            Text(
                "'${task.title}'을(를) 지금 시작하면 ${TaskSchedule.formatMinute(deadline.hour * 60 + deadline.minute)}까지 " +
                    when (task.missAction) {
                        MissAction.LOCK -> "인증해야 해요. 못 하면 잠겨요. "
                        MissAction.NAG -> "인증해야 해요. 못 하면 억제 화면이 떠요. "
                        MissAction.NOTIFY -> "체크하면 돼요. "
                    } +
                    "오늘 정해진 시작 시각은 이번 한 번만 바뀌어요.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }

    placeMiss?.let { (task, result) ->
        val miss = result.placeMiss ?: return@let
        PlaceMissDialog(
            taskTitle = task.title,
            miss = miss,
            otherReasons = placeMissOthers(result),
            checking = rechecking,
            onRetry = {
                if (!rechecking) {
                    rechecking = true
                    scope.launch {
                        runCheckIn(task).join()
                        rechecking = false
                    }
                }
            },
            onDismiss = { placeMiss = null },
        )
    }

    checkFailure?.let { (title, reasons) ->
        FocusDialog(
            title = "'$title' 체크하지 못했어요",
            onDismiss = { checkFailure = null },
            confirmText = "확인",
            onConfirm = { checkFailure = null },
        ) {
            reasons.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
        }
    }
}

/**
 * 맨 위 큰 카드: 지금 가장 먼저 할 과제 하나. 실행 가능한 시간과 남은 시간을 나눠 보여 주고,
 * 주 버튼 하나로 바로 다음 행동(시작, 촬영, 체크)을 하게 한다.
 */
@Composable
private fun HeroCard(
    task: TaskEntity,
    status: TaskStatus,
    now: ZonedDateTime,
    streak: Int,
    achievements: Set<Int>,
    onEdit: () -> Unit,
    onStartNow: () -> Unit,
    onVerify: () -> Unit,
) {
    val method = task.verifyMethod
    val inProgress = status as? TaskStatus.InProgress
    val start = TaskSchedule.formatMinute(task.windowStartMinute)
    val end = TaskSchedule.formatMinute((task.windowStartMinute + task.durationMinutes) % (24 * 60))

    FocusCard(
        modifier = Modifier.fillMaxWidth(),
        color = Chrome.lavender,
        onClick = onEdit,
        contentPadding = PaddingValues(0.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FocusTab(
                if (inProgress != null) "진행 중" else "다음 과제",
                icon = if (inProgress != null) Icons.Default.PlayArrow else PixelIcons.Flag,
            )
            Spacer(Modifier.weight(1f))
        }
        Column(
            Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column {
                Text(
                    task.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    TaskSchedule.describeDays(task.repeatDays) + " · " + TaskSchedule.formatDuration(task.durationMinutes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Chrome.chromeIndigo,
                )
            }
            // 남은 시간·실행 시간대·진행 막대를 한 칸에 묶는다: 큰 숫자 하나 + 양 끝에 시각이 달린 막대
            val duration = task.durationMinutes.toLong()
            when {
                inProgress != null -> HeroTimeBox(
                    label = "마감까지",
                    value = formatMinutesLeft(Duration.between(now, inProgress.deadline).toMillis()),
                    valueColor = Chrome.redInk,
                    from = hhmm(inProgress.deadline.minusMinutes(duration)),
                    to = hhmm(inProgress.deadline),
                    progress = inProgress.progress,
                )
                status is TaskStatus.Upcoming -> HeroTimeBox(
                    label = if (status.startsAt.toLocalDate() == now.toLocalDate()) "시작까지" else "다음 시작",
                    value = if (status.startsAt.toLocalDate() == now.toLocalDate()) {
                        formatMinutesLeft(Duration.between(now, status.startsAt).toMillis())
                    } else {
                        formatStartsIn(now, status.startsAt).removeSuffix(" 시작")
                    },
                    valueColor = Chrome.carbon,
                    from = hhmm(status.startsAt),
                    to = hhmm(status.startsAt.plusMinutes(duration)),
                    progress = null,
                )
                else -> HeroTimeBox("시간", "-", Chrome.carbon, start, end, null)
            }
            ConditionPills(task)
            TaskAchievementStrip(TaskIcon.fromKey(task.iconKey), achievements, streak)
            when {
                inProgress != null -> FocusButton(
                    method.actionLabel, onClick = onVerify,
                    modifier = Modifier.fillMaxWidth(), icon = method.actionIcon, height = 56.dp, plated = true,
                )
                else -> FocusButton(
                    "지금 바로 시작", onClick = onStartNow,
                    modifier = Modifier.fillMaxWidth(), icon = Icons.Default.PlayArrow, height = 56.dp, plated = true,
                )
            }
        }
    }
}

private fun hhmm(time: ZonedDateTime) = TaskSchedule.formatMinute(time.hour * 60 + time.minute)

private fun VacationPeriod.startsAt(now: ZonedDateTime): ZonedDateTime =
    java.time.Instant.ofEpochMilli(startsAtMillis).atZone(now.zone)

/** 휴가 끝나는 날: 오늘·내일은 말로, 그 밖은 "12월 10일" */
internal fun vacationDateLabel(day: LocalDate, today: LocalDate): String = when (day) {
    today -> "오늘"
    today.plusDays(1) -> "내일"
    else -> "${day.monthValue}월 ${day.dayOfMonth}일"
}

/**
 * 맨 위 카드의 시간 칸. 남은 시간을 크게 하나만 보여 주고, 그 아래 막대 양 끝에 시작·마감 시각을 단다.
 * 진행 중이 아니면 막대 없이 시간대만 한 줄로 둔다.
 */
@Composable
private fun HeroTimeBox(
    label: String,
    value: String,
    valueColor: Color,
    from: String,
    to: String,
    progress: Float?,
) {
    if (SkinState.isCassette) {
        CrtHeroTimeBox(label, value, valueColor, from, to, progress)
        return
    }
    Column(
        Modifier
            .fillMaxWidth()
            .recessed(Chrome.lavender)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(PixelIcons.Hourglass, contentDescription = null, tint = Chrome.chromeIndigo, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = Chrome.chromeIndigo)
            Spacer(Modifier.weight(1f))
            Text(value, style = DigitStyle.copy(fontSize = 32.sp), color = valueColor, maxLines = 1)
        }
        if (progress != null) FocusProgressBar(progress)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (progress != null) from else "$from 시작",
                style = MaterialTheme.typography.labelMedium,
                color = Chrome.chromeIndigo,
            )
            Spacer(Modifier.weight(1f))
            Text("$to 마감", style = MaterialTheme.typography.labelMedium, color = Chrome.chromeIndigo)
        }
    }
}

/**
 * 카세트 스킨의 시간 칸: 짙은 갈색 테에 끼운 검은 CRT. 라벨·시각은 흐린 형광 녹, 남은 시간은 번지는 앰버 숫자.
 * 시작 전처럼 급하지 않은 값은 형광 녹으로 둔다.
 */
@Composable
private fun CrtHeroTimeBox(
    label: String,
    value: String,
    valueColor: Color,
    from: String,
    to: String,
    progress: Float?,
) {
    val ink = if (valueColor == Chrome.redInk) Chrome.phosphorAmber else Chrome.phosphor
    val dim = Chrome.phosphorDim
    val small = MaterialTheme.typography.labelMedium.copy(shadow = phosphorGlow(dim))
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Chrome.carbon)
            .padding(3.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Chrome.screen)
            .scanlines()
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(PixelIcons.Hourglass, contentDescription = null, tint = dim, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge.copy(shadow = phosphorGlow(dim)), color = dim)
            Spacer(Modifier.weight(1f))
            Text(value, style = DigitStyle.copy(fontSize = 34.sp, shadow = phosphorGlow(ink)), color = ink, maxLines = 1)
        }
        if (progress != null) FocusProgressBar(progress)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (progress != null) from else "$from 시작", style = small, color = dim)
            Spacer(Modifier.weight(1f))
            Text("$to 마감", style = small, color = dim)
        }
    }
}

/**
 * 홈 맨 위 오늘 진행 줄: 오늘 할 과제마다 칸 하나를 두고 상태 색으로 칠한 뒤, 끝낸 수/전체 수를 붙인다.
 * 쉬는 날·꺼진 과제·내일부터 시작하는 과제는 세지 않는다.
 */
@Composable
private fun TodayProgressStrip(entries: List<Pair<TaskEntity, TaskStatus>>, now: ZonedDateTime) {
    val today = now.toLocalDate()
    val todays = entries.map { it.second }.filter {
        when (it) {
            TaskStatus.Disabled, is TaskStatus.RestDay, TaskStatus.OnVacation -> false
            is TaskStatus.Upcoming -> it.startsAt.toLocalDate() == today
            else -> true
        }
    }
    if (todays.isEmpty()) return
    // 끝난 것 → 놓친 것 → 진행 중 → 시작 전 순으로 왼쪽부터 칠한다
    val ordered = todays.sortedBy {
        when (it) {
            TaskStatus.Done -> 0
            TaskStatus.Missed -> 1
            is TaskStatus.InProgress -> 2
            else -> 3
        }
    }
    val done = todays.count { it == TaskStatus.Done }
    if (SkinState.isCassette) {
        CassetteTodayLeds(ordered, done, todays.size)
        return
    }
    Row(
        Modifier
            .fillMaxWidth()
            .plate(Chrome.periwinkle, ChromeShapes.small)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("오늘", style = MaterialTheme.typography.titleSmall, color = Chrome.carbon)
        Spacer(Modifier.width(12.dp))
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            ordered.forEach { s ->
                val color = when (s) {
                    TaskStatus.Done -> Chrome.success
                    TaskStatus.Missed -> Chrome.red
                    is TaskStatus.InProgress -> Chrome.signal
                    else -> Chrome.sky
                }
                Box(
                    Modifier
                        .weight(1f)
                        .height(12.dp)
                        .clip(ChromeShapes.control)
                        .background(color)
                        .bevel(shadowWidth = 1.5.dp, shadow = Color(0x44000000), highlightWidth = 1.dp),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Text("$done", style = DigitStyle.copy(fontSize = 22.sp), color = Chrome.carbon)
        Text("/${todays.size}", style = DigitStyle.copy(fontSize = 16.sp), color = Chrome.chromeIndigo)
        Spacer(Modifier.width(4.dp))
        Text("완료", style = MaterialTheme.typography.labelMedium, color = Chrome.chromeIndigo)
    }
}

/**
 * 카세트 스킨의 오늘 진행 줄: 검은 패널에 박은 LED 램프 한 줄.
 * 완료는 녹색, 시간 초과는 빨강으로 켜지고, 진행 중은 앰버로 천천히 깜빡인다. 시작 전은 꺼진 렌즈.
 */
@Composable
private fun CassetteTodayLeds(ordered: List<TaskStatus>, done: Int, total: Int) {
    val transition = rememberInfiniteTransition(label = "led")
    val pulse by transition.animateFloat(
        0.35f, 1f,
        infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
        label = "ledPulse",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .plate(Chrome.periwinkle, ChromeShapes.small)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .semantics(mergeDescendants = true) { contentDescription = "오늘 과제 ${total}개 중 ${done}개 완료" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("오늘", style = MaterialTheme.typography.titleSmall, color = Chrome.carbon)
        Spacer(Modifier.width(12.dp))
        Row(
            Modifier
                .weight(1f)
                .clip(RoundedCornerShape(4.dp))
                .background(Chrome.carbon)
                .padding(2.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(LED_PANEL)
                .padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ordered.forEach { s ->
                val (color, level) = when (s) {
                    TaskStatus.Done -> Chrome.phosphor to 1f
                    TaskStatus.Missed -> CrtAlert to 1f
                    is TaskStatus.InProgress -> Chrome.phosphorAmber to pulse
                    else -> Color.Unspecified to 0f
                }
                LedLamp(color, level, Modifier.weight(1f).height(9.dp))
            }
        }
        Spacer(Modifier.width(12.dp))
        Text("$done", style = DigitStyle.copy(fontSize = 22.sp), color = Chrome.carbon)
        Text("/$total", style = DigitStyle.copy(fontSize = 16.sp), color = Chrome.chromeIndigo)
        Spacer(Modifier.width(4.dp))
        Text("완료", style = MaterialTheme.typography.labelMedium, color = Chrome.chromeIndigo)
    }
}

/**
 * 직사각 LED 렌즈 하나. [level] 0이면 꺼진 렌즈, 1이면 다 켜진 상태(주변 번짐 포함).
 * 렌즈 위쪽엔 작은 반사광을 찍어 플라스틱 덮개처럼 보이게 한다.
 */
@Composable
private fun LedLamp(color: Color, level: Float, modifier: Modifier) {
    Canvas(modifier) {
        val r = CornerRadius(2.dp.toPx())
        if (level > 0f) {
            // 주변으로 번지는 빛: 렌즈 모양을 흐리게 번지게 찍는다
            drawIntoCanvas { canvas ->
                val glow = Paint().asFrameworkPaint().apply {
                    isAntiAlias = true
                    this.color = color.copy(alpha = 0.75f * level).toArgb()
                    maskFilter = BlurMaskFilter(6.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                }
                canvas.nativeCanvas.drawRoundRect(0f, 0f, size.width, size.height, r.x, r.y, glow)
            }
            // 렌즈: 꺼진 색 위에 켜진 색을 밝기만큼
            drawRoundRect(LED_OFF, cornerRadius = r)
            drawRoundRect(color.copy(alpha = level), cornerRadius = r)
            // 가운데 더 밝은 심
            drawRoundRect(
                Color.White.copy(alpha = 0.35f * level),
                topLeft = Offset(size.width * 0.2f, size.height * 0.35f),
                size = Size(size.width * 0.6f, size.height * 0.3f),
                cornerRadius = r,
            )
        } else {
            drawRoundRect(LED_OFF, cornerRadius = r)
        }
        // 덮개 테와 반사광
        drawRoundRect(Color.Black.copy(alpha = 0.6f), cornerRadius = r, style = Stroke(1.dp.toPx()))
        drawRect(
            Color.White.copy(alpha = if (level > 0f) 0.45f else 0.12f),
            topLeft = Offset(3.dp.toPx(), 1.5.dp.toPx()),
            size = Size(size.width * 0.25f, 1.dp.toPx()),
        )
    }
}

private val LED_PANEL = Color(0xFF141210)
private val LED_OFF = Color(0xFF3A332C)

/** 잠기거나 억제 화면이 걸린 동안의 맨 위 카드. 일반 홈과 같은 판 구조에 빨간 탭으로 상태만 바꿔 보여 준다. */
@Composable
private fun LockHeroCard(
    lock: LockState,
    method: VerifyMethod,
    autoReleaseRemaining: Long,
    onVerifyNow: () -> Unit,
    onOpenLock: () -> Unit,
) {
    val nag = lock.mode == MissAction.NAG
    FocusCard(
        modifier = Modifier.fillMaxWidth(),
        color = Chrome.platinum,
        contentPadding = PaddingValues(0.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        Box(Modifier.fillMaxWidth().height(4.dp).background(Chrome.red))
        FocusTab(
            if (nag) "억제 중" else "잠금 중",
            icon = lock.mode.icon,
            container = Chrome.red,
            content = Chrome.white,
        )
        Column(
            Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column {
                Text(lock.taskTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                Text(
                    if (nag) "인증할 때까지 ${DANMAKU_INTERVAL_MS / 60_000}분마다 문구가 지나가요"
                    else "인증할 때까지 다른 앱이 잠겨 있어요",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Chrome.redInk,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                FocusStatBox(
                    label = "자동 해제까지",
                    value = formatMinutesLeft(autoReleaseRemaining),
                    icon = PixelIcons.Hourglass,
                    large = true,
                    valueColor = Chrome.redInk,
                    caption = "늦게라도 인증하면 바로 풀려요",
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
            // 앱 안에서는 잠금 화면을 거치지 않고 바로 인증한다
            FocusButton(
                "지금 인증하기", onClick = onVerifyNow,
                modifier = Modifier.fillMaxWidth(), icon = method.actionIcon, height = 56.dp, plated = true,
            )
            // 비상 해제와 긴급전화는 잠금 화면에만 있으므로 그리로 가는 길은 남겨 둔다
            FocusButton(
                "비상 해제 · 긴급전화", onClick = onOpenLock,
                modifier = Modifier.fillMaxWidth(), style = FocusButtonStyle.Outline,
                icon = Icons.Default.Lock, height = 48.dp, plated = true,
            )
        }
    }
}

/** 지금 할 과제가 없을 때 맨 위 카드: 오늘 상황을 한 줄로 */
@Composable
private fun DaySummaryCard(entries: List<Pair<TaskEntity, TaskStatus>>, onVacation: Boolean) {
    val (message, icon) = when {
        onVacation -> "휴가 중이에요. 푹 쉬세요" to Icons.Default.Home
        entries.all { it.second is TaskStatus.RestDay || it.second == TaskStatus.Disabled } ->
            "오늘은 쉬는 날이에요" to Icons.Default.Home
        entries.all { it.second == TaskStatus.Done || it.second == TaskStatus.Disabled || it.second is TaskStatus.RestDay } ->
            "오늘 과제를 모두 끝냈어요" to PixelIcons.Sparkle
        else -> "오늘 남은 과제가 없어요" to PixelIcons.CheckCircle
    }
    FocusCard(
        modifier = Modifier.fillMaxWidth(),
        color = Chrome.lavender,
        contentPadding = PaddingValues(0.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        FocusTab("오늘", icon = PixelIcons.Flag)
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = Chrome.carbon, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(12.dp))
            // 끝낸 수/전체 수는 바로 위 오늘 진행 줄에 있다
            Text(message, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        }
    }
}

/**
 * 목록의 간결한 과제 카드. 이름·시간·상태를 먼저 보여 주고, 행동 버튼은 모든 카드에서
 * 오른쪽 같은 자리·같은 크기에 둔다. 카드를 누르면 편집 화면으로 간다.
 */
@Composable
private fun TaskCard(
    task: TaskEntity,
    status: TaskStatus,
    now: ZonedDateTime,
    lockedByThis: Boolean,
    streak: Int,
    achievements: Set<Int>,
    onVerify: () -> Unit,
    onEdit: () -> Unit,
    onStartNow: () -> Unit,
) {
    // 카메라 없는 인증은 마감 뒤에도 늦은 체크로 기록할 수 있다 (사진은 잠겨 있을 때만 늦게 받는다)
    val lateCheckable = task.verifyMethod != VerifyMethod.PHOTO
    FocusCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onEdit,
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                StatusBadge(status)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TaskIcon.fromKey(task.iconKey)?.let {
                        TaskIconMark(it, Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        task.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(PixelIcons.Clock, contentDescription = null, tint = Chrome.chromeIndigo, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "${TaskSchedule.describeDays(task.repeatDays)} · ${TaskSchedule.describeWindow(task)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Chrome.chromeIndigo,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            CardAction(task, status, lateCheckable, lockedByThis, onStartNow, onVerify)
        }
        ConditionPills(task)
        // 꺼 둔 과제는 쌓인 기록이 있을 때만 보여 준다
        if (task.enabled || streak > 0 || achievements.isNotEmpty()) {
            TaskAchievementStrip(TaskIcon.fromKey(task.iconKey), achievements, streak)
        }
        when (status) {
            is TaskStatus.InProgress -> {
                FocusProgressBar(status.progress)
                StatusLine("마감까지 ${formatMinutesLeft(Duration.between(now, status.deadline).toMillis())}", PixelIcons.Hourglass)
            }
            is TaskStatus.Upcoming -> StatusLine(formatStartsIn(now, status.startsAt), PixelIcons.Hourglass)
            is TaskStatus.RestDay -> StatusLine(
                "오늘은 쉬는 날 · " + (status.nextStart?.let { formatStartsIn(now, it) } ?: "반복 요일이 없어요"),
                Icons.Default.Home,
            )
            // 늦게라도 했으면 기록을 남길 수 있다 (기록 화면에는 "늦게 통과")
            TaskStatus.Missed -> when {
                lockedByThis -> StatusLine(
                    if (task.missAction == MissAction.NAG) "지금 인증하면 억제 화면이 멈춰요" else "지금 인증하면 잠금이 풀려요",
                    task.missAction.icon,
                    Chrome.redInk,
                )
                lateCheckable -> StatusLine("마감이 지났어요 · 했다면 늦게라도 체크해 두세요", Icons.Default.Warning)
                else -> StatusLine("마감을 놓쳤어요", Icons.Default.Warning, Chrome.redInk)
            }
            // 완료는 배지와 오른쪽 체크 원으로 충분해서 상태 줄을 따로 두지 않는다
            TaskStatus.Done -> Unit
            TaskStatus.Disabled -> StatusLine("꺼 둔 과제예요 · 눌러서 켤 수 있어요", Icons.Default.Close)
            TaskStatus.OnVacation -> StatusLine("휴가라 오늘은 쉬어요 · 연속 기록은 그대로예요", Icons.Default.Home)
        }
    }
}

/** 카드 오른쪽의 행동 버튼. 모든 상태에서 같은 52dp 원형 자리를 쓴다. */
@Composable
private fun CardAction(
    task: TaskEntity,
    status: TaskStatus,
    lateCheckable: Boolean,
    lockedByThis: Boolean,
    onStartNow: () -> Unit,
    onVerify: () -> Unit,
) {
    val title = task.title
    val method = task.verifyMethod
    // 픽셀 아이콘은 머티리얼 아이콘보다 꽉 차 보여서 조금 줄인다
    val iconScale = if (method == VerifyMethod.PHOTO || method == VerifyMethod.NFC) 0.45f else null
    when {
        status is TaskStatus.Upcoming || status is TaskStatus.RestDay ->
            FocusPlayButton(onClick = onStartNow, contentDescription = "$title 바로 시작")
        status is TaskStatus.InProgress -> VerifyPlayButton(
            onClick = onVerify, contentDescription = "$title ${method.actionLabel}",
            icon = method.actionIcon, iconScale = iconScale,
        )
        status == TaskStatus.Missed && lockedByThis -> VerifyPlayButton(
            onClick = onVerify, contentDescription = "$title 지금 인증하기",
            icon = method.actionIcon, iconScale = iconScale,
        )
        status == TaskStatus.Missed && lateCheckable -> VerifyPlayButton(
            onClick = onVerify, contentDescription = "$title 늦게라도 체크",
            icon = method.actionIcon, iconScale = iconScale, containerColor = Chrome.amber,
        )
        // 완료 원: 위는 밝게, 아래는 그늘지게 둘러 살짝 튀어나온 단추처럼
        // 카세트: 판 위 키가 눌린 채 걸린 완료 표시
        status == TaskStatus.Done && SkinState.isCassette -> PlateKey(
            onClick = {}, modifier = Modifier.size(60.dp), color = Chrome.ice, latched = true,
        ) {
            Icon(PixelIcons.Check, contentDescription = "완료", tint = Chrome.teal, modifier = Modifier.size(28.dp))
        }
        status == TaskStatus.Done -> Box(
            Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(Chrome.ice)
                .circleBevel(highlight = Color(0xCCFFFFFF), shadow = Color(0x591F7A58), width = 3.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(PixelIcons.Check, contentDescription = "완료", tint = Chrome.teal, modifier = Modifier.size(28.dp))
        }
        else -> Spacer(Modifier.size(52.dp))
    }
}

@Composable
private fun VerifyPlayButton(
    onClick: () -> Unit,
    contentDescription: String,
    icon: ImageVector,
    iconScale: Float?,
    containerColor: Color = Chrome.signal,
) = FocusPlayButton(
    onClick = onClick,
    contentDescription = contentDescription,
    icon = icon,
    containerColor = containerColor,
    iconScale = iconScale ?: 0.55f,
)

@Composable
private fun StatusLine(text: String, icon: ImageVector, color: Color = Chrome.chromeIndigo) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, color = color)
    }
}

private data class BadgeStyle(val text: String, val icon: ImageVector, val container: Color, val content: Color)

@Composable
private fun StatusBadge(status: TaskStatus) {
    val style = when (status) {
        is TaskStatus.Upcoming -> BadgeStyle("시작 전", PixelIcons.Hourglass, Chrome.sky, Chrome.carbon)
        is TaskStatus.RestDay -> BadgeStyle("쉬는 날", Icons.Default.Home, Chrome.sky, Chrome.carbon)
        is TaskStatus.InProgress -> BadgeStyle("진행 중", Icons.Default.PlayArrow, Chrome.amber, Chrome.carbon)
        TaskStatus.Done -> BadgeStyle("완료", PixelIcons.CheckCircle, Chrome.ice, Chrome.teal)
        TaskStatus.Missed -> BadgeStyle("시간 초과", Icons.Default.Warning, Chrome.redSoft, Chrome.redInk)
        TaskStatus.Disabled -> BadgeStyle("꺼짐", Icons.Default.Close, Chrome.white, Chrome.hairline)
        TaskStatus.OnVacation -> BadgeStyle("휴가", Icons.Default.Home, Chrome.ice, Chrome.teal)
    }
    if (SkinState.isCassette) {
        CrtStatusBadge(status, style.text)
        return
    }
    // 상태 배지도 위 밝은 선 + 아래 그늘로 살짝 튀어나온 명찰처럼
    Pill(
        style.text, style.container, style.content, icon = style.icon,
        modifier = Modifier.bevel(highlight = Color(0xB3FFFFFF), shadow = Color(0x40000000), highlightWidth = 1.dp, shadowWidth = 2.dp),
    )
}

/**
 * 카세트 스킨의 상태 배지: 판에 박힌 작은 검은 단말기 화면에 "> 상태" 한 줄.
 * 지금 손써야 하는 상태(진행 중, 시간 초과)는 커서가 깜빡인다.
 */
@Composable
private fun CrtStatusBadge(status: TaskStatus, text: String) {
    val ink = when (status) {
        is TaskStatus.InProgress -> Chrome.phosphorAmber
        TaskStatus.Missed -> CrtAlert
        TaskStatus.Done -> Chrome.phosphor
        TaskStatus.Disabled, TaskStatus.OnVacation -> Chrome.phosphorDim.copy(alpha = 0.55f)
        else -> Chrome.phosphorDim
    }
    val blinking = status is TaskStatus.InProgress || status == TaskStatus.Missed
    val cursorOn = if (blinking) {
        val t = rememberInfiniteTransition(label = "cursor")
        val v by t.animateFloat(
            0f, 1f,
            infiniteRepeatable(tween(1000, easing = LinearEasing), RepeatMode.Restart),
            label = "cursorBlink",
        )
        v < 0.5f
    } else false
    val glyph = DigitStyle.copy(fontSize = 15.sp, shadow = phosphorGlow(ink))
    Row(
        Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Chrome.carbon)
            .padding(2.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(Chrome.screen)
            .scanlines()
            .padding(start = 8.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
            .semantics(mergeDescendants = true) { contentDescription = "상태: $text" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("> ", style = glyph, color = ink.copy(alpha = 0.7f))
        Text(text, style = glyph, color = ink)
        // 커서 자리는 늘 차지해서 깜빡여도 폭이 흔들리지 않는다
        Text("_", style = glyph, color = if (blinking && cursorOn) ink else Color.Transparent)
    }
}

/** 인증 방식·장소·사진 조건을 아이콘과 짧은 라벨로. 좁은 화면에서는 다음 줄로 넘긴다. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConditionPills(task: TaskEntity) {
    // 사진 조건은 사진 인증 과제에만 의미가 있다
    val labels = if (task.verifyMethod == VerifyMethod.PHOTO) task.requiredLabels() else emptyList()
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Pill(task.verifyMethod.title, Chrome.white, Chrome.carbon, icon = task.verifyMethod.icon)
        task.missAction.pillText?.let { Pill(it, Chrome.white, Chrome.redInk, icon = task.missAction.icon) }
        // 탭 체크와 NFC는 장소를 보지 않는다
        val radius = task.fenceRadiusMeters()
        if (radius != null && (task.verifyMethod == VerifyMethod.PHOTO || task.verifyMethod == VerifyMethod.LOCATION)) {
            Pill("${radius.toInt()}m 이내", Chrome.white, Chrome.carbon, icon = Icons.Default.LocationOn)
        }
        if (labels.isNotEmpty()) {
            val text = if (labels.size <= 2) labels.joinToString(" · ") else "${labels.first()} 외 ${labels.size - 1}개"
            Pill(text, Chrome.white, Chrome.carbon, icon = Icons.Default.Search)
        }
    }
}

/** 설정에서 돌아올 때마다 다시 확인한다. */
@Composable
fun rememberBlockerServiceEnabled(): Boolean {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(BlockerServiceStatus.isEnabled(context)) }
    LifecycleResumeEffect(Unit) {
        enabled = BlockerServiceStatus.isEnabled(context)
        onPauseOrDispose { }
    }
    return enabled
}
