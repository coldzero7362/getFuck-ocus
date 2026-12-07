package com.getfuckocus.ui

import com.getfuckocus.data.PassedOccurrence
import com.getfuckocus.data.TaskEntity
import com.getfuckocus.task.TaskSchedule
import com.getfuckocus.task.VacationPlan
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime

/** 홈 화면 카드에 보여줄 과제의 현재 상태. */
sealed interface TaskStatus {
    data object Disabled : TaskStatus
    /** 오늘 회차가 아직 시작 전이거나, 오늘 마감 뒤에 만든 과제라 다음 회차를 기다린다. */
    data class Upcoming(val startsAt: ZonedDateTime) : TaskStatus
    /** 오늘은 반복 요일이 아니다. [nextStart]는 다음 회차 시작 (반복 요일이 없으면 null). */
    data class RestDay(val nextStart: ZonedDateTime?) : TaskStatus
    data class InProgress(val deadline: ZonedDateTime, val progress: Float) : TaskStatus
    data object Done : TaskStatus
    data object Missed : TaskStatus
    /** 오늘 회차를 휴가로 쉰다. 알림·잠금이 없고 연속 달성도 끊기지 않는다. */
    data object OnVacation : TaskStatus
}

fun taskStatus(
    task: TaskEntity,
    now: ZonedDateTime,
    passed: Set<PassedOccurrence>,
    vacation: VacationPlan = VacationPlan.NONE,
): TaskStatus {
    if (!task.enabled) return TaskStatus.Disabled
    fun passedOn(date: LocalDate) = PassedOccurrence(task.id, TaskSchedule.dayKey(date)) in passed
    fun excused(date: LocalDate) = vacation.excuses(task, date, now.zone)

    TaskSchedule.occurrenceContaining(task, now)?.let { date ->
        if (passedOn(date)) return TaskStatus.Done
        if (excused(date)) return TaskStatus.OnVacation
        val start = TaskSchedule.windowStart(task, date, now.zone)
        val deadline = TaskSchedule.deadline(task, date, now.zone)
        val total = Duration.between(start, deadline).toMillis().toFloat()
        val elapsed = Duration.between(start, now).toMillis().toFloat()
        return TaskStatus.InProgress(deadline, (elapsed / total).coerceIn(0f, 1f))
    }

    val today = now.toLocalDate()
    if (!TaskSchedule.hasOccurrence(task, today, now.zone)) {
        return TaskStatus.RestDay(TaskSchedule.nextOccurrenceStart(task, now))
    }
    val todayStart = TaskSchedule.windowStart(task, today, now.zone)
    if (now.isBefore(todayStart)) {
        return if (excused(today)) TaskStatus.OnVacation else TaskStatus.Upcoming(todayStart)
    }

    // 오늘 회차는 끝났다
    if (passedOn(today)) return TaskStatus.Done
    val deadline = TaskSchedule.deadline(task, today, now.zone)
    if (task.createdAt >= deadline.toInstant().toEpochMilli()) {
        // 오늘 마감이 지난 뒤에 만든 과제는 다음 회차부터
        TaskSchedule.nextOccurrenceStart(task, now)?.let { return TaskStatus.Upcoming(it) }
    }
    if (excused(today)) return TaskStatus.OnVacation
    return TaskStatus.Missed
}
