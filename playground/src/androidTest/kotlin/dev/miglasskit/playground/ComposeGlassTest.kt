package dev.miglasskit.playground

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ComposeGlassTest {
    @get:Rule
    val compose = createAndroidComposeRule<GlassDemoActivity>()

    @Test
    fun floatingComposeToolbarRespondsWithGlassAndFallback() {
        val expectNative = InstrumentationRegistry.getArguments().getString("expectNative")
        if (expectNative != null) {
            val expected = if (expectNative == "true") "Native glass applied" else "Solid fallback"
            compose.onNodeWithText(expected).assertIsDisplayed()
        }
        compose.onNodeWithText("Next").performClick()
        compose.onNodeWithText("Item 2").assertIsDisplayed()
        compose.onNodeWithText("Turn glass off").performClick()
        compose.onNodeWithText("Plain background").assertIsDisplayed()
        compose.onNodeWithText("Previous").performClick()
        compose.onNodeWithText("Item 1").assertIsDisplayed()
        compose.onNodeWithText("Turn glass on").performClick()
        if (expectNative != null) {
            val expected = if (expectNative == "true") "Native glass applied" else "Solid fallback"
            compose.onNodeWithText(expected).assertIsDisplayed()
        }
    }
}
