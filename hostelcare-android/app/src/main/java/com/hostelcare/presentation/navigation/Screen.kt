 package com.hostelcare.presentation.navigation

sealed class Screen(val route: String) {
    // Splash
    data object Splash : Screen("splash")

    // Auth routes
    data object Login : Screen("auth/login")
    data object Register : Screen("auth/register")
    data object VerifyOtp : Screen("auth/verify-otp?email={email}") {
        fun createRoute(email: String): String = "auth/verify-otp?email=$email"
    }
    data object ForgotPassword : Screen("auth/forgot-password")
    data object ResetPassword : Screen("auth/reset-password?email={email}") {
        fun createRoute(email: String): String = "auth/reset-password?email=$email"
    }

    // Role-specific Dashboards
    data object StudentDashboard : Screen("dashboard/student")
    data object WardenDashboard : Screen("dashboard/warden")
    data object MessDashboard : Screen("dashboard/mess")
    data object StaffDashboard : Screen("dashboard/staff")
    data object AdminDashboard : Screen("dashboard/admin")

    // Complaint routes
    data object ComplaintList : Screen("complaints")
    data object CreateComplaint : Screen("complaints/create")
    data object ComplaintDetail : Screen("complaints/{id}") {
        fun createRoute(id: String): String = "complaints/$id"
    }

    // Mess routes
    data object MessMenu : Screen("mess/menu")
    data object MessComplaint : Screen("mess/complaint")
    data object PublicMessFeed : Screen("mess/feed")
    data object RateMeal : Screen("mess/rate")

    // Notifications
    data object Notifications : Screen("notifications")

    // Profile & Settings
    data object Profile : Screen("profile")
    data object Settings : Screen("settings")

    // Component Showcase (Design system testing)
    data object ComponentShowcase : Screen("showcase")
}
