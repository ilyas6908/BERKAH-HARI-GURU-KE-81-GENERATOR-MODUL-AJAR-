package com.example.ui.theme

import android.graphics.Color as AndroidColor

enum class AppLanguage(val code: String, val label: String, val isRtl: Boolean = false) {
    ID("id", "Bahasa Indonesia", false),
    EN("en", "English", false),
    AR("ar", "العربية", true);

    companion object {
        fun fromCode(raw: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: ID
    }
}

object AppStrings {
    fun navHome(lang: AppLanguage) = when (lang) {
        AppLanguage.ID -> "Beranda"
        AppLanguage.EN -> "Home"
        AppLanguage.AR -> "الرئيسية"
    }

    fun navStudioAi(lang: AppLanguage) = when (lang) {
        AppLanguage.ID -> "Studio AI"
        AppLanguage.EN -> "AI Studio"
        AppLanguage.AR -> "استوديو"
    }

    fun navLessonPlan(lang: AppLanguage) = when (lang) {
        AppLanguage.ID -> "RPP+"
        AppLanguage.EN -> "Lesson"
        AppLanguage.AR -> "تحضير"
    }

    fun navCollection(lang: AppLanguage) = when (lang) {
        AppLanguage.ID -> "Koleksi"
        AppLanguage.EN -> "Library"
        AppLanguage.AR -> "مكتبة"
    }

    fun navBackup(lang: AppLanguage) = when (lang) {
        AppLanguage.ID -> "Backup"
        AppLanguage.EN -> "Backup"
        AppLanguage.AR -> "نسخ"
    }

    fun themeCardTitle(lang: AppLanguage) = when (lang) {
        AppLanguage.ID -> "Tema Warna Aksen & Bahasa"
        AppLanguage.EN -> "School Accent Theme & Language"
        AppLanguage.AR -> "ألوان المدرسة واللغة"
    }

    fun dataHealthTitle(lang: AppLanguage) = when (lang) {
        AppLanguage.ID -> "Dasbor Kesehatan Data & Deteksi Duplikat"
        AppLanguage.EN -> "Data Health & Duplicate Checker"
        AppLanguage.AR -> "فحص صحة البيانات والتكرار"
    }

    fun exportHealthPdf(lang: AppLanguage) = when (lang) {
        AppLanguage.ID -> "Cetak Laporan Kesehatan Data (PDF)"
        AppLanguage.EN -> "Export Data Health Report (PDF)"
        AppLanguage.AR -> "تصدير تقرير صحة البيانات PDF"
    }

    fun releaseChecklistTitle(lang: AppLanguage) = when (lang) {
        AppLanguage.ID -> "KESIAPAN RILIS APK / PLAY STORE"
        AppLanguage.EN -> "APK / PLAY STORE RELEASE CHECKLIST"
        AppLanguage.AR -> "جاهزية إطلاق التطبيق"
    }

    fun monthlyReportPdf(lang: AppLanguage) = when (lang) {
        AppLanguage.ID -> "Cetak Laporan Bulanan Pimpinan (PDF)"
        AppLanguage.EN -> "Export Executive Monthly Report (PDF)"
        AppLanguage.AR -> "التقرير الشهري للإدارة PDF"
    }

    fun roleTitle(role: String, lang: AppLanguage): String = when (lang) {
        AppLanguage.ID -> role
        AppLanguage.EN -> when (role) {
            "Admin" -> "Admin"
            "Kepsek" -> "Principal"
            "TAS / TU" -> "Staff / TU"
            "Guru" -> "Teacher"
            "Siswa / Ortu" -> "Student / Parent"
            else -> role
        }
        AppLanguage.AR -> when (role) {
            "Admin" -> "المدير"
            "Kepsek" -> "مدير المدرسة"
            "TAS / TU" -> "الإدارة"
            "Guru" -> "المعلم"
            "Siswa / Ortu" -> "الطالب/ولي"
            else -> role
        }
    }
}

/**
 * Runtime palette mirror consumed by PDF renderers and PNG card exporters so every
 * exported school document automatically inherits the active SchoolAccentTheme.
 */
object ActiveBrandPalette {
    @Volatile var primary: Int = AndroidColor.rgb(13, 79, 75)
        private set
    @Volatile var primaryDark: Int = AndroidColor.rgb(7, 27, 26)
        private set
    @Volatile var primaryMid: Int = AndroidColor.rgb(19, 111, 99)
        private set
    @Volatile var surface: Int = AndroidColor.rgb(235, 245, 244)
        private set
    @Volatile var border: Int = AndroidColor.rgb(152, 194, 189)
        private set
    @Volatile var lightTint: Int = AndroidColor.rgb(178, 245, 234)
        private set
    @Volatile var primaryHex: String = "#0D4F4B"
        private set

    fun apply(theme: SchoolAccentTheme) {
        val (pHex, mHex, dHex, sHex, bHex, tHex) = when (theme) {
            SchoolAccentTheme.EMERALD -> listOf("#0D4F4B", "#136F63", "#071B1A", "#EBF5F4", "#98C2BD", "#B2F5EA")
            SchoolAccentTheme.NUSANTARA_BLUE -> listOf("#1D4ED8", "#2563EB", "#0B1D4A", "#EFF6FF", "#93C5FD", "#DBEAFE")
            SchoolAccentTheme.KEMENAG_GREEN -> listOf("#166534", "#15803D", "#082914", "#ECFDF3", "#86EFAC", "#DCFCE7")
            SchoolAccentTheme.INDIGO -> listOf("#4338CA", "#4F46E5", "#18144D", "#EEF2FF", "#A5B4FC", "#E0E7FF")
            SchoolAccentTheme.AMBER -> listOf("#92400E", "#B45309", "#3B1804", "#FFFBEB", "#FCD34D", "#FEF3C7")
            SchoolAccentTheme.MAROON -> listOf("#881337", "#9F1239", "#360516", "#FFF1F2", "#FDA4AF", "#FFE4E6")
        }
        primaryHex = pHex
        primary = AndroidColor.parseColor(pHex)
        primaryMid = AndroidColor.parseColor(mHex)
        primaryDark = AndroidColor.parseColor(dHex)
        surface = AndroidColor.parseColor(sHex)
        border = AndroidColor.parseColor(bHex)
        lightTint = AndroidColor.parseColor(tHex)
    }

    private operator fun <T> List<T>.component6(): T = this[5]
}
