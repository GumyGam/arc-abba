package com.gumygam.arcabba.ui.i18n

import androidx.compose.ui.unit.LayoutDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.util.Locale
import kotlin.reflect.full.memberProperties

class StringsTest {
    private val hebrew = Regex("[\\u0590-\\u05FF]")

    @Test fun systemLanguageFollowsDevice() {
        assertEquals(He, stringsFor(AppLanguage.SYSTEM, Locale.forLanguageTag("he-IL")))
        assertEquals(He, stringsFor(AppLanguage.SYSTEM, Locale("iw", "IL")))
        assertEquals(En, stringsFor(AppLanguage.SYSTEM, Locale.US))
        assertEquals(En, stringsFor(AppLanguage.EN, Locale.forLanguageTag("he-IL")))
        assertEquals(He, stringsFor(AppLanguage.HE, Locale.US))
        assertEquals(LayoutDirection.Rtl, He.direction)
        assertEquals(LayoutDirection.Ltr, En.direction)
    }

    @Test fun hebrewPlurals() {
        assertEquals("לא בדיוק. נותר ניסיון אחד.", He.wrong(1, sizeWrong = false))
        assertEquals("לא בדיוק: גודל הרשת שגוי. נותרו 2 ניסיונות.", He.wrong(2, sizeWrong = true))
        assertEquals("נותר ניסיון אחד מתוך 3", He.triesLeft(1, 3))
        assertEquals("נותרו 2 ניסיונות מתוך 3", He.triesLeft(2, 3))
        assertEquals("רצף יומי: יום אחד 🔥", He.dailyStreak(1))
        assertEquals("רצף יומי: 5 ימים 🔥", He.dailyStreak(5))
        assertEquals("נפתרה, כוכב אחד", He.tileSolved(1))
        assertEquals("4 דוגמאות · מבחן אחד", He.puzzleSubtitle(4, 1))
        assertEquals("3 דוגמאות · 2 מבחנים", He.puzzleSubtitle(3, 2))
        assertEquals("Not quite. 1 try left.", En.wrong(1, false))
        assertEquals("2 examples · 1 test", En.puzzleSubtitle(2, 1))
    }

    @Test fun everyHebrewStringIsHebrew() {
        val skip = setOf("direction", "locale")
        for (p in Strings::class.memberProperties) {
            if (p.name in skip) continue
            when (val v = p.get(He)) {
                is String -> assertTrue("${p.name} not Hebrew: $v", hebrew.containsMatchIn(v))
                is List<*> -> v.forEach { assertTrue("${p.name}: $it", hebrew.containsMatchIn(it as String)) }
            }
        }
        for (id in listOf("w1", "w2", "w3", "w4")) {
            assertTrue(hebrew.containsMatchIn(He.worldSubtitle(id, "x")))
            assertTrue(hebrew.containsMatchIn(He.worldTitle(id, "x")))
        }
        assertEquals(10, He.colourNames.size)
    }

    @Test fun hebrewDate() {
        val d = He.dailyDate(LocalDate.of(2026, 12, 3))
        assertTrue(d, d.endsWith("3 בדצמבר") && hebrew.containsMatchIn(d.substringBefore(",")))
        assertEquals("Thursday, 3 December", En.dailyDate(LocalDate.of(2026, 12, 3)))
    }
}
