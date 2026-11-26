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
