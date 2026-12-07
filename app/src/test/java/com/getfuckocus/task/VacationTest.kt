package com.getfuckocus.task

import com.getfuckocus.DAY
import com.getfuckocus.at
import com.getfuckocus.data.PassRecord
import com.getfuckocus.task
import com.getfuckocus.ui.TaskStatus
import com.getfuckocus.ui.taskStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** 기본 과제: 매일 07:00~08:00. DAY(2026-11-05)는 목요일. */
class VacationTest {
    private fun millis(hour: Int, minute: Int = 0, date: LocalDate = DAY) = at(hour, minute, date = date).toInstant().toEpochMilli()
    private fun deadline(date: LocalDate) = millis(8, date = date)
    private fun pass(date: LocalDate, hour: Int, minute: Int = 0) =
        PassRecord(1, TaskSchedule.dayKey(date), millis(hour, minute, date))

    @Test
    fun `휴가는 시작 뒤 마감인 회차부터 끝나는 날까지 쉬게 한다`() {
        // 그제 06:00에 켜서 어제까지
        val v = VacationPeriod(millis(6, date = DAY.minusDays(2)), untilDay = DAY.minusDays(1))
        assertFalse(v.excuses(DAY.minusDays(3), deadline(DAY.minusDays(3))))
        assertTrue(v.excuses(DAY.minusDays(2), deadline(DAY.minusDays(2))))
        assertTrue(v.excuses(DAY.minusDays(1), deadline(DAY.minusDays(1))))
        assertFalse(v.excuses(DAY, deadline(DAY)))
    }

    @Test
    fun `이미 마감이 지난 회차는 나중에 휴가를 켜도 쉬게 하지 않는다`() {
        // 오늘 08:00 마감을 놓치고 09:00에 휴가를 켰다
        val v = VacationPeriod(millis(9), untilDay = DAY.plusDays(3))
        assertFalse(v.excuses(DAY, deadline(DAY)))
        assertTrue(v.excuses(DAY.plusDays(1), deadline(DAY.plusDays(1))))
    }

    @Test
    fun `일찍 끝내면 그 뒤 마감인 회차는 다시 돌아온다`() {
        val v = VacationPeriod(millis(6, date = DAY.minusDays(2)), untilDay = DAY.plusDays(5), endedAtMillis = millis(7, 30))
        assertTrue(v.excuses(DAY.minusDays(1), deadline(DAY.minusDays(1))))
        assertFalse(v.excuses(DAY, deadline(DAY)))
    }

    @Test
    fun `휴가로 쉰 회차는 연속 달성을 끊지 않는다`() {
        // 4일 전·3일 전 통과, 그제·어제는 휴가, 오늘은 진행 중
        val plan = VacationPlan(listOf(VacationPeriod(millis(9, date = DAY.minusDays(3)), untilDay = DAY.minusDays(1))))
        val records = listOf(pass(DAY.minusDays(4), 7, 10), pass(DAY.minusDays(3), 7, 10))
        assertEquals(0, History.streak(task(), at(7, 30), PassIndex(records)))
        assertEquals(2, History.streak(task(), at(7, 30), PassIndex(records, plan)))
        assertEquals(OccurrenceResult.NONE, History.occurrenceResult(task(), DAY.minusDays(1), at(12), PassIndex(records, plan)))
    }

    @Test
    fun `휴가 중에도 마감 전에 인증했으면 통과로 친다`() {
        val plan = VacationPlan(listOf(VacationPeriod(millis(0, date = DAY.minusDays(1)), untilDay = DAY)))
        val passes = PassIndex(listOf(pass(DAY.minusDays(1), 7, 10)), plan)
        assertEquals(OccurrenceResult.PASSED, History.occurrenceResult(task(), DAY.minusDays(1), at(12), passes))
    }

    @Test
    fun `휴가 중인 과제는 홈에서 휴가로 보인다`() {
        val plan = VacationPlan(listOf(VacationPeriod(millis(0), untilDay = DAY)))
        assertEquals(TaskStatus.OnVacation, taskStatus(task(), at(6), emptySet(), plan))
        assertEquals(TaskStatus.OnVacation, taskStatus(task(), at(7, 30), emptySet(), plan))
        assertEquals(TaskStatus.OnVacation, taskStatus(task(), at(12), emptySet(), plan))
        // 휴가가 끝난 다음 날은 다시 평소대로
        assertEquals(TaskStatus.Upcoming(at(7, date = DAY.plusDays(1))), taskStatus(task(), at(6, date = DAY.plusDays(1)), emptySet(), plan))
    }

    @Test
    fun `저장 형식을 되읽는다`() {
        val v = VacationPeriod(123L, DAY, endedAtMillis = 456L)
        assertEquals(v, VacationPeriod.decode(v.encode()))
        assertEquals(v.copy(endedAtMillis = null), VacationPeriod.decode(v.copy(endedAtMillis = null).encode()))
        assertNull(VacationPeriod.decode("엉망"))
    }
}
