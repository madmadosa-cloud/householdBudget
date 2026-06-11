package com.household.budget.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object FormatUtils {
    private val currencyFormat = NumberFormat.getNumberInstance(Locale.KOREA)
    private val dateFormat = SimpleDateFormat("M월 d일 (E)", Locale.KOREA)
    private val datePickerFormat = SimpleDateFormat("yyyy년 M월 d일", Locale.KOREA)
    private val monthFormat = SimpleDateFormat("yyyy년 M월", Locale.KOREA)

    fun formatCurrency(amount: Long): String = "${currencyFormat.format(amount)}원"

    fun parseDigits(text: String): String = text.filter { it.isDigit() }

    fun formatDigitsWithCommas(digits: String): String {
        if (digits.isEmpty()) return ""
        val number = digits.toLongOrNull() ?: return digits
        return currencyFormat.format(number)
    }

    fun formatDate(millis: Long): String = dateFormat.format(Date(millis))

    fun formatDatePicker(millis: Long): String = datePickerFormat.format(Date(millis))

    fun formatMonth(year: Int, month: Int): String {
        val cal = Calendar.getInstance().apply {
            set(year, month, 1)
        }
        return monthFormat.format(cal.time)
    }
}
