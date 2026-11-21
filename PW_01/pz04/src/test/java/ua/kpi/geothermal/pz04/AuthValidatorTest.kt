package ua.kpi.geothermal.pz04

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ua.kpi.geothermal.pz04.logic.AuthValidator

class AuthValidatorTest {
    @Test
    fun loginFailsOnEmptyEmailAndShortPassword() {
        assertFalse(AuthValidator.validateLogin("", "123456").isValid)
        assertFalse(AuthValidator.validateLogin("bad-email", "123456").isValid)
        assertFalse(AuthValidator.validateLogin("operator@geothermal.ua", "123").isValid)
        assertTrue(AuthValidator.validateLogin("operator@geothermal.ua", "Geo2026!").isValid)
    }

    @Test
    fun registrationValidatesStationCodeAndPasswordMatch() {
        assertFalse(
            AuthValidator.validateRegistration(
                fullName = "Tymofii",
                email = "operator@geothermal.ua",
                stationCode = "BAD",
                password = "Geo2026!",
                confirmPassword = "Geo2026!"
            ).isValid
        )
        assertFalse(
            AuthValidator.validateRegistration(
                fullName = "Tymofii",
                email = "operator@geothermal.ua",
                stationCode = "GEO-07",
                password = "Geo2026!",
                confirmPassword = "Other2026!"
            ).isValid
        )
        assertTrue(
            AuthValidator.validateRegistration(
                fullName = "Tymofii Kozinchenko",
                email = "operator@geothermal.ua",
                stationCode = "GEO-07",
                password = "Geo2026!",
                confirmPassword = "Geo2026!"
            ).isValid
        )
    }
}
