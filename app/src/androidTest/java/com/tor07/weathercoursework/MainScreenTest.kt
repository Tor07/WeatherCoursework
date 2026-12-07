package com.tor07.weathercoursework

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.google.android.material.materialswitch.MaterialSwitch
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainScreenTest {
    @get:Rule val activityRule = ActivityScenarioRule(MainActivity::class.java)

    @Test fun mainScreenShowsSearchCityListAndForecastSections() {
        activityRule.scenario.onActivity { activity ->
            assertNotNull(activity.findViewById(android.R.id.content))
            assertNotNull(activity.findViewById<android.view.View>(R.id.search_input))
            assertNotNull(activity.findViewById<android.view.View>(R.id.search_button))
            assertNotNull(activity.findViewById<android.view.View>(R.id.cities_container))
            assertNotNull(activity.findViewById<android.view.View>(R.id.hourly_container))
            assertNotNull(activity.findViewById<android.view.View>(R.id.daily_container))
        }
    }

    @Test fun themeControlIsAvailableAndResponds() {
        activityRule.scenario.onActivity { activity ->
            val themeSwitch = activity.findViewById<MaterialSwitch>(R.id.theme_switch)
            val initialState = themeSwitch.isChecked
            themeSwitch.performClick()
            assertNotEquals(initialState, themeSwitch.isChecked)
        }
    }
}
