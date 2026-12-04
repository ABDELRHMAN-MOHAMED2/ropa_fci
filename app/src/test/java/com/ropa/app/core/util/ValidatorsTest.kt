package com.ropa.app.core.util

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Validation rules must return AR+EN-safe resource-backed messages
 * (the message itself is resolved at render time, never built here).
 */
class ValidatorsTest {

    // ---- Email ----

    @Test
    fun `blank email is rejected`() {
        assertThat(Validators.email("")).isNotNull()
        assertThat(Validators.email("   ")).isNotNull()
    }

    @Test
    fun `malformed email is rejected`() {
        assertThat(Validators.email("not-an-email")).isNotNull()
        assertThat(Validators.email("a@b")).isNotNull()
        assertThat(Validators.email("a@b.c")).isNotNull()
    }

    @Test
    fun `valid email passes`() {
        assertThat(Validators.email("user@ropa.com")).isNull()
        assertThat(Validators.email(" first.last+tag@sub.example.co ")).isNull()
    }

    // ---- Password ----

    @Test
    fun `short password is rejected`() {
        assertThat(Validators.password("Ab1")).isNotNull()
    }

    @Test
    fun `password shorter than eight chars is rejected even with rules`() {
        assertThat(Validators.passwordWithRules("Ab3dfg")).isNotNull()
    }

    @Test
    fun `strong password passes`() {
        assertThat(Validators.password("111222333")).isNull()
        assertThat(Validators.passwordWithRules("ropamarket1")).isNull()
    }

    @Test
    fun `password without digits fails the rules check`() {
        assertThat(Validators.passwordWithRules("onlyletters")).isNotNull()
    }

    @Test
    fun `mismatched confirmation is rejected`() {
        assertThat(Validators.passwordConfirmation("111222333", "111222334")).isNotNull()
        assertThat(Validators.passwordConfirmation("111222333", "111222333")).isNull()
    }

    // ---- OTP ----

    @Test
    fun `otp must be exactly four digits`() {
        assertThat(Validators.otp("12")).isNotNull()
        assertThat(Validators.otp("12345")).isNotNull()
        assertThat(Validators.otp("12a4")).isNotNull()
        assertThat(Validators.otp("1234")).isNull()
    }

    // ---- Name / phone ----

    @Test
    fun `blank name is rejected`() {
        assertThat(Validators.name("")).isNotNull()
        assertThat(Validators.name("Nour")).isNull()
    }

    @Test
    fun `egyptian mobile numbers are validated by prefix`() {
        assertThat(Validators.phone("01012345678")).isNull()
        assertThat(Validators.phone("01112345678")).isNull()
        assertThat(Validators.phone("01212345678")).isNull()
        assertThat(Validators.phone("01512345678")).isNull()
        assertThat(Validators.phone("01312345678")).isNotNull()
        assertThat(Validators.phone("1012345678")).isNotNull()
        assertThat(Validators.phone("")).isNotNull()
    }
}
