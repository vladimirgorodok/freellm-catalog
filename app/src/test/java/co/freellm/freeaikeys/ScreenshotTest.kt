package co.freellm.freeaikeys

import android.app.Application
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import co.freellm.freeaikeys.ui.screens.AboutScreen
import co.freellm.freeaikeys.ui.screens.KeysScreen
import co.freellm.freeaikeys.ui.screens.LimitsScreen
import co.freellm.freeaikeys.ui.screens.ModelDetailScreen
import co.freellm.freeaikeys.ui.screens.ModelsScreen
import co.freellm.freeaikeys.ui.screens.MoreScreen
import co.freellm.freeaikeys.ui.screens.ProviderDetailScreen
import co.freellm.freeaikeys.ui.screens.ProvidersScreen
import co.freellm.freeaikeys.ui.screens.SettingsScreen
import co.freellm.freeaikeys.ui.screens.TransferScreen
import co.freellm.freeaikeys.ui.theme.FreeAIKeysTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders the real Compose screens on the JVM (Robolectric native graphics) and
 * writes PNGs used in the README. Run with:
 *   ./gradlew :app:recordRoborazziDebug
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class ScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val app: Application = ApplicationProvider.getApplicationContext()
    private val vm = AppViewModel(app)

    private fun shoot(name: String, content: @Composable () -> Unit) {
        compose.setContent {
            FreeAIKeysTheme(themeMode = "light") {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    content()
                }
            }
        }
        compose.onRoot().captureRoboImage("build/screenshots/$name.png")
    }

    @Test
    fun providers() = shoot("01-providers") {
        ProvidersScreen(vm, onOpenProvider = {})
    }

    @Test
    fun providerDetail() = shoot("02-provider") {
        ProviderDetailScreen(
            vm, "groq",
            onBack = {}, onOpenModel = { _, _ -> }, onOpenLimits = {},
        )
    }

    @Test
    fun models() = shoot("03-models") {
        ModelsScreen(vm, onOpenModel = { _, _ -> }, onOpenProvider = {})
    }

    @Test
    fun modelDetail() = shoot("04-model") {
        ModelDetailScreen(
            vm, "google", "gemini-3.5-flash",
            onBack = {}, onOpenProvider = {},
        )
    }

    @Test
    fun keys() = shoot("05-keys") {
        KeysScreen(vm, onOpenProvider = {})
    }

    @Test
    fun transfer() = shoot("06-transfer") {
        TransferScreen(vm)
    }

    @Test
    fun limits() = shoot("07-limits") {
        LimitsScreen(vm, onBack = {})
    }

    @Test
    fun more() = shoot("08-more") {
        MoreScreen(vm, onOpenLimits = {}, onOpenAbout = {}, onOpenSettings = {})
    }

    @Test
    fun settings() = shoot("09-settings") {
        SettingsScreen(vm, onBack = {})
    }

    @Test
    fun about() = shoot("10-about") {
        AboutScreen(vm, onBack = {})
    }
}
