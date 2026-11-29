package com.hostelcare.presentation.navigation

import com.hostelcare.domain.model.Role

object RoleBasedNav {

    fun getDashboardRoute(role: Role?): String {
        return when (role) {
            Role.STUDENT -> Screen.StudentDashboard.route
            Role.WARDEN -> Screen.WardenDashboard.route
            Role.MESS_MANAGER -> Screen.MessDashboard.route
            Role.STAFF -> Screen.StaffDashboard.route
            Role.ADMIN -> Screen.AdminDashboard.route
            null -> Screen.Login.route
        }
    }
}
