package com.hostelcare.presentation.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import com.hostelcare.data.local.preferences.TokenStore
import com.hostelcare.presentation.admin.AdminDashboardScreen
import com.hostelcare.presentation.admin.AdminViewModel
import com.hostelcare.presentation.auth.AuthViewModel
import com.hostelcare.presentation.auth.ForgotPasswordScreen
import com.hostelcare.presentation.auth.LoginScreen
import com.hostelcare.presentation.auth.OtpVerificationScreen
import com.hostelcare.presentation.auth.RegisterScreen
import com.hostelcare.presentation.auth.ResetPasswordScreen
import com.hostelcare.presentation.complaint.ComplaintDetailScreen
import com.hostelcare.presentation.complaint.ComplaintListScreen
import com.hostelcare.presentation.complaint.ComplaintViewModel
import com.hostelcare.presentation.complaint.CreateComplaintScreen
import com.hostelcare.presentation.home.StudentHomeScreen
import com.hostelcare.presentation.mess.MessComplaintScreen
import com.hostelcare.presentation.mess.MessManagerDashboardScreen
import com.hostelcare.presentation.mess.MessManagerViewModel
import com.hostelcare.presentation.mess.MessMenuScreen
import com.hostelcare.presentation.mess.MessViewModel
import com.hostelcare.presentation.mess.PublicMessFeedScreen
import com.hostelcare.presentation.notification.NotificationScreen
import com.hostelcare.presentation.notification.NotificationViewModel
import com.hostelcare.presentation.profile.ProfileScreen
import com.hostelcare.presentation.profile.ProfileViewModel
import com.hostelcare.presentation.settings.SettingsScreen
import com.hostelcare.presentation.settings.SettingsViewModel
import com.hostelcare.presentation.showcase.ComponentShowcaseScreen
import com.hostelcare.presentation.splash.SplashScreen
import com.hostelcare.presentation.staff.StaffDashboardScreen
import com.hostelcare.presentation.staff.StaffViewModel
import com.hostelcare.presentation.warden.WardenDashboardScreen
import com.hostelcare.presentation.warden.WardenViewModel

@Composable
fun NavGraph(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    startDestination: String = Screen.Splash.route,
    deepLinkBus: DeepLinkBus? = null,
    tokenStore: TokenStore? = null,
    sessionTimeoutManager: com.hostelcare.util.SessionTimeoutManager? = null
) {
    // Redirect safely to Login when inactivity timeout revokes the session
    if (sessionTimeoutManager != null) {
        val timedOut by sessionTimeoutManager.sessionTimedOut.collectAsStateWithLifecycle()
        LaunchedEffect(timedOut) {
            if (timedOut) {
                navController.navigate(Screen.Login.route) {
                    popUpTo(0) { inclusive = true }
                    launchSingleTop = true
                }
            }
        }
    }

    // Handle incoming FCM push notification / URI deep links once authenticated
    if (deepLinkBus != null && tokenStore != null) {
        val pendingComplaintId by deepLinkBus.pendingComplaintId.collectAsStateWithLifecycle()
        val isLoggedIn by tokenStore.isLoggedIn.collectAsStateWithLifecycle()

        LaunchedEffect(pendingComplaintId, isLoggedIn) {
            val targetId = pendingComplaintId
            if (!targetId.isNullOrBlank() && isLoggedIn) {
                val roleRoute = RoleBasedNav.getDashboardRoute(tokenStore.getUserRole())
                val currentRoute = navController.currentBackStackEntry?.destination?.route
                if (currentRoute == null || currentRoute == Screen.Splash.route || currentRoute == Screen.Login.route) {
                    navController.navigate(roleRoute) {
                        popUpTo(0) { inclusive = true }
                    }
                }
                navController.navigate(Screen.ComplaintDetail.createRoute(targetId)) {
                    launchSingleTop = true
                }
                deepLinkBus.consumeComplaintDeepLink()
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier,
        enterTransition = {
            slideIntoContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Left,
                animationSpec = tween(280)
            ) + fadeIn(animationSpec = tween(220))
        },
        exitTransition = {
            slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Left,
                animationSpec = tween(260)
            ) + fadeOut(animationSpec = tween(200))
        },
        popEnterTransition = {
            slideIntoContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Right,
                animationSpec = tween(280)
            ) + fadeIn(animationSpec = tween(220))
        },
        popExitTransition = {
            slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Right,
                animationSpec = tween(260)
            ) + fadeOut(animationSpec = tween(200))
        }
    ) {
        // Splash Screen
        composable(Screen.Splash.route) {
            val authViewModel: AuthViewModel = hiltViewModel()
            SplashScreen(
                viewModel = authViewModel,
                onNavigateToDashboard = { targetRoute ->
                    navController.navigate(targetRoute) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                },
                onNavigateToLogin = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                }
            )
        }

        // Login Screen
        composable(Screen.Login.route) {
            val authViewModel: AuthViewModel = hiltViewModel()
            LoginScreen(
                viewModel = authViewModel,
                onNavigateToDashboard = { targetRoute ->
                    navController.navigate(targetRoute) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                onNavigateToRegister = {
                    navController.navigate(Screen.Register.route)
                },
                onNavigateToForgotPassword = {
                    navController.navigate(Screen.ForgotPassword.route)
                }
            )
        }

        // Register Screen
        composable(Screen.Register.route) {
            val authViewModel: AuthViewModel = hiltViewModel()
            RegisterScreen(
                viewModel = authViewModel,
                onNavigateToVerifyOtp = { email ->
                    navController.navigate(Screen.VerifyOtp.createRoute(email))
                },
                onNavigateToLogin = {
                    navController.popBackStack()
                }
            )
        }

        // OTP Verification Screen
        composable(
            route = Screen.VerifyOtp.route,
            arguments = listOf(
                navArgument("email") {
                    type = NavType.StringType
                    defaultValue = ""
                }
            )
        ) { backStackEntry ->
            val email = backStackEntry.arguments?.getString("email") ?: ""
            val authViewModel: AuthViewModel = hiltViewModel()
            OtpVerificationScreen(
                email = email,
                viewModel = authViewModel,
                onNavigateToDashboard = { targetRoute ->
                    navController.navigate(targetRoute) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        // Forgot Password Screen
        composable(Screen.ForgotPassword.route) {
            val authViewModel: AuthViewModel = hiltViewModel()
            ForgotPasswordScreen(
                viewModel = authViewModel,
                onNavigateToResetPassword = { email ->
                    navController.navigate(Screen.ResetPassword.createRoute(email))
                },
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        // Reset Password Screen
        composable(
            route = Screen.ResetPassword.route,
            arguments = listOf(
                navArgument("email") {
                    type = NavType.StringType
                    defaultValue = ""
                }
            )
        ) { backStackEntry ->
            val email = backStackEntry.arguments?.getString("email") ?: ""
            val authViewModel: AuthViewModel = hiltViewModel()
            ResetPasswordScreen(
                email = email,
                viewModel = authViewModel,
                onNavigateToLogin = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.ForgotPassword.route) { inclusive = true }
                    }
                },
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        // Student Dashboard / Home
        composable(Screen.StudentDashboard.route) {
            val complaintViewModel: ComplaintViewModel = hiltViewModel()
            val notificationViewModel: NotificationViewModel = hiltViewModel()
            val notifState by notificationViewModel.uiState.collectAsStateWithLifecycle()
            StudentHomeScreen(
                viewModel = complaintViewModel,
                onNavigateToCreateComplaint = {
                    navController.navigate(Screen.CreateComplaint.route)
                },
                onNavigateToComplaintList = {
                    navController.navigate(Screen.ComplaintList.route)
                },
                onNavigateToComplaintDetail = { id ->
                    navController.navigate(Screen.ComplaintDetail.createRoute(id))
                },
                onNavigateToMenu = {
                    navController.navigate(Screen.MessMenu.route)
                },
                onNavigateToNotifications = {
                    navController.navigate(Screen.Notifications.route)
                },
                onNavigateToProfile = {
                    navController.navigate(Screen.Profile.route)
                },
                unreadNotificationCount = notifState.unreadCount,
                onLogout = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        // Complaint List Screen
        composable(Screen.ComplaintList.route) {
            val complaintViewModel: ComplaintViewModel = hiltViewModel()
            ComplaintListScreen(
                viewModel = complaintViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToDetail = { id ->
                    navController.navigate(Screen.ComplaintDetail.createRoute(id))
                },
                onNavigateToCreate = {
                    navController.navigate(Screen.CreateComplaint.route)
                }
            )
        }

        // Create Complaint Screen
        composable(Screen.CreateComplaint.route) {
            val complaintViewModel: ComplaintViewModel = hiltViewModel()
            CreateComplaintScreen(
                viewModel = complaintViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onComplaintCreated = { id ->
                    navController.navigate(Screen.ComplaintDetail.createRoute(id)) {
                        popUpTo(Screen.CreateComplaint.route) { inclusive = true }
                    }
                }
            )
        }

        // Complaint Detail Screen (supports hostelcare://complaints/{id} FCM deep link)
        composable(
            route = Screen.ComplaintDetail.route,
            arguments = listOf(
                navArgument("id") {
                    type = NavType.StringType
                    defaultValue = ""
                }
            ),
            deepLinks = listOf(
                navDeepLink {
                    uriPattern = "${DeepLinkBus.COMPLAINT_DEEP_LINK_BASE}/{id}"
                }
            )
        ) { backStackEntry ->
            val complaintId = backStackEntry.arguments?.getString("id") ?: ""
            val complaintViewModel: ComplaintViewModel = hiltViewModel()
            ComplaintDetailScreen(
                complaintId = complaintId,
                viewModel = complaintViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        // Mess Menu Screen
        composable(Screen.MessMenu.route) {
            val messViewModel: MessViewModel = hiltViewModel()
            MessMenuScreen(
                viewModel = messViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToMessComplaint = {
                    navController.navigate(Screen.MessComplaint.route)
                },
                onNavigateToPublicFeed = {
                    navController.navigate(Screen.PublicMessFeed.route)
                }
            )
        }

        // Mess Complaint Screen
        composable(Screen.MessComplaint.route) {
            val messViewModel: MessViewModel = hiltViewModel()
            MessComplaintScreen(
                viewModel = messViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onComplaintSubmitted = {
                    navController.navigate(Screen.PublicMessFeed.route) {
                        popUpTo(Screen.MessComplaint.route) { inclusive = true }
                    }
                }
            )
        }

        // Public Mess Feed Screen
        composable(Screen.PublicMessFeed.route) {
            val messViewModel: MessViewModel = hiltViewModel()
            PublicMessFeedScreen(
                viewModel = messViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToCreateComplaint = {
                    navController.navigate(Screen.MessComplaint.route)
                },
                onNavigateToDetail = { id ->
                    navController.navigate(Screen.ComplaintDetail.createRoute(id))
                }
            )
        }

        // Warden Dashboard
        composable(Screen.WardenDashboard.route) {
            val wardenViewModel: WardenViewModel = hiltViewModel()
            val notificationViewModel: NotificationViewModel = hiltViewModel()
            val notifState by notificationViewModel.uiState.collectAsStateWithLifecycle()
            WardenDashboardScreen(
                viewModel = wardenViewModel,
                onNavigateToDetail = { id ->
                    navController.navigate(Screen.ComplaintDetail.createRoute(id))
                },
                onNavigateToNotifications = {
                    navController.navigate(Screen.Notifications.route)
                },
                onNavigateToProfile = {
                    navController.navigate(Screen.Profile.route)
                },
                unreadNotificationCount = notifState.unreadCount
            )
        }

        // Mess Manager Dashboard
        composable(Screen.MessDashboard.route) {
            val messManagerViewModel: MessManagerViewModel = hiltViewModel()
            val notificationViewModel: NotificationViewModel = hiltViewModel()
            val notifState by notificationViewModel.uiState.collectAsStateWithLifecycle()
            MessManagerDashboardScreen(
                viewModel = messManagerViewModel,
                onNavigateToNotifications = {
                    navController.navigate(Screen.Notifications.route)
                },
                onNavigateToProfile = {
                    navController.navigate(Screen.Profile.route)
                },
                onNavigateToComplaintDetail = { id ->
                    navController.navigate(Screen.ComplaintDetail.createRoute(id))
                },
                unreadNotificationCount = notifState.unreadCount
            )
        }

        // Staff Dashboard
        composable(Screen.StaffDashboard.route) {
            val staffViewModel: StaffViewModel = hiltViewModel()
            val notificationViewModel: NotificationViewModel = hiltViewModel()
            val notifState by notificationViewModel.uiState.collectAsStateWithLifecycle()
            StaffDashboardScreen(
                viewModel = staffViewModel,
                onNavigateToDetail = { id ->
                    navController.navigate(Screen.ComplaintDetail.createRoute(id))
                },
                onNavigateToNotifications = {
                    navController.navigate(Screen.Notifications.route)
                },
                onNavigateToProfile = {
                    navController.navigate(Screen.Profile.route)
                },
                unreadNotificationCount = notifState.unreadCount
            )
        }

        // Admin Dashboard Console
        composable(Screen.AdminDashboard.route) {
            val adminViewModel: AdminViewModel = hiltViewModel()
            val notificationViewModel: NotificationViewModel = hiltViewModel()
            val notifState by notificationViewModel.uiState.collectAsStateWithLifecycle()
            AdminDashboardScreen(
                viewModel = adminViewModel,
                onNavigateToNotifications = {
                    navController.navigate(Screen.Notifications.route)
                },
                onNavigateToProfile = {
                    navController.navigate(Screen.Profile.route)
                },
                onNavigateToComplaintDetail = { id ->
                    navController.navigate(Screen.ComplaintDetail.createRoute(id))
                },
                unreadNotificationCount = notifState.unreadCount
            )
        }

        // Notification Center Screen
        composable(Screen.Notifications.route) {
            val notificationViewModel: NotificationViewModel = hiltViewModel()
            NotificationScreen(
                viewModel = notificationViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToComplaint = { id ->
                    navController.navigate(Screen.ComplaintDetail.createRoute(id))
                },
                onNavigateToMenu = {
                    navController.navigate(Screen.MessMenu.route)
                }
            )
        }

        // Profile Screen
        composable(Screen.Profile.route) {
            val profileViewModel: ProfileViewModel = hiltViewModel()
            ProfileScreen(
                viewModel = profileViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToSettings = {
                    navController.navigate(Screen.Settings.route)
                },
                onLogoutComplete = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        // App Settings & Accessibility Screen
        composable(Screen.Settings.route) {
            val settingsViewModel: SettingsViewModel = hiltViewModel()
            SettingsScreen(
                viewModel = settingsViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        // UI Component Showcase
        composable(Screen.ComponentShowcase.route) {
            ComponentShowcaseScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}
