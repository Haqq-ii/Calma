package com.fantasticefive.calma.navigation

import com.fantasticefive.calma.core.designsystem.CalmaRole
import com.fantasticefive.calma.core.designsystem.tabs
import java.io.File
import kotlinx.serialization.json.*
import org.junit.Assert.assertEquals
import org.junit.Test

class RouteContractTest {
    @Test fun routesMatchKit() {
        val json = Json.parseToJsonElement(File("../../docs/ANDROID_ROUTES.json").readText()).jsonObject
        val expected = json.getValue("routes").jsonArray.associate {
            it.jsonObject.getValue("route").jsonPrimitive.content to it.jsonObject.getValue("role").jsonPrimitive.content
        }
        assertEquals("splash", json.getValue("start").jsonPrimitive.content)
        assertEquals(json.getValue("routes").jsonArray.size, expected.size)
        assertEquals(expected, declared)
        val tabs = json.getValue("student_tabs").jsonArray.map { it.jsonObject }
        assertEquals(listOf("Home", "Mind", "Explore", "Space"), tabs.map { it.getValue("label").jsonPrimitive.content })
        val paths = CalmaRole.Student.tabs.map { tab ->
            when (tab.destination) {
                Route.Home -> contract<Route.Home>().first
                Route.Mind -> contract<Route.Mind>().first
                Route.Education -> contract<Route.Education>().first
                Route.Space -> contract<Route.Space>().first
                else -> error("Invalid student tab")
            }
        }
        assertEquals(tabs.map { it.getValue("route").jsonPrimitive.content }, paths)
        for (role in CalmaRole.entries) {
            val destinations = role.tabs.map { it.destination }
            assertEquals(destinations.size, destinations.distinct().size)
            for (destination in destinations) {
                val owner = when (destination) {
                    is Route.Student -> CalmaRole.Student
                    is Route.Psychologist -> CalmaRole.Psychologist
                    is Route.Admin -> CalmaRole.Admin
                    is Route.Shared -> error("Shared route in role tabs")
                }
                assertEquals(role, owner)
                assertEquals(false, destination.requiresContext())
            }
        }
    }

    private inline fun <reified T : Route> contract(): Pair<String, String> {
        val descriptor = kotlinx.serialization.serializer<T>().descriptor
        val path = buildString {
            append(descriptor.serialName)
            for (index in 0 until descriptor.elementsCount) {
                val name = descriptor.getElementName(index)
                if (descriptor.isElementOptional(index)) append("?$name={$name}") else append("/{$name}")
            }
        }
        val owner = when {
            Route.Shared::class.java.isAssignableFrom(T::class.java) -> "shared"
            Route.Student::class.java.isAssignableFrom(T::class.java) -> "student"
            Route.Psychologist::class.java.isAssignableFrom(T::class.java) -> "psychologist"
            Route.Admin::class.java.isAssignableFrom(T::class.java) -> "admin"
            else -> error("Missing route owner")
        }
        return path to owner
    }

    private val declared = mapOf(
        contract<Route.Splash>(),
        contract<Route.Onboarding>(),
        contract<Route.Login>(),
        contract<Route.Register>(),
        contract<Route.ResetPassword>(),
        contract<Route.Consent>(),
        contract<Route.Home>(),
        contract<Route.Mind>(),
        contract<Route.Space>(),
        contract<Route.DailyCheckIn>(),
        contract<Route.Progress>(),
        contract<Route.History>(),
        contract<Route.Diary>(),
        contract<Route.DiaryEdit>(),
        contract<Route.Profile>(),
        contract<Route.ProfileEdit>(),
        contract<Route.AvatarSource>(),
        contract<Route.AvatarCamera>(),
        contract<Route.AvatarPreview>(),
        contract<Route.Privacy>(),
        contract<Route.Notifications>(),
        contract<Route.ScreeningIntro>(),
        contract<Route.ScreeningForm>(),
        contract<Route.ScreeningResult>(),
        contract<Route.AssignmentList>(),
        contract<Route.Care>(),
        contract<Route.ConsultationRequest>(),
        contract<Route.CarePlan>(),
        contract<Route.LumiChat>(),
        contract<Route.LumiContext>(),
        contract<Route.Community>(),
        contract<Route.CommunityPost>(),
        contract<Route.CreatePost>(),
        contract<Route.Education>(),
        contract<Route.EducationDetail>(),
        contract<Route.Safety>(),
        contract<Route.PsychDashboard>(),
        contract<Route.PatientList>(),
        contract<Route.PatientDetail>(),
        contract<Route.ClinicalAssessment>(),
        contract<Route.RecommendationReview>(),
        contract<Route.Diagnosis>(),
        contract<Route.CarePlanEdit>(),
        contract<Route.Schedule>(),
        contract<Route.KnowledgeBase>(),
        contract<Route.KnowledgeRule>(),
        contract<Route.ProfessionalProfile>(),
        contract<Route.AdminDashboard>(),
        contract<Route.AdminUsers>(),
        contract<Route.AdminUserDetail>(),
        contract<Route.AdminManage>(),
        contract<Route.AdminVerifications>(),
        contract<Route.AdminVerificationDetail>(),
        contract<Route.AdminReports>(),
        contract<Route.AdminReportDetail>(),
        contract<Route.AdminAudit>(),
        contract<Route.AdminSettings>(),
    )
}
