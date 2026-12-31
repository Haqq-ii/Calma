package com.fantasticefive.calma.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DesignSystemTest {
    @Test
    fun colorsMatchDevelopmentKit() {
        val tokens = File("../../assets/design-tokens.json").readText()
        val palette = with(Ocean) {
            mapOf(
                "primary" to primary,
                "ink" to ink,
                "mist" to mist,
                "surface" to surface,
                "soft" to soft,
                "breeze" to breeze,
                "cream" to cream,
                "border" to border,
                "danger" to danger,
                "green" to green,
                "cardPrimary" to cardPrimary,
                "cardSecondary" to cardSecondary,
                "cardBorder" to cardBorder,
                "mood1" to mood1,
                "mood2" to mood2,
                "mood3" to mood3,
                "mood4" to mood4,
                "mood5" to mood5,
            )
        }
        palette.forEach { (key, color) ->
            val hex = "#%06X".format(color.toArgb() and 0xffffff)
            val rule = Regex("\"$key\"\\s*:\\s*\"$hex\"", RegexOption.IGNORE_CASE)
            assertTrue("Token $key must match $hex", rule.containsMatchIn(tokens))
        }
        assertTrue(Space.touch.value >= 48f)
    }

    @Test
    fun bodyAndFeedbackReachNormalTextContrast() {
        fun check(foreground: Color, background: Color) {
            val a = foreground.luminance()
            val b = background.luminance()
            val ratio = (maxOf(a, b) + .05f) / (minOf(a, b) + .05f)
            assertTrue("$foreground / $background contrast $ratio", ratio >= 4.5f)
        }
        with(Ocean) {
            listOf(surface, soft, cardPrimary, cardSecondary, workspace, selected).forEach { check(ink, it) }
            listOf(surface, soft, cardPrimary, cardSecondary, workspace).forEach { check(muted, it) }
            check(ink, mist)
            check(surface, primary)
            check(primary, soft)
            check(adminText, cardPrimary)
            FeedbackTone.entries.forEach { check(it.text, it.fill) }
        }
    }

    @Test
    fun noLineAcrossMissingDays() {
        val days = listOf(Mood.Low, Mood.Good, null, Mood.Neutral, Mood.Good)
            .mapIndexed { index, mood -> MoodDay(index.toString(), mood) }
        assertEquals(setOf(1, 4), days.connectedDays())
        assertTrue(days.take(1).connectedDays().isEmpty())
        assertTrue(emptyList<MoodDay>().connectedDays().isEmpty())
    }

    @Test
    fun capsuleItemsMatchThreeRoles() {
        assertEquals(listOf(CapsuleItem.Home, CapsuleItem.Mind, CapsuleItem.Explore, CapsuleItem.SpaceTab), CalmaRole.Student.tabs)
        assertEquals(listOf(CapsuleItem.Dashboard, CapsuleItem.Patients, CapsuleItem.Schedule), CalmaRole.Psychologist.tabs)
        assertEquals(listOf(CapsuleItem.AdminHome, CapsuleItem.Users, CapsuleItem.Manage), CalmaRole.Admin.tabs)
        assertEquals((1..5).toList(), Mood.entries.map { it.level })
        assertEquals(12, LumiExpression.entries.size)
    }
}
