package com.hostelcare.util

data class ValidationResult(
    val isValid: Boolean,
    val errorMessage: String? = null
)

object Validators {

    private const val REQUIRED_EMAIL_DOMAIN = "@college.edu"
    private val EMAIL_REGEX = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,6}$".toRegex()
    private val OTP_REGEX = "^[0-9]{6}$".toRegex()

    fun validateCollegeEmail(email: String): ValidationResult {
        val trimmed = email.trim()
        if (trimmed.isBlank()) {
            return ValidationResult(isValid = false, errorMessage = "Email is required")
        }
        if (!EMAIL_REGEX.matches(trimmed)) {
            return ValidationResult(isValid = false, errorMessage = "Enter a valid email address")
        }
        if (!trimmed.endsWith(REQUIRED_EMAIL_DOMAIN, ignoreCase = true)) {
            return ValidationResult(
                isValid = false,
                errorMessage = "Must be your college email ending with $REQUIRED_EMAIL_DOMAIN"
            )
        }
        return ValidationResult(isValid = true)
    }

    fun validatePassword(password: String): ValidationResult {
        if (password.isBlank()) {
            return ValidationResult(isValid = false, errorMessage = "Password is required")
        }
        if (password.length < 8) {
            return ValidationResult(isValid = false, errorMessage = "Password must be at least 8 characters")
        }
        val hasUpper = password.any { it.isUpperCase() }
        val hasLower = password.any { it.isLowerCase() }
        val hasDigitOrSpecial = password.any { it.isDigit() || !it.isLetterOrDigit() }

        if (!hasUpper || !hasLower || !hasDigitOrSpecial) {
            return ValidationResult(
                isValid = false,
                errorMessage = "Must contain uppercase, lowercase, and a number or symbol"
            )
        }
        return ValidationResult(isValid = true)
    }

    fun validateConfirmPassword(password: String, confirm: String): ValidationResult {
        if (confirm.isBlank()) {
            return ValidationResult(isValid = false, errorMessage = "Please confirm your password")
        }
        if (password != confirm) {
            return ValidationResult(isValid = false, errorMessage = "Passwords do not match")
        }
        return ValidationResult(isValid = true)
    }

    fun validateOtp(otp: String): ValidationResult {
        val trimmed = otp.trim()
        if (trimmed.isBlank()) {
            return ValidationResult(isValid = false, errorMessage = "OTP is required")
        }
        if (!OTP_REGEX.matches(trimmed)) {
            return ValidationResult(isValid = false, errorMessage = "OTP must be exactly 6 digits")
        }
        return ValidationResult(isValid = true)
    }

    fun validateName(name: String): ValidationResult {
        val trimmed = name.trim()
        if (trimmed.isBlank()) {
            return ValidationResult(isValid = false, errorMessage = "Full name is required")
        }
        if (trimmed.length < 2) {
            return ValidationResult(isValid = false, errorMessage = "Name must be at least 2 characters")
        }
        return ValidationResult(isValid = true)
    }
}
