package com.hostelcare.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidatorsTest {

    @Test
    fun `validateCollegeEmail accepts valid college domain emails`() {
        assertTrue(Validators.validateCollegeEmail("student@college.edu").isValid)
        assertTrue(Validators.validateCollegeEmail("john.doe@college.edu").isValid)
        assertTrue(Validators.validateCollegeEmail("warden1@college.edu").isValid)
    }

    @Test
    fun `validateCollegeEmail rejects non-college emails`() {
        val gmailResult = Validators.validateCollegeEmail("student@gmail.com")
        assertFalse(gmailResult.isValid)
        assertTrue(gmailResult.errorMessage?.contains("@college.edu") == true)

        val yahooResult = Validators.validateCollegeEmail("warden@yahoo.com")
        assertFalse(yahooResult.isValid)
    }

    @Test
    fun `validateCollegeEmail rejects blank or malformed emails`() {
        assertFalse(Validators.validateCollegeEmail("").isValid)
        assertFalse(Validators.validateCollegeEmail("not-an-email").isValid)
        assertFalse(Validators.validateCollegeEmail("student@").isValid)
    }

    @Test
    fun `validatePassword accepts strong passwords`() {
        assertTrue(Validators.validatePassword("Password123!").isValid)
        assertTrue(Validators.validatePassword("College@2026").isValid)
        assertTrue(Validators.validatePassword("SecurePass99").isValid)
    }

    @Test
    fun `validatePassword rejects weak passwords`() {
        assertFalse(Validators.validatePassword("short1!").isValid) // < 8 chars
        assertFalse(Validators.validatePassword("alllowercase123").isValid) // no upper
        assertFalse(Validators.validatePassword("ALLUPPERCASE123").isValid) // no lower
        assertFalse(Validators.validatePassword("NoDigitsOrSpecial").isValid) // no digit or special
    }

    @Test
    fun `validateConfirmPassword checks match`() {
        assertTrue(Validators.validateConfirmPassword("Password123!", "Password123!").isValid)
        assertFalse(Validators.validateConfirmPassword("Password123!", "DifferentPass").isValid)
    }

    @Test
    fun `validateOtp requires exactly 6 numeric digits`() {
        assertTrue(Validators.validateOtp("123456").isValid)
        assertTrue(Validators.validateOtp("000000").isValid)
        assertFalse(Validators.validateOtp("12345").isValid) // 5 digits
        assertFalse(Validators.validateOtp("1234567").isValid) // 7 digits
        assertFalse(Validators.validateOtp("12345a").isValid) // non-digit
        assertFalse(Validators.validateOtp("").isValid)
    }

    @Test
    fun `validateName checks non-blank and min length`() {
        assertTrue(Validators.validateName("John Doe").isValid)
        assertTrue(Validators.validateName("Al").isValid)
        assertFalse(Validators.validateName("").isValid)
        assertFalse(Validators.validateName("A").isValid)
    }
}
