package com.igold.app.data

/**
 * 版本号规则：十二进制（duodecimal）
 * - 每位取值范围 0 ~ 11
 * - 满 12 时向前一位进 1
 * - 10 显示为 A，11 显示为 B
 *
 * 1.0.0 的十进制约值 = 1*144 + 0*12 + 0 = 144，用作 Android versionCode。
 */
data class DuoVersion(val major: Int, val minor: Int, val patch: Int) {

    fun next(): DuoVersion {
        var p = patch + 1
        var m = minor
        var j = major
        if (p == 12) {
            p = 0
            m += 1
            if (m == 12) {
                m = 0
                j += 1
            }
        }
        return DuoVersion(j, m, p)
    }

    fun display(): String = "${major}.${digit(minor)}.${digit(patch)}"

    /** 十二进制转十进制，用于 Android versionCode */
    fun toDecimal(): Int = major * 144 + minor * 12 + patch

    val codeName: String get() = "versionCode ${toDecimal()}"

    companion object {
        fun digit(v: Int): String = when (v) {
            in 0..9 -> v.toString()
            10 -> "A"
            11 -> "B"
            else -> v.toString()
        }
    }
}