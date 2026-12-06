package com.mhmdwaelanwr.keyviora

/** Settings advice only: no model allowlist or private manufacturer intents. */
internal object DeviceProfile {
    enum class Family { COLOR_OS, REALME, HONOR, ANDROID }

    fun family(manufacturer: String, brand: String): Family {
        val names = listOf(manufacturer, brand)
        return when {
            names.any { it.equals("realme", ignoreCase = true) } -> Family.REALME
            names.any { it.equals("oppo", ignoreCase = true) } -> Family.COLOR_OS
            names.any { it.equals("honor", ignoreCase = true) || it.equals("huawei", ignoreCase = true) } -> Family.HONOR
            else -> Family.ANDROID
        }
    }

    fun batteryAdvice(family: Family): String = when (family) {
        Family.COLOR_OS -> "ColorOS: in App info → Battery usage, allow background activity if available. If the service keeps stopping, check Auto launch in app management. Names vary by ColorOS version."
        Family.REALME -> "realme UI: in App info or Battery settings, allow background activity for KEYVIORA if available. On C21Y, check battery optimization; some editions do not offer Auto launch."
        Family.HONOR -> "In App launch or Battery settings, allow KEYVIORA to run in the background if the service keeps stopping."
        Family.ANDROID -> "If controls disappear, check battery optimization for KEYVIORA and re-enable its Accessibility service."
    }
}
