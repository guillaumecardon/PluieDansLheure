package com.nautilus.pluiedansheure

import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.Assert.*
import org.json.JSONObject
import android.util.Base64
import java.nio.charset.StandardCharsets

@RunWith(AndroidJUnit4::class)
class RainRepositoryTest {

    @Test
    fun testGenerateJwtTokenStructureAndPersistence() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext

        // Generate token twice to test jti persistence
        val token1 = RainRepository.generateJwtToken(appContext)
        val token2 = RainRepository.generateJwtToken(appContext)

        assertNotNull(token1)
        assertNotNull(token2)
        assertTrue(token1.isNotEmpty())
        assertTrue(token2.isNotEmpty())

        // Split JWT parts: header.payload.signature
        val parts1 = token1.split(".")
        assertEquals(3, parts1.size)

        val parts2 = token2.split(".")
        assertEquals(3, parts2.size)

        // Decode header
        val headerJson = String(Base64.decode(parts1[0], Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP), StandardCharsets.UTF_8)
        val headerObj = JSONObject(headerJson)
        assertEquals("HS256", headerObj.getString("alg"))
        assertEquals("JWT", headerObj.getString("typ"))

        // Decode payload
        val payloadJson1 = String(Base64.decode(parts1[1], Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP), StandardCharsets.UTF_8)
        val payloadObj1 = JSONObject(payloadJson1)

        val payloadJson2 = String(Base64.decode(parts2[1], Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP), StandardCharsets.UTF_8)
        val payloadObj2 = JSONObject(payloadJson2)

        // Verify jti persistence (should be identical across calls)
        val jti1 = payloadObj1.getString("jti")
        val jti2 = payloadObj2.getString("jti")
        assertEquals(jti1, jti2)
        assertTrue(jti1.isNotEmpty())

        // Verify iat and exp
        val iat = payloadObj1.getLong("iat")
        val exp = payloadObj1.getLong("exp")
        assertTrue(iat > 0)
        assertTrue(exp > iat)

        // Exp should be roughly 1 week (7 days) after iat
        val diff = exp - iat
        val oneWeekSeconds = 7L * 24 * 60 * 60
        assertEquals(oneWeekSeconds, diff)
    }
}
