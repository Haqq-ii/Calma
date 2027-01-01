package com.fantasticefive.calma.navigation

import com.fantasticefive.calma.feature.auth.ui.demoMode
import com.fantasticefive.calma.feature.auth.ui.message
import androidx.activity.compose.BackHandler
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navigation
import androidx.navigation.toRoute
import com.fantasticefive.calma.core.designsystem.*
import com.fantasticefive.calma.feature.auth.data.Role
import com.fantasticefive.calma.feature.auth.data.Session
import com.fantasticefive.calma.feature.auth.ui.*

@Composable
fun CalmaNavHost(model: AuthViewModel) {
    val session by model.session.collectAsStateWithLifecycle()
    val studentModel: com.fantasticefive.calma.feature.student.StudentSessionModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val journal = studentModel.journalFor(session, demoMode)
    val state by model.ui.collectAsStateWithLifecycle()
    val settings by model.settings.collectAsStateWithLifecycle()
    val preferenceIssue by model.preferenceIssue.collectAsStateWithLifecycle()
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(settings.problem, preferenceIssue) {
        // Report storage failures even when the next screen is the public login.
        if (settings.problem != null || preferenceIssue != null) {
            android.widget.Toast.makeText(
                context, "Pengaturan lokal bermasalah. Periksa kembali sebelum melanjutkan.",
                android.widget.Toast.LENGTH_LONG,
            ).show()
        }
    }
    var returning by rememberSaveable { mutableStateOf(false) }
    if (session == Session.Restoring) {
        var help by rememberSaveable { mutableStateOf(false) }
        if (help) {
            BackHandler { help = false }
            SafetyScreen { help = false }
        } else {
            SplashScreen(model::restore, { help = true }, restoring = true, error = state.issue?.message, clear = { model.logout() })
        }
        return
    }
    val current = session
    LaunchedEffect(current) { if (current != Session.Guest) returning = true }
    // A new sign-in owns a fresh controller, including its saved tab stacks.
    key((current as? Session.Active)?.instance ?: current) {
        val nav = rememberNavController()
        var denied by remember { mutableStateOf(false) }
        val actions = remember(nav) { Actions(nav, model, journal) { denied = true } }
        val reduced = LocalReducedMotion.current
        val role = (current as? Session.Active)?.role
        val graph: Any = when (role) {
            null -> AuthGraph
            Role.Student -> StudentGraph
            Role.Psychologist -> PsychologistGraph
            Role.Admin -> AdminGraph
        }
        NavHost(
            navController = nav, startDestination = graph,
            enterTransition = { if (reduced) EnterTransition.None else fadeIn(tween(CalmMotion.feedback)) },
            exitTransition = { if (reduced) ExitTransition.None else fadeOut(tween(CalmMotion.feedback)) },
        ) {
            composable<Route.Safety> { SafetyScreen(actions::back) }
            when (role) {
                null -> authGraph(actions, current == Session.PendingConsent, returning)
                Role.Student -> studentGraph(actions)
                Role.Psychologist -> psychologistGraph(actions)
                Role.Admin -> adminGraph(actions)
            }
        }
        if (denied) CalmaDialog(
            "Halaman tidak tersedia", "Akses atau konteks yang diperlukan belum tersedia untuk sesi ini.",
            "Mengerti", { denied = false }, { denied = false },
        )
    }
}

internal class Actions(
    val nav: NavHostController,
    val model: AuthViewModel,
    val studentJournal: com.fantasticefive.calma.feature.student.StudentJournal?,
    private val denied: () -> Unit,
) {
    var initialMood: Mood? = null

    fun back() {
        model.clearError()
        if (nav.previousBackStackEntry != null) nav.popBackStack()
    }

    fun open(target: Route, tab: Boolean = false) {
        if (!model.session.value.permits(target) || target.requiresContext()) {
            denied()
            return
        }
        if (nav.currentDestination?.hasRoute(target::class) == true) return
        model.clearError()
        try {
            nav.navigate(target) {
                launchSingleTop = true
                if (tab) {
                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                    restoreState = true
                }
            }
        } catch (_: IllegalArgumentException) {
            denied()
        }
    }

    fun help() = open(Route.Safety)
}

private fun NavGraphBuilder.authGraph(actions: Actions, pending: Boolean, returning: Boolean) {
    val start: Route = when {
        pending -> Route.Consent
        returning -> Route.Login
        else -> Route.Splash
    }
    navigation<AuthGraph>(startDestination = start) {
        if (pending) {
            composable<Route.Consent> {
                val ui by actions.model.ui.collectAsStateWithLifecycle()
                ConsentScreen(actions.model, ui, actions::help)
            }
        } else {
            composable<Route.Splash> {
                val settings by actions.model.settings.collectAsStateWithLifecycle()
                SplashScreen({
                    actions.open(if (settings.onboardingComplete) Route.Login else Route.Onboarding)
                }, actions::help, review = if (settings.onboardingComplete) {
                    { actions.open(Route.Onboarding) }
                } else null)
            }
            composable<Route.Onboarding> {
                OnboardingScreen({ actions.open(Route.Login) }, { actions.open(Route.Register) }, actions::help, actions.model::onboardingCompleted)
            }
            form<Route.Login>(Form.Login, actions)
            form<Route.Register>(Form.Register, actions)
            if (demoMode) form<Route.ResetPassword>(Form.Reset, actions)
        }
    }
}

private inline fun <reified T : Route> NavGraphBuilder.form(form: Form, actions: Actions) {
    composable<T> {
        val ui by actions.model.ui.collectAsStateWithLifecycle()
        AuthForm(form, actions.model, ui, {
            if (actions.nav.previousBackStackEntry != null) actions.back()
            else actions.open(Route.Onboarding)
        }, { next ->
            when (next) {
                Form.Login -> {
                    actions.back()
                    actions.open(Route.Login)
                }
                Form.Register -> actions.open(Route.Register)
                Form.Reset -> actions.open(Route.ResetPassword)
            }
        }, actions::help)
    }
}

private inline fun <reified T : Route> NavGraphBuilder.page(actions: Actions, title: String) {
    composable<T> { entry ->
        val route = runCatching { entry.toRoute<T>() }.getOrNull()
        val session by actions.model.session.collectAsStateWithLifecycle()
        if (route == null || !session.permits(route) || route.requiresContext()) {
            AccessPage("Halaman tidak tersedia", actions::back, actions::help) {
                Text("Data atau izin yang diperlukan belum tersedia dalam simulasi ini.")
                TextButton(actions::back) { Text("Kembali") }
            }
        } else {
            ShellPage(route, title, actions)
        }
    }
}

private fun NavGraphBuilder.studentGraph(actions: Actions) {
    navigation<StudentGraph>(startDestination = Route.Home) {
        page<Route.Home>(actions, "Home")
        page<Route.Mind>(actions, "Mind")
        page<Route.Education>(actions, "Explore")
        page<Route.Space>(actions, "Space")
        page<Route.DailyCheckIn>(actions, "Daily Check-in")
        page<Route.Progress>(actions, "Perkembanganmu")
        page<Route.History>(actions, "Riwayat")
        page<Route.Diary>(actions, "Diary pribadi")
        page<Route.DiaryEdit>(actions, "Tulis diary")
        page<Route.Profile>(actions, "Profil")
        page<Route.ProfileEdit>(actions, "Edit profil")
        page<Route.AvatarSource>(actions, "Foto profil")
        page<Route.AvatarCamera>(actions, "Kamera")
        page<Route.AvatarPreview>(actions, "Pratinjau foto")
        page<Route.Privacy>(actions, "Privasi & izin")
        page<Route.Notifications>(actions, "Notifikasi")
        page<Route.ScreeningIntro>(actions, "Pengantar skrining")
        page<Route.ScreeningForm>(actions, "Pemeriksaan")
        page<Route.ScreeningResult>(actions, "Hasil pemeriksaan")
        page<Route.AssignmentList>(actions, "Penugasan")
        page<Route.Care>(actions, "Calma Care")
        page<Route.ConsultationRequest>(actions, "Ajukan konsultasi")
        page<Route.CarePlan>(actions, "Care Plan")
        page<Route.LumiChat>(actions, "LUMI")
        page<Route.LumiContext>(actions, "Konteks LUMI")
        page<Route.Community>(actions, "Komunitas")
        page<Route.CommunityPost>(actions, "Detail unggahan")
        page<Route.CreatePost>(actions, "Buat unggahan")
        page<Route.EducationDetail>(actions, "Detail edukasi")
    }
}

private fun NavGraphBuilder.psychologistGraph(actions: Actions) {
    navigation<PsychologistGraph>(startDestination = Route.PsychDashboard) {
        page<Route.PsychDashboard>(actions, "Dashboard")
        page<Route.PatientList>(actions, "Pasien")
        page<Route.PatientDetail>(actions, "Detail pasien")
        page<Route.ClinicalAssessment>(actions, "Asesmen")
        page<Route.RecommendationReview>(actions, "Rekomendasi")
        page<Route.Diagnosis>(actions, "Diagnosis")
        page<Route.CarePlanEdit>(actions, "Care Plan")
        page<Route.Schedule>(actions, "Jadwal")
        page<Route.KnowledgeBase>(actions, "Knowledge Base")
        page<Route.KnowledgeRule>(actions, "Detail aturan")
        page<Route.ProfessionalProfile>(actions, "Profil profesional")
    }
}

private fun NavGraphBuilder.adminGraph(actions: Actions) {
    navigation<AdminGraph>(startDestination = Route.AdminDashboard) {
        page<Route.AdminDashboard>(actions, "Ringkasan operasional")
        page<Route.AdminUsers>(actions, "Pengguna")
        page<Route.AdminUserDetail>(actions, "Detail akun")
        page<Route.AdminManage>(actions, "Kelola")
        page<Route.AdminVerifications>(actions, "Verifikasi psikolog")
        page<Route.AdminVerificationDetail>(actions, "Detail verifikasi")
        page<Route.AdminReports>(actions, "Laporan komunitas")
        page<Route.AdminReportDetail>(actions, "Detail laporan")
        page<Route.AdminAudit>(actions, "Audit aktivitas")
        page<Route.AdminSettings>(actions, "Pengaturan")
    }
}
