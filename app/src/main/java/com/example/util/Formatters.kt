package com.example.util

import java.security.MessageDigest
import java.security.SecureRandom
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object Formatters {
    private val copLocale: Locale = Locale.Builder().setLanguage("es").setRegion("CO").build()

    fun formatCOP(amount: Long?): String {
        if (amount == null) return "Pendiente"
        val absVal = kotlin.math.abs(amount)
        val nf = NumberFormat.getNumberInstance(copLocale).apply {
            maximumFractionDigits = 0
            minimumFractionDigits = 0
        }
        val formatted = nf.format(absVal)
        return if (amount < 0) "-$$formatted" else "$$formatted"
    }

    fun formatInt(value: Int): String {
        val nf = NumberFormat.getNumberInstance(copLocale).apply {
            maximumFractionDigits = 0
        }
        return nf.format(value)
    }

    fun shortTime(isoTimestamp: String?): String {
        if (isoTimestamp.isNullOrBlank()) return ""
        return runCatching {
            val zdt = Instant.parse(isoTimestamp).atZone(ColombiaTime.zone)
            zdt.format(DateTimeFormatter.ofPattern("HH:mm", copLocale))
        }.getOrElse {
            if (isoTimestamp.length >= 16) isoTimestamp.substring(11, 16) else isoTimestamp
        }
    }

    fun shortDateTime(isoTimestamp: String?): String {
        if (isoTimestamp.isNullOrBlank()) return ""
        return runCatching {
            val zdt = Instant.parse(isoTimestamp).atZone(ColombiaTime.zone)
            zdt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", copLocale))
        }.getOrElse { isoTimestamp.take(16).replace("T", " ") }
    }
}

object ColombiaTime {
    val zone: ZoneId = ZoneId.of("America/Bogota")

    fun today(): String = LocalDate.now(zone).toString()

    fun currentMonth(): String = today().substring(0, 7)

    fun nowTimestamp(): String = Instant.now().toString()

    fun isValidDateStr(date: String): Boolean =
        Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(date) && runCatching { LocalDate.parse(date) }.isSuccess

    fun isValidMonthStr(month: String): Boolean =
        Regex("^\\d{4}-\\d{2}$").matches(month)

    fun addDays(dateStr: String, days: Long): String =
        runCatching { LocalDate.parse(dateStr).plusDays(days).toString() }.getOrElse { today() }

    fun expiresInMinutes(minutes: Long): String =
        ZonedDateTime.now(zone).plusMinutes(minutes).toInstant().toString()

    fun isExpired(isoTimestamp: String): Boolean =
        runCatching { Instant.now().isAfter(Instant.parse(isoTimestamp)) }.getOrDefault(true)
}

object SecurityUtils {
    private const val ITERATIONS = 12_000
    private const val KEY_LENGTH = 256
    private val random = SecureRandom()

    fun hashPassword(password: String): String {
        val salt = ByteArray(16)
        random.nextBytes(salt)
        val saltHex = salt.joinToString("") { "%02x".format(it) }
        val hashHex = pbkdf2Hex(password, salt)
        return "pbkdf2$$ITERATIONS$$saltHex$$hashHex"
    }

    fun verifyPassword(password: String, stored: String): Boolean {
        val parts = stored.split("$")
        if (parts.size != 4 || parts[0] != "pbkdf2") return false
        val iterations = parts[1].toIntOrNull() ?: return false
        val salt = parts[2].chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        val expected = parts[3]
        val actual = pbkdf2Hex(password, salt, iterations)
        return MessageDigest.isEqual(expected.toByteArray(), actual.toByteArray())
    }

    private fun pbkdf2Hex(password: String, salt: ByteArray, iterations: Int = ITERATIONS): String {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, KEY_LENGTH)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val bytes = factory.generateSecret(spec).encoded
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun generateRecoveryToken(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString {
            repeat(10) {
                append(chars[random.nextInt(chars.length)])
            }
        }
    }

    fun hashToken(token: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(token.trim().uppercase().toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }
}
