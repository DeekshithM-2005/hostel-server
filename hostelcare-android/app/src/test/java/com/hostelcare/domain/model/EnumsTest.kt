package com.hostelcare.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class EnumsTest {

    @Test
    fun `ComplaintStatus has all expected statuses with valid display names`() {
        assertEquals("Open", ComplaintStatus.OPEN.displayName)
        assertEquals("Assigned", ComplaintStatus.ASSIGNED.displayName)
        assertEquals("In Progress", ComplaintStatus.IN_PROGRESS.displayName)
        assertEquals("Resolved", ComplaintStatus.RESOLVED.displayName)
        assertEquals("Reopened", ComplaintStatus.REOPENED.displayName)
        assertEquals("Closed", ComplaintStatus.CLOSED.displayName)
        assertEquals("Escalated", ComplaintStatus.ESCALATED.displayName)
    }

    @Test
    fun `Priority has all expected levels with valid display names`() {
        assertEquals("Low", Priority.LOW.displayName)
        assertEquals("Medium", Priority.MEDIUM.displayName)
        assertEquals("High", Priority.HIGH.displayName)
        assertEquals("Critical", Priority.CRITICAL.displayName)
    }

    @Test
    fun `Role enum values correspond to backend roles`() {
        assertNotNull(Role.valueOf("STUDENT"))
        assertNotNull(Role.valueOf("WARDEN"))
        assertNotNull(Role.valueOf("MESS_MANAGER"))
        assertNotNull(Role.valueOf("STAFF"))
        assertNotNull(Role.valueOf("ADMIN"))
    }
}
