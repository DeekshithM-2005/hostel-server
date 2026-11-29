package com.hostelcare.domain.model

enum class Role {
    STUDENT,
    WARDEN,
    MESS_MANAGER,
    STAFF,
    ADMIN
}

enum class ComplaintType {
    ROOM,
    MESS
}

enum class ComplaintStatus(val displayName: String) {
    OPEN("Open"),
    ASSIGNED("Assigned"),
    IN_PROGRESS("In Progress"),
    RESOLVED("Resolved"),
    REOPENED("Reopened"),
    CLOSED("Closed"),
    ESCALATED("Escalated")
}

enum class Priority(val displayName: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High"),
    CRITICAL("Critical")
}

enum class MealType(val displayName: String) {
    BREAKFAST("Breakfast"),
    LUNCH("Lunch"),
    SNACKS("Snacks"),
    DINNER("Dinner")
}
