package org.plantaludum.mobileapp.core.preferences

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class AppAppearanceTest {

    @Test
    fun theStateStartsWithTheInitialValueThenFollowsTheStoredOne() = runTest {
        val preferences = FakeAppearancePreferences(Appearance.Light)
        val appearance = AppAppearance(preferences, initial = Appearance.Dark, scope = backgroundScope)
        assertEquals(Appearance.Dark, appearance.appearance.value)

        runCurrent()
        assertEquals(Appearance.Light, appearance.appearance.value)

        preferences.stored.value = Appearance.System
        runCurrent()
        assertEquals(Appearance.System, appearance.appearance.value)
    }

    @Test
    fun aChangeIsStoredAndShown() = runTest {
        val preferences = FakeAppearancePreferences()
        val appearance = AppAppearance(preferences, initial = Appearance.System, scope = backgroundScope)

        appearance.set(Appearance.Dark)
        runCurrent()

        assertEquals(Appearance.Dark, preferences.stored.value)
        assertEquals(Appearance.Dark, appearance.appearance.value)
    }

    @Test
    fun aChangeThatCannotBeStoredKeepsTheStoredValue() = runTest {
        val preferences = FakeAppearancePreferences(Appearance.Light).apply { failing = true }
        val appearance = AppAppearance(preferences, initial = Appearance.Light, scope = backgroundScope)

        appearance.set(Appearance.Dark)
        runCurrent()

        assertEquals(Appearance.Light, appearance.appearance.value)
    }

    @Test
    fun theFirstReadGivesTheStoredValue() {
        assertEquals(Appearance.Dark, FakeAppearancePreferences(Appearance.Dark).readAppearanceBlocking())
    }

    @Test
    fun theFirstReadOfAStorageThatDoesNotAnswerGivesTheAppearanceOfThePhone() {
        val silent = object : UserPreferences by FakeAppearancePreferences(Appearance.Dark) {
            override val appearance: Flow<Appearance> = MutableSharedFlow()
        }
        assertEquals(Appearance.System, silent.readAppearanceBlocking())
    }
}
