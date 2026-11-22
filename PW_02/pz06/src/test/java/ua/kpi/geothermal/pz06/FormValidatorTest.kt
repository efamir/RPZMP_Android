package ua.kpi.geothermal.pz06

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ua.kpi.geothermal.pz06.logic.FormValidator

class FormValidatorTest {
    @Test
    fun detectsDuplicateEmailAndOutOfRangeTemp() {
        val errs = FormValidator.validate("Ivan", "old@geothermal.ua", "500", "abc")
        assertTrue(errs.hasErrors)
        assertNotNull(errs.emailError)
        assertNotNull(errs.tempError)
        assertNotNull(errs.passwordError)
    }

    @Test
    fun acceptsValidInspectionForm() {
        val errs = FormValidator.validate("Tymofii", "engineer@geothermal.ua", "215", "Geo2026")
        assertFalse(errs.hasErrors)
    }
}
