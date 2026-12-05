package com.mhmdwaelanwr.keyviora

/** Single source of truth for quick controls and user-configurable shortcuts. */
internal data class TouchAction(
    val key: String,
    val label: String,
    val glyph: String,
    val shortLabel: String
)

internal object TouchActionCatalog {
    val actions: List<TouchAction> = listOf(
        TouchAction("MENU", "فتح القائمة", "☷", "Menu"),
        TouchAction("LOCK", "قفل الشاشة", "⏣", "Lock"),
        TouchAction("POWER", "قائمة الباور", "⏻", "Power"),
        TouchAction("SCREENSHOT", "لقطة شاشة", "▣", "Screenshot"),
        TouchAction("VOLUME_UP", "رفع الصوت", "＋", "Vol up"),
        TouchAction("VOLUME_DOWN", "خفض الصوت", "−", "Vol down"),
        TouchAction("HOME", "الرئيسية", "⌂", "Home"),
        TouchAction("BACK", "رجوع", "↶", "Back"),
        TouchAction("RECENTS", "التطبيقات الأخيرة", "▤", "Recent"),
        TouchAction("NOTIFICATIONS", "الإشعارات", "♧", "Notices"),
        TouchAction("QUICK_SETTINGS", "الإعدادات السريعة", "☷", "Quick panel"),
        TouchAction("FLASHLIGHT", "الكشاف", "☼", "Torch"),
        TouchAction("WIFI", "إعدادات Wi-Fi", "◉", "Wi-Fi"),
        TouchAction("BLUETOOTH", "إعدادات Bluetooth", "ᛒ", "Bluetooth"),
        TouchAction("DISPLAY", "إعدادات الشاشة", "◐", "Display"),
        TouchAction("SOUND", "إعدادات الصوت", "♫", "Sound"),
        TouchAction("APP", "فتح KEYVIORA", "⚙", "App"),
        TouchAction("SCREENSHOT_DELAYED", "تصوير بعد 3 ثوانٍ", "◷", "Screenshot 3s"),
        TouchAction("MUTE", "كتم صوت الوسائط", "♫", "Mute"),
        TouchAction("MEDIA_PLAY_PAUSE", "تشغيل أو إيقاف الوسائط", "▶", "Play/pause"),
        TouchAction("MEDIA_NEXT", "المقطع التالي", "»", "Next"),
        TouchAction("MEDIA_PREVIOUS", "المقطع السابق", "«", "Previous"),
        TouchAction("FAVORITE_APP", "فتح التطبيق المفضل", "★", "Favorite app"),
        TouchAction("SPLIT_SCREEN", "تقسيم الشاشة", "▥", "Split screen"),
        TouchAction("HIDE", "إخفاء الزر", "✕", "Hide"),
        TouchAction("NONE", "بدون إجراء", "○", "None")
    )

    private val byKey = actions.associateBy { it.key }

    fun resolve(saved: String?, fallback: String): TouchAction =
        byKey[saved] ?: byKey[fallback] ?: requireNotNull(byKey["MENU"])
}
