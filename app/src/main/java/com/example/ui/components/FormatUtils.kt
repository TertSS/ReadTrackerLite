package com.example.ui.components

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

private val spaceGroupingSymbols = DecimalFormatSymbols(Locale.US).apply {
    groupingSeparator = ' '
}

private val numberFormatter = DecimalFormat("#,###", spaceGroupingSymbols)

fun fmtNum(value: Int): String = numberFormatter.format(value)

fun fmtVolumeNum(value: Double): String {
    val asLong = value.toLong()
    return if (value == asLong.toDouble()) asLong.toString() else value.toString()
}

fun plural(count: Int, one: String, few: String, many: String): String {
    val absCount = kotlin.math.abs(count)
    val mod100 = absCount % 100
    val mod10 = absCount % 10
    return when {
        mod100 in 11..14 -> many
        mod10 == 1 -> one
        mod10 in 2..4 -> few
        else -> many
    }
}
