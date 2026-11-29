package com.hostelcare.util

import com.hostelcare.data.local.preferences.TokenStore
import com.hostelcare.data.remote.NetworkResult
import com.hostelcare.domain.repository.AuthRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceSecurityCheckerTest {

    private val checker = DeviceSecurityChecker()

    @Test
    fun `clean physical device produces no warnings`() {
        val cleanBuild = DeviceBuildInfo(
            tags = "release-keys",
            fingerprint = "google/panther/panther:14/AP1A.240305.019.A1:user/release-keys",
            model = "Pixel 7",
            manufacturer = "Google",
            brand = "google",
            device = "panther",
            product = "panther",
            hardware = "panther"
        )
        val status = checker.checkDevice(cleanBuild) { false }
        assertFalse(status.isRooted)
        assertFalse(status.isEmulator)
        assertFalse(status.hasRiskWarning)
        assertTrue(status.reasons.isEmpty())
    }

    @Test
    fun `device with test-keys or su binary is flagged as rooted`() {
        val buildInfo = DeviceBuildInfo(tags = "test-keys", model = "Pixel 7")
        val status = checker.checkDevice(buildInfo) { path -> path == "/system/xbin/su" }

        assertTrue(status.isRooted)
        assertFalse(status.isEmulator)
        assertTrue(status.hasRiskWarning)
        assertEquals(2, status.reasons.size)
    }

    @Test
    fun `emulator hardware and fingerprint triggers emulator warning`() {
        val emuBuild = DeviceBuildInfo(
            tags = "release-keys",
            fingerprint = "generic/sdk_gphone64_x86_64/emu64xa:14/UE1A",
            model = "sdk_gphone64_x86_64",
            hardware = "ranchu"
        )
        val status = checker.checkDevice(emuBuild) { false }

        assertFalse(status.isRooted)
        assertTrue(status.isEmulator)
        assertTrue(status.hasRiskWarning)
    }
}

class SessionTimeoutManagerTest {

    @Test
    fun `checkAndEnforceTimeout ignores expiry when user is not logged in`() = runTest {
        val tokenStore = mockk<TokenStore>(relaxed = true)
        val authRepository = mockk<AuthRepository>(relaxed = true)
        every { tokenStore.getAccessToken() } returns null

        val manager = SessionTimeoutManager(tokenStore, authRepository)
        manager.timeoutDurationMs = 1_000L
        manager.recordUserActivity(0L)

        val timedOut = manager.checkAndEnforceTimeout(nowMs = 5_000L)
        assertFalse(timedOut)
        assertFalse(manager.sessionTimedOut.value)
        coVerify(exactly = 0) { authRepository.logout() }
    }

    @Test
    fun `checkAndEnforceTimeout revokes session after inactivity limit when logged in`() = runTest {
        val tokenStore = mockk<TokenStore>(relaxed = true)
        val authRepository = mockk<AuthRepository>(relaxed = true)
        every { tokenStore.getAccessToken() } returns "jwt-access-token"
        coEvery { authRepository.logout() } returns NetworkResult.Success(Unit)

        val manager = SessionTimeoutManager(tokenStore, authRepository)
        manager.timeoutDurationMs = 15 * 60 * 1000L
        manager.recordUserActivity(1_000L)

        assertFalse(manager.checkAndEnforceTimeout(nowMs = 10 * 60 * 1000L))
        assertTrue(manager.checkAndEnforceTimeout(nowMs = 16 * 60 * 1000L))
        assertTrue(manager.sessionTimedOut.value)
        coVerify(exactly = 1) { authRepository.logout() }

        manager.consumeTimeoutNotice()
        assertFalse(manager.sessionTimedOut.value)
    }
}

class CertificatePinnerProviderTest {

    @Test
    fun `certificate pinner attaches primary and backup SHA-256 pins for pinned host`() {
        val pinner = CertificatePinnerProvider.create(
            pinnedHost = "api.hostelcare.edu",
            primaryPin = "sha256/1111111111111111111111111111111111111111111=",
            backupPin = "sha256/2222222222222222222222222222222222222222222="
        )
        val pins = pinner.findMatchingPins("api.hostelcare.edu")
        assertEquals(2, pins.size)
    }
}
