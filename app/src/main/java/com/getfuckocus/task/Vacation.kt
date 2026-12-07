package com.getfuckocus.task

import android.content.Context
import androidx.core.content.edit
import com.getfuckocus.safety.DeviceClock
import com.getfuckocus.safety.SafetyPolicy
import com.getfuckocus.safety.Stamp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * 휴가 한 번. [startsAtMillis]부터 [untilDay] 끝까지 모든 과제를 쉰다.
 * 일찍 끝내면 [endedAtMillis]부터 다시 과제가 돌아간다.
 */
data class VacationPeriod(
    val startsAtMillis: Long,
    val untilDay: LocalDate,
    val endedAtMillis: Long? = null,
) {
    /**
     * 이 휴가가 [date] 회차(마감 [deadlineMillis])를 쉬게 하는지.
     * 휴가가 시작되기 전에 이미 마감이 지난 회차는 쉬게 하지 않는다. 놓친 다음에 휴가를 켜서 지울 수 없게 하기 위해서다.
     */
    fun excuses(date: LocalDate, deadlineMillis: Long): Boolean =
        deadlineMillis > startsAtMillis &&
            !date.isAfter(untilDay) &&
            (endedAtMillis == null || deadlineMillis < endedAtMillis)

    /** [today] 기준으로 아직 끝나지 않은 휴가인지 (시작 전 대기 포함) */
    fun isOngoing(today: LocalDate): Boolean = endedAtMillis == null && !today.isAfter(untilDay)

    fun encode(): String = "$startsAtMillis|$untilDay|${endedAtMillis ?: ""}"

    companion object {
        fun decode(s: String): VacationPeriod? = runCatching {
            val (start, until, ended) = s.split('|')
            VacationPeriod(start.toLong(), LocalDate.parse(until), ended.toLongOrNull())
        }.getOrNull()
    }
}

/** 지금까지의 휴가 전체. 회차마다 쉬는 날인지 묻는 데 쓴다. */
class VacationPlan(val periods: List<VacationPeriod>) {
    fun excuses(date: LocalDate, deadlineMillis: Long): Boolean = periods.any { it.excuses(date, deadlineMillis) }

    fun excuses(task: com.getfuckocus.data.TaskEntity, date: LocalDate, zone: ZoneId): Boolean =
        periods.isNotEmpty() &&
            excuses(date, TaskSchedule.deadline(task, date, zone).toInstant().toEpochMilli())

    companion object {
        val NONE = VacationPlan(emptyList())
    }
}

/** 화면에 보여 줄 지금 휴가 상태 */
data class VacationStatus(val period: VacationPeriod, val active: Boolean)

/**
 * 휴가 저장소. 켜도 [SafetyPolicy.VACATION_DELAY_MS] 뒤부터 효과가 난다.
 * 잠긴 뒤에 휴가를 켜서 비상 해제(15분)보다 빨리 빠져나가지 못하게 하기 위해서다.
 * 대기 시간은 [Stamp.elapsedSince]로 재므로 같은 부팅 안에서는 시계를 앞으로 돌려도 줄지 않는다.
 */
class VacationStore(context: Context, private val clock: DeviceClock) {
    private val prefs = context.getSharedPreferences("vacation", Context.MODE_PRIVATE)
    private val _periods = MutableStateFlow(readPeriods())

    /** 지난 휴가까지 모두. 기록·연속 달성 계산에 쓴다 */
    val periods: StateFlow<List<VacationPeriod>> = _periods.asStateFlow()

    fun plan(): VacationPlan = VacationPlan(_periods.value)

    /** 마감 판정·잠금에 쓰는 휴가: 아직 대기 중인 휴가는 뺀다 */
    fun enforcedPlan(): VacationPlan {
        val pending = current()?.takeIf { !isActive() }
        return VacationPlan(_periods.value.filter { it != pending })
    }

    /** 끝나지 않은 휴가 (대기 중 포함) */
    fun current(today: LocalDate = LocalDate.now()): VacationPeriod? =
        _periods.value.lastOrNull()?.takeIf { it.isOngoing(today) }

    fun status(today: LocalDate = LocalDate.now()): VacationStatus? =
        current(today)?.let { VacationStatus(it, isActive(today)) }

    /** 휴가가 지금 효과를 내고 있는지 */
    fun isActive(today: LocalDate = LocalDate.now()): Boolean {
        current(today) ?: return false
        val requestedAt = readRequestedAt() ?: return true
        return requestedAt.elapsedSince(clock) >= SafetyPolicy.VACATION_DELAY_MS
    }

    /** [untilDay]까지 휴가. 이미 휴가 중이면 끝나는 날만 바꾼다. */
    @Synchronized
    fun start(untilDay: LocalDate) {
        val list = _periods.value
        val ongoing = current()
        val next = if (ongoing != null) {
            list.dropLast(1) + ongoing.copy(untilDay = untilDay)
        } else {
            val requested = clock.now()
            prefs.edit {
                putLong(KEY_REQ_WALL, requested.wallMillis)
                putLong(KEY_REQ_ELAPSED, requested.elapsedMillis)
                putInt(KEY_REQ_BOOT, requested.bootCount)
            }
            list + VacationPeriod(clock.trustedNowMillis() + SafetyPolicy.VACATION_DELAY_MS, untilDay)
        }
        write(next)
    }

    /** 휴가를 바로 끝낸다. 아직 시작 전이었으면 없던 일로 한다. */
    @Synchronized
    fun end() {
        val ongoing = current() ?: return
        val list = _periods.value.dropLast(1)
        write(if (isActive()) list + ongoing.copy(endedAtMillis = clock.trustedNowMillis()) else list)
    }

    private fun write(list: List<VacationPeriod>) {
        val kept = list.takeLast(MAX_KEPT)
        prefs.edit { putString(KEY_PERIODS, kept.joinToString("\n") { it.encode() }) }
        _periods.value = kept
    }

    private fun readPeriods(): List<VacationPeriod> =
        prefs.getString(KEY_PERIODS, null).orEmpty()
            .lines()
            .filter { it.isNotBlank() }
            .mapNotNull(VacationPeriod::decode)

    private fun readRequestedAt(): Stamp? {
        if (!prefs.contains(KEY_REQ_WALL)) return null
        return Stamp(prefs.getLong(KEY_REQ_WALL, 0), prefs.getLong(KEY_REQ_ELAPSED, 0), prefs.getInt(KEY_REQ_BOOT, -1))
    }

    /** 휴가가 효과를 내기 시작하는 시각 (알람용) */
    fun activationAtMillis(): Long? = current()?.takeIf { !isActive() }?.startsAtMillis

    private companion object {
        const val KEY_PERIODS = "periods"
        const val KEY_REQ_WALL = "requested_wall"
        const val KEY_REQ_ELAPSED = "requested_elapsed"
        const val KEY_REQ_BOOT = "requested_boot"
        /** 기록 달력은 1년 남짓만 보므로 그보다 오래된 휴가는 버려도 된다 */
        const val MAX_KEPT = 60
    }
}

fun VacationPeriod.startDate(zone: ZoneId = ZoneId.systemDefault()): LocalDate =
    Instant.ofEpochMilli(startsAtMillis).atZone(zone).toLocalDate()
