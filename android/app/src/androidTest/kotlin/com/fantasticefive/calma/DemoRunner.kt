package com.fantasticefive.calma

import android.app.Application
import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.AndroidJUnitRunner
import com.fantasticefive.calma.feature.auth.data.AndroidDemoStore
import com.fantasticefive.calma.feature.auth.data.DemoSnapshot
import com.fantasticefive.calma.feature.auth.data.DemoStore
import com.fantasticefive.calma.feature.auth.data.EncryptedFile
import org.junit.rules.ExternalResource
import com.fantasticefive.calma.core.preferences.PreferenceProvider
import kotlinx.coroutines.runBlocking

class DemoRunner : AndroidJUnitRunner() {
    override fun newApplication(cl: ClassLoader?, name: String?, context: Context?): Application {
        check(BuildConfig.CALMA_MODE == "demo")
        return super.newApplication(cl, DemoApplication::class.java.name, context)
    }
}

// Exercise the real encrypted store without reading or overwriting the normal demo session.
internal class DemoApplication : Application(), DemoStore {
    private val store by lazy {
        AndroidDemoStore(EncryptedFile(this, "instrumentation-demo-v1", "calma-instrumentation-demo-v1"))
    }

    override fun read() = store.read()
    override fun write(snapshot: DemoSnapshot) = store.write(snapshot)
}

/** Outer rule. Seed the private fixture before ActivityScenario starts restore(). */
class DemoSessionRule(private val signedIn: Boolean = false) : ExternalResource() {
    override fun before() {
        check(BuildConfig.CALMA_MODE == "demo")
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext
        check(app is DemoApplication)
        runBlocking {
            val prefs = PreferenceProvider.get(app)
            check(prefs.setReducedMotion(false) == null)
            check(prefs.setOnboardingCompleted(false) == null)
        }
        val user = "mahasiswa@example.test"
        app.write(
            if (signedIn) DemoSnapshot(
                accepted = setOf(user), current = user, instance = "fixture-session",
            ) else DemoSnapshot()
        )
    }
}
