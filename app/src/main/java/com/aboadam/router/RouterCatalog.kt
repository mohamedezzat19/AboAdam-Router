package com.aboadam.router

data class RouterCatalogEntry(
    val brand: String,
    val model: String,
    val category: String,
    val connection: String,
    val ownerEvidence: String,
    val supportLevel: String,
    val notes: String
)

/**
 * Owner-confirmed inventory only. An entry is not a claim that management APIs
 * or write operations have been implemented for that model.
 */
val ownerRouterInventory = listOf(
    RouterCatalogEntry(
        brand = "TP-Link",
        model = "TL-WA850RE",
        category = "مقوّي إشارة Wi-Fi",
        connection = "300Mbps / Range Extender",
        ownerEvidence = "ملصق الجهاز المرسل من المالك",
        supportLevel = "تم تسجيل الموديل — التحكم غير مختبر",
        notes = "عنوان الإدارة tplinkrepeater.net. لا يُعامل كراوتر بوابة رئيسية."
    ),
    RouterCatalogEntry(
        brand = "ZTE",
        model = "ZXHN H168N",
        category = "VDSL CPE",
        connection = "VDSL / Wi-Fi",
        ownerEvidence = "ملصق الجهاز المرسل من المالك",
        supportLevel = "تم تسجيل الموديل — التحكم غير مختبر",
        notes = "يجب التحقق من إصدار Firmware وواجهة الإدارة قبل إضافة أي تحكم."
    ),
    RouterCatalogEntry(
        brand = "D-Link",
        model = "DIR-853 (H/W A4, F/W 2.00(ET))",
        category = "راوتر منزلي",
        connection = "Dual-band Wi-Fi",
        ownerEvidence = "ملصق الجهاز المرسل من المالك",
        supportLevel = "تم تأكيد المراجعة والبرنامج — التحكم غير مختبر",
        notes = "هذه بيانات A4 الفعلية. لا تخلطها مع تسمية DIR-853 V4 السابقة قبل مطابقة الملصق."
    )
)
