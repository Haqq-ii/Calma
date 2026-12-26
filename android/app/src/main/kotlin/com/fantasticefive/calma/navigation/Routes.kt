package com.fantasticefive.calma.navigation

import com.fantasticefive.calma.feature.auth.data.Role
import com.fantasticefive.calma.feature.auth.data.Session
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable internal object AuthGraph
@Serializable internal object StudentGraph
@Serializable internal object PsychologistGraph
@Serializable internal object AdminGraph

// Reserved contract values only. No instrument can be opened in this phase.
@Serializable internal enum class InstrumentCode { SRQ20, PHQ9, GAD7, PSS10, ISI }

internal sealed interface Route {
    sealed interface Shared : Route
    sealed interface Student : Route
    sealed interface Psychologist : Route
    sealed interface Admin : Route

    @Serializable @SerialName("splash")
    data object Splash : Shared

    @Serializable @SerialName("welcome")
    data object Onboarding : Shared

    @Serializable @SerialName("login")
    data object Login : Shared

    @Serializable @SerialName("register")
    data object Register : Shared

    @Serializable @SerialName("reset-password")
    data object ResetPassword : Shared

    @Serializable @SerialName("consent")
    data object Consent : Shared

    @Serializable @SerialName("student/home")
    data object Home : Student

    @Serializable @SerialName("student/mind")
    data object Mind : Student

    @Serializable @SerialName("student/space")
    data object Space : Student

    @Serializable @SerialName("student/checkin")
    data object DailyCheckIn : Student

    @Serializable @SerialName("student/progress")
    data object Progress : Student

    @Serializable @SerialName("student/history")
    data object History : Student

    @Serializable @SerialName("student/diary")
    data object Diary : Student

    @Serializable @SerialName("student/diary/edit")
    data class DiaryEdit(val entryId: String? = null) : Student

    @Serializable @SerialName("student/profile")
    data object Profile : Student

    @Serializable @SerialName("student/profile/edit")
    data object ProfileEdit : Student

    @Serializable @SerialName("student/profile/avatar")
    data object AvatarSource : Student

    @Serializable @SerialName("student/profile/avatar/camera")
    data object AvatarCamera : Student

    @Serializable @SerialName("student/profile/avatar/preview")
    data object AvatarPreview : Student

    @Serializable @SerialName("student/privacy")
    data object Privacy : Student

    @Serializable @SerialName("student/notifications")
    data object Notifications : Student

    @Serializable @SerialName("student/screening/intro")
    data class ScreeningIntro(val instrumentCode: InstrumentCode) : Student

    @Serializable @SerialName("screen/assessment")
    data class ScreeningForm(val assessmentId: String) : Student

    @Serializable @SerialName("student/result")
    data class ScreeningResult(val assessmentId: String) : Student

    @Serializable @SerialName("student/assignments")
    data object AssignmentList : Student

    @Serializable @SerialName("student/care")
    data object Care : Student

    @Serializable @SerialName("student/care/request")
    data object ConsultationRequest : Student

    @Serializable @SerialName("student/care/plan")
    data class CarePlan(val caseId: String) : Student

    @Serializable @SerialName("student/lumi")
    data object LumiChat : Student

    @Serializable @SerialName("student/lumi/context")
    data object LumiContext : Student

    @Serializable @SerialName("student/community")
    data object Community : Student

    @Serializable @SerialName("student/community/post")
    data class CommunityPost(val postId: String) : Student

    @Serializable @SerialName("student/community/create")
    data object CreatePost : Student

    @Serializable @SerialName("student/education")
    data object Education : Student

    @Serializable @SerialName("student/education")
    data class EducationDetail(val contentId: String) : Student

    @Serializable @SerialName("safety")
    data object Safety : Shared

    @Serializable @SerialName("psych/dashboard")
    data object PsychDashboard : Psychologist

    @Serializable @SerialName("psych/patients")
    data object PatientList : Psychologist

    @Serializable @SerialName("psych/patients")
    data class PatientDetail(val caseId: String) : Psychologist

    @Serializable @SerialName("psych/assessment")
    data class ClinicalAssessment(val caseId: String) : Psychologist

    @Serializable @SerialName("psych/recommendations")
    data class RecommendationReview(val caseId: String) : Psychologist

    @Serializable @SerialName("psych/diagnoses")
    data class Diagnosis(val caseId: String) : Psychologist

    @Serializable @SerialName("psych/care-plan")
    data class CarePlanEdit(val caseId: String) : Psychologist

    @Serializable @SerialName("psych/schedule")
    data object Schedule : Psychologist

    @Serializable @SerialName("psych/knowledge")
    data object KnowledgeBase : Psychologist

    @Serializable @SerialName("psych/knowledge")
    data class KnowledgeRule(val ruleId: String) : Psychologist

    @Serializable @SerialName("psych/profile")
    data object ProfessionalProfile : Psychologist

    @Serializable @SerialName("admin/dashboard")
    data object AdminDashboard : Admin

    @Serializable @SerialName("admin/users")
    data object AdminUsers : Admin

    @Serializable @SerialName("admin/users")
    data class AdminUserDetail(val userId: String) : Admin

    @Serializable @SerialName("admin/manage")
    data object AdminManage : Admin

    @Serializable @SerialName("admin/verifications")
    data object AdminVerifications : Admin

    @Serializable @SerialName("admin/verifications")
    data class AdminVerificationDetail(val verificationId: String) : Admin

    @Serializable @SerialName("admin/reports")
    data object AdminReports : Admin

    @Serializable @SerialName("admin/reports")
    data class AdminReportDetail(val reportId: String) : Admin

    @Serializable @SerialName("admin/audit")
    data object AdminAudit : Admin

    @Serializable @SerialName("admin/settings")
    data object AdminSettings : Admin
}

internal fun Session.permits(route: Route): Boolean = when (route) {
    Route.Safety -> true
    Route.Consent -> this == Session.PendingConsent
    is Route.Shared -> this == Session.Guest
    is Route.Student -> this is Session.Active && role == Role.Student
    is Route.Psychologist -> this is Session.Active && role == Role.Psychologist
    is Route.Admin -> this is Session.Active && role == Role.Admin
}

// Parameterized records require authorized data. No IDs or clinical records are issued by the demo.
internal fun Route.requiresContext(): Boolean = when (this) {
    is Route.DiaryEdit -> entryId != null
    is Route.ScreeningIntro, is Route.ScreeningForm, is Route.ScreeningResult,
    is Route.CarePlan, is Route.CommunityPost, is Route.EducationDetail, is Route.PatientDetail,
    is Route.ClinicalAssessment, is Route.RecommendationReview, is Route.Diagnosis, is Route.CarePlanEdit,
    is Route.KnowledgeRule, is Route.AdminUserDetail, is Route.AdminVerificationDetail,
    is Route.AdminReportDetail, Route.AvatarPreview, Route.AdminReports -> true
    else -> false
}
