package xyz.wmmp.bandform_android.ui

/**
 * Client-side mirrors of the server rules (UserService.emailRegex, PasswordPolicy)
 * for inline feedback. The backend remains the authoritative check.
 */
object Validation {
    private val EMAIL_REGEX =
        Regex("^[a-zA-Z0-9_+&*-]+(?:\\.[a-zA-Z0-9_+&*-]+)*@(?:[a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,7}$")

    const val PASSWORD_MIN_LENGTH = 8
    const val PASSWORD_RULE =
        "At least 8 characters, including an uppercase letter, a lowercase letter, and a number."

    fun isValidEmail(email: String): Boolean = EMAIL_REGEX.matches(email)

    fun isStrongPassword(password: String): Boolean =
        password.length >= PASSWORD_MIN_LENGTH &&
            password.any { it.isUpperCase() } &&
            password.any { it.isLowerCase() } &&
            password.any { it.isDigit() }

    // Mirrors the @Size caps on the JPA entities.
    const val MAX_NAME = 50
    const val MAX_EMAIL = 254
    const val MAX_CITY = 100
    const val MAX_COUNTRY = 100
    const val MAX_USER_DESCRIPTION = 500
    const val MAX_BAND_NAME = 100
    const val MAX_BAND_DESCRIPTION = 1000
    const val MAX_POSITION_DESCRIPTION = 500
    const val MAX_MESSAGE = 1000
    const val MAX_ROLE = 100
    const val MAX_CHAT_BODY = 2000
}
