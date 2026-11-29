package com.hostelcare.domain.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date
import java.util.concurrent.TimeUnit

class ComplaintBusinessRulesTest {

    @Test
    fun `canReopen returns true for RESOLVED complaint updated within 7 days`() {
        val threeDaysAgo = Date(System.currentTimeMillis() - TimeUnit.DAYS.toMillis(3))
        val complaint = sampleComplaint(status = ComplaintStatus.RESOLVED, updatedAt = threeDaysAgo)

        assertTrue(complaint.canReopen)
    }

    @Test
    fun `canReopen returns false for non-RESOLVED complaints`() {
        val oneDayAgo = Date(System.currentTimeMillis() - TimeUnit.DAYS.toMillis(1))

        assertFalse(sampleComplaint(status = ComplaintStatus.OPEN, updatedAt = oneDayAgo).canReopen)
        assertFalse(sampleComplaint(status = ComplaintStatus.IN_PROGRESS, updatedAt = oneDayAgo).canReopen)
        assertFalse(sampleComplaint(status = ComplaintStatus.CLOSED, updatedAt = oneDayAgo).canReopen)
        assertFalse(sampleComplaint(status = ComplaintStatus.REOPENED, updatedAt = oneDayAgo).canReopen)
    }

    @Test
    fun `canReopen returns false for RESOLVED complaint older than 7 days`() {
        val tenDaysAgo = Date(System.currentTimeMillis() - TimeUnit.DAYS.toMillis(10))
        val complaint = sampleComplaint(status = ComplaintStatus.RESOLVED, updatedAt = tenDaysAgo)

        assertFalse(complaint.canReopen)
    }

    private fun sampleComplaint(status: ComplaintStatus, updatedAt: Date): Complaint {
        return Complaint(
            id = "c-1",
            type = ComplaintType.ROOM,
            category = "PLUMBING",
            title = "Leaking pipe",
            description = "Pipe is leaking water under the sink",
            priority = Priority.MEDIUM,
            status = status,
            isAnonymous = false,
            studentId = "s-1",
            hostelId = "h-1",
            createdAt = Date(System.currentTimeMillis() - TimeUnit.DAYS.toMillis(14)),
            updatedAt = updatedAt
        )
    }
}
