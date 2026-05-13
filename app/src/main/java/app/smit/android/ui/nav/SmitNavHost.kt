package app.smit.android.ui.nav

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import app.smit.android.ui.auth.LoginScreen
import app.smit.android.ui.auth.OnboardingFlow
import app.smit.android.ui.chat.TempChatScreen
import app.smit.android.ui.common.SplashScreen
import app.smit.android.ui.discover.DiscoverScreen
import app.smit.android.ui.feedback.FeedbackScreen
import app.smit.android.ui.history.MeetupsHistoryScreen
import app.smit.android.ui.inbox.InboxScreen
import app.smit.android.ui.meetup.MeetupDetailScreen
import app.smit.android.ui.meetup.ProposeMeetupScreen
import app.smit.android.ui.profile.MyProfileScreen
import app.smit.android.ui.shop.ShopScreen

/**
 * SMIT 라우트.
 *
 * 핵심 흐름:
 *   SPLASH → LOGIN → ONBOARDING → DISCOVER
 *   DISCOVER → INBOX → PROPOSE_MEETUP → MEETUP_DETAIL → TEMP_CHAT → FEEDBACK
 */
enum class SmitRoute(val route: String) {
    SPLASH("splash"),
    LOGIN("login"),
    ONBOARDING("onboarding"),
    DISCOVER("discover"),
    INBOX("inbox"),
    PROPOSE_MEETUP("propose_meetup/{matchId}"),
    MEETUP_DETAIL("meetup_detail/{meetupId}"),
    TEMP_CHAT("temp_chat/{meetupId}"),
    FEEDBACK("feedback/{meetupId}/{targetUserId}"),
    MY_PROFILE("my_profile"),
    MEETUPS_HISTORY("meetups_history"),
    SHOP("shop"),
    ;

    companion object {
        fun proposeMeetup(matchId: String) = "propose_meetup/$matchId"
        fun meetupDetail(meetupId: String) = "meetup_detail/$meetupId"
        fun tempChat(meetupId: String) = "temp_chat/$meetupId"
        fun feedback(meetupId: String, targetUserId: String) = "feedback/$meetupId/$targetUserId"
    }
}

@Composable
fun SmitNavHost(navController: NavHostController) {
    NavHost(navController = navController, startDestination = SmitRoute.SPLASH.route) {

        composable(SmitRoute.SPLASH.route) {
            SplashScreen(
                onSignedIn = {
                    navController.navigate(SmitRoute.DISCOVER.route) {
                        popUpTo(SmitRoute.SPLASH.route) { inclusive = true }
                    }
                },
                onNotSignedIn = {
                    navController.navigate(SmitRoute.LOGIN.route) {
                        popUpTo(SmitRoute.SPLASH.route) { inclusive = true }
                    }
                },
            )
        }

        composable(SmitRoute.LOGIN.route) {
            LoginScreen(
                onSignedInNew = {
                    navController.navigate(SmitRoute.ONBOARDING.route) {
                        popUpTo(SmitRoute.LOGIN.route) { inclusive = true }
                    }
                },
                onSignedInExisting = {
                    navController.navigate(SmitRoute.DISCOVER.route) {
                        popUpTo(SmitRoute.LOGIN.route) { inclusive = true }
                    }
                },
            )
        }

        composable(SmitRoute.ONBOARDING.route) {
            OnboardingFlow(onCompleted = {
                navController.navigate(SmitRoute.DISCOVER.route) {
                    popUpTo(SmitRoute.ONBOARDING.route) { inclusive = true }
                }
            })
        }

        composable(SmitRoute.DISCOVER.route) {
            DiscoverScreen(
                onInboxClicked = { navController.navigate(SmitRoute.INBOX.route) },
                onProfileClicked = { navController.navigate(SmitRoute.MY_PROFILE.route) },
                onShopClicked = { navController.navigate(SmitRoute.SHOP.route) },
            )
        }

        composable(SmitRoute.INBOX.route) {
            InboxScreen(
                onMatchClicked = { matchId ->
                    navController.navigate(SmitRoute.proposeMeetup(matchId))
                },
                onBack = { navController.popBackStack() },
            )
        }

        composable(
            route = SmitRoute.PROPOSE_MEETUP.route,
            arguments = listOf(navArgument("matchId") { type = NavType.StringType }),
        ) { back ->
            val matchId = back.arguments?.getString("matchId").orEmpty()
            ProposeMeetupScreen(
                matchId = matchId,
                onProposed = { meetupId ->
                    navController.navigate(SmitRoute.meetupDetail(meetupId)) {
                        popUpTo(SmitRoute.PROPOSE_MEETUP.route) { inclusive = true }
                    }
                },
                onBack = { navController.popBackStack() },
            )
        }

        composable(
            route = SmitRoute.MEETUP_DETAIL.route,
            arguments = listOf(navArgument("meetupId") { type = NavType.StringType }),
        ) { back ->
            val meetupId = back.arguments?.getString("meetupId").orEmpty()
            MeetupDetailScreen(
                meetupId = meetupId,
                onChatOpen = { navController.navigate(SmitRoute.tempChat(meetupId)) },
                onBack = { navController.popBackStack() },
            )
        }

        composable(
            route = SmitRoute.TEMP_CHAT.route,
            arguments = listOf(navArgument("meetupId") { type = NavType.StringType }),
        ) { back ->
            val meetupId = back.arguments?.getString("meetupId").orEmpty()
            TempChatScreen(
                meetupId = meetupId,
                onFeedback = { targetUserId ->
                    navController.navigate(SmitRoute.feedback(meetupId, targetUserId))
                },
                onBack = { navController.popBackStack() },
            )
        }

        composable(
            route = SmitRoute.FEEDBACK.route,
            arguments = listOf(
                navArgument("meetupId") { type = NavType.StringType },
                navArgument("targetUserId") { type = NavType.StringType },
            ),
        ) { back ->
            val meetupId = back.arguments?.getString("meetupId").orEmpty()
            val targetUserId = back.arguments?.getString("targetUserId").orEmpty()
            FeedbackScreen(
                meetupId = meetupId,
                targetUserId = targetUserId,
                onDone = {
                    navController.navigate(SmitRoute.DISCOVER.route) {
                        popUpTo(0) { inclusive = true }
                    }
                },
            )
        }

        composable(SmitRoute.MY_PROFILE.route) {
            MyProfileScreen(
                onBack = { navController.popBackStack() },
                onHistory = { navController.navigate(SmitRoute.MEETUPS_HISTORY.route) },
                onShop = { navController.navigate(SmitRoute.SHOP.route) },
                onSignOut = {
                    navController.navigate(SmitRoute.LOGIN.route) {
                        popUpTo(0) { inclusive = true }
                    }
                },
            )
        }

        composable(SmitRoute.MEETUPS_HISTORY.route) {
            MeetupsHistoryScreen(onBack = { navController.popBackStack() })
        }

        composable(SmitRoute.SHOP.route) {
            ShopScreen(onBack = { navController.popBackStack() })
        }
    }
}
