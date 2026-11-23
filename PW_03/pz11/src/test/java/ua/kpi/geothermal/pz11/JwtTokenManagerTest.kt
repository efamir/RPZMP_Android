package ua.kpi.geothermal.pz11

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ua.kpi.geothermal.pz11.auth.JwtTokenManager

class JwtTokenManagerTest {
    @Test
    fun parsesValidAdminAndRejectsExpiredToken() {
        val adminJwt = JwtTokenManager.issueMockJwt("admin", "admin", expired = false)
        val (role, valid) = JwtTokenManager.parseRoleAndValid(adminJwt)
        assertEquals("admin", role)
        assertTrue(valid)

        val expiredJwt = JwtTokenManager.issueMockJwt("op", "operator", expired = true)
        val (_, expValid) = JwtTokenManager.parseRoleAndValid(expiredJwt)
        assertFalse(expValid)
    }
}
