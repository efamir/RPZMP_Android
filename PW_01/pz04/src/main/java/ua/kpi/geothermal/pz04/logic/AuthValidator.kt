package ua.kpi.geothermal.pz04.logic

/** Результат валідації форми авторизації або реєстрації. */
data class ValidationOutcome(
    val isValid: Boolean,
    val errorMessage: String? = null
)

/** Дані автентифікованого оператора геотермальної електростанції. */
data class OperatorSession(
    val operatorName: String,
    val email: String,
    val stationCode: String
)

/** Чиста бізнес-логіка перевірки облікових даних оператора GeoThermal SCADA. */
object AuthValidator {
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val STATION_CODE_REGEX = Regex("^GEO-\\d{2,3}$")

    fun validateLogin(email: String, password: String): ValidationOutcome {
        val trimmedEmail = email.trim()
        if (trimmedEmail.isEmpty()) {
            return ValidationOutcome(false, "Введіть корпоративний email оператора.")
        }
        if (!EMAIL_REGEX.matches(trimmedEmail)) {
            return ValidationOutcome(false, "Невірний формат email (приклад: operator@geothermal.ua).")
        }
        if (password.length < 6) {
            return ValidationOutcome(false, "Пароль має містити щонайменше 6 символів.")
        }
        return ValidationOutcome(true)
    }

    fun validateRegistration(
        fullName: String,
        email: String,
        stationCode: String,
        password: String,
        confirmPassword: String
    ): ValidationOutcome {
        if (fullName.trim().length < 3) {
            return ValidationOutcome(false, "Вкажіть ім'я та прізвище оператора (мін. 3 символи).")
        }
        val loginCheck = validateLogin(email, password)
        if (!loginCheck.isValid) {
            return loginCheck
        }
        if (!password.any { it.isDigit() }) {
            return ValidationOutcome(false, "Пароль повинен містити хоча б одну цифру.")
        }
        if (password != confirmPassword) {
            return ValidationOutcome(false, "Пароль і підтвердження пароля не збігаються.")
        }
        if (!STATION_CODE_REGEX.matches(stationCode.trim().uppercase())) {
            return ValidationOutcome(false, "Код об'єкта має відповідати формату GEO-07.")
        }
        return ValidationOutcome(true)
    }
}
