package ua.kpi.geothermal.pz06.logic

data class InspectionErrors(
    val nameError: String? = null,
    val emailError: String? = null,
    val tempError: String? = null,
    val passwordError: String? = null
) {
    val hasErrors: Boolean
        get() = listOf(nameError, emailError, tempError, passwordError).any { it != null }
}

/** Бізнес-логіка комплексної валідації форми журналу техогляду ГеоТЕС (ПЗ 6). */
object FormValidator {
    private val EXISTING_EMAILS = setOf("old@geothermal.ua", "test@kpi.ua")
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun validate(name: String, email: String, tempInput: String, password: String): InspectionErrors {
        val cleanName = name.trim()
        val cleanEmail = email.trim().lowercase()

        val nameErr = if (cleanName.length < 3) "Мінімум 3 символи" else null
        val emailErr = when {
            cleanEmail.isEmpty() -> "Поле email обов'язкове"
            !EMAIL_REGEX.matches(cleanEmail) -> "Некоректний формат email"
            cleanEmail in EXISTING_EMAILS -> "Цей email вже зареєстрований у базі"
            else -> null
        }
        val tempVal = tempInput.toDoubleOrNull()
        val tempErr = when {
            tempVal == null -> "Введіть числову температуру"
            tempVal !in 80.0..350.0 -> "Діапазон температури ГеоТЕС: 80–350 °C"
            else -> null
        }
        val passErr = when {
            password.length < 6 -> "Пароль: мінімум 6 символів"
            !password.any { it.isUpperCase() } || !password.any { it.isDigit() } ->
                "Потрібні велика літера та цифра"
            else -> null
        }
        return InspectionErrors(nameErr, emailErr, tempErr, passErr)
    }
}
