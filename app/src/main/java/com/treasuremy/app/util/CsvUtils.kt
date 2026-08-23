package com.treasuremy.app.util

fun csvEscape(value: String?): String {
    if (value == null) return ""
    val escaped = value.replace("\"", "\"\"")
    return "\"$escaped\""
}
