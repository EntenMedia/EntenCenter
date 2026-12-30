package com.example

import com.example.data.DirectLoginResolver
import com.example.data.SavedLoginData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DirectLoginResolverTest {

    private val saved = SavedLoginData(
        profileJson = """{"version":1,"appUsername":"demo","appDisplayName":"Demo","fritzUseTls":true,
            "nasConnection":{"protocol":"fritz_upnp","host":"box.test","port":"8443","username":"nasdemo","useTls":true}}""",
        vaultJson = """{"secrets":{"__saved_nas_profile__:fritz":"nas-test-secret"}}"""
    )

    @Test
    fun usesSavedNasDataSeparateFromAppLogin() {
        val target = DirectLoginResolver.resolve(saved, "http://server.test:3000", "Demo", "app-test").getOrThrow()
        assertEquals("box.test", target.host)
        assertEquals(8443, target.port)
        assertTrue(target.useTls)
        assertEquals("nasdemo", target.nasUser)
        assertEquals("nas-test-secret", target.nasPassword)
        assertEquals("Demo", target.displayName)
    }

    @Test
    fun rejectsOtherAppUser() {
        assertTrue(DirectLoginResolver.resolve(saved, "", "someoneelse", "x").isFailure)
    }

    @Test
    fun checksStoredAppPassword() {
        val data = saved.copy(bufferJson = """{"user":{"username":"demo","password":"app-test","role":"admin"}}""")
        assertTrue(DirectLoginResolver.resolve(data, "", "demo", "wrong").isFailure)
        assertEquals("admin", DirectLoginResolver.resolve(data, "", "demo", "app-test").getOrThrow().role)
    }

    @Test
    fun freshInstallUsesEnteredData() {
        val empty = SavedLoginData()
        val plain = DirectLoginResolver.resolve(empty, "", "demo", "pw-test").getOrThrow()
        assertEquals("fritz.box", plain.host)
        assertEquals(80, plain.port)
        assertEquals("demo", plain.nasUser)

        val manual = DirectLoginResolver
            .resolve(empty, "https://box.test", "demo", "app-test", "nasdemo", "nas-test")
            .getOrThrow()
        assertEquals(443, manual.port)
        assertEquals("nasdemo", manual.nasUser)
        assertEquals("nas-test", manual.nasPassword)
    }
}
