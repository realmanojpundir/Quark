package com.manojpundir.quark.auth

import com.manojpundir.quark.BuildConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class AuthIsolationTest {
    @Test
    fun `the github build carries no sign-in code`() {
        for (name in listOf(
            "com.manojpundir.quark.auth.session.SessionManager",
            "com.manojpundir.quark.auth.store.KeystoreSessionStore",
            "com.manojpundir.quark.auth.account.YouTubeAccounts",
        )) {
            assertThrows(name, ClassNotFoundException::class.java) { Class.forName(name) }
        }
    }

    @Test
    fun `the github build is not the auth build`() {
        assertEquals("github", BuildConfig.FLAVOR)
    }
}
