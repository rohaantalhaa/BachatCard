package com.example.domain.model

import androidx.compose.ui.graphics.Color
import java.time.DayOfWeek

enum class BankCategory(val label: String) {
    TRADITIONAL("Traditional Bank"),
    DIGITAL_MICROFINANCE("Digital / Microfinance"),
    GLOBAL("Global Bank")
}

enum class PakistaniBank(
    val displayName: String,
    val shortCode: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val accentHex: Long,
    val bankCategory: BankCategory = BankCategory.TRADITIONAL,
    val regionCode: String = "PK",
    val defaultFxMarkupPercent: Double = 3.5,
    val defaultRewardRatePercent: Double = 0.5,
    val defaultNetwork: String = "Visa",
    val defaultType: String = "Debit"
) {
    // Traditional Pakistan Banks
    HBL("HBL", "HBL", 0xFF006D4E, 0xFF003B2A, 0xFF34D399, BankCategory.TRADITIONAL, "PK", 3.5, 1.0, "Visa", "Credit"),
    MEEZAN("Meezan Bank", "MEEZAN", 0xFF2E1065, 0xFF064E3B, 0xFFA7F3D0, BankCategory.TRADITIONAL, "PK", 3.5, 0.5, "Mastercard", "Debit"),
    ALFALAH("Bank Alfalah", "ALFALAH", 0xFF991B1B, 0xFF1E1B18, 0xFFFCA5A5, BankCategory.TRADITIONAL, "PK", 3.25, 1.25, "Visa", "Credit"),
    MCB("MCB", "MCB", 0xFF1E3A8A, 0xFF0F172A, 0xFF93C5FD, BankCategory.TRADITIONAL, "PK", 3.5, 1.0, "Visa", "Credit"),
    UBL("UBL", "UBL", 0xFF0369A1, 0xFF082F49, 0xFF7DD3FC, BankCategory.TRADITIONAL, "PK", 3.5, 1.0, "Visa", "Credit"),
    STANDARD_CHARTERED("Standard Chartered", "SCB", 0xFF047857, 0xFF0C4A6E, 0xFF6EE7B7, BankCategory.TRADITIONAL, "PK", 3.0, 1.5, "Mastercard", "Credit"),
    FAYSAL("Faysal Bank", "FBL", 0xFF0F766E, 0xFF134E4A, 0xFF5EEAD4, BankCategory.TRADITIONAL, "PK", 3.5, 1.0, "Mastercard", "Credit"),
    ASKARI("Askari Bank", "AKBL", 0xFF1D4ED8, 0xFF172554, 0xFFBAE6FD, BankCategory.TRADITIONAL, "PK", 3.5, 0.75, "Visa", "Credit"),
    ALLIED("Allied Bank", "ABL", 0xFF1E40AF, 0xFF312E81, 0xFFA5B4FC, BankCategory.TRADITIONAL, "PK", 3.5, 0.5, "Visa", "Debit"),
    SILKBANK("Silkbank", "SILK", 0xFF7E22CE, 0xFF2E1065, 0xFFD8B4FE, BankCategory.TRADITIONAL, "PK", 3.5, 1.0, "Mastercard", "Credit"),
    BOP("Bank of Punjab", "BOP", 0xFF92400E, 0xFF451A03, 0xFFFDE68A, BankCategory.TRADITIONAL, "PK", 3.5, 0.5, "Mastercard", "Debit"),
    BANK_AL_HABIB("Bank Al Habib", "BAHL", 0xFF065F46, 0xFF022C22, 0xFF6EE7B7, BankCategory.TRADITIONAL, "PK", 3.5, 0.75, "Visa", "Debit"),
    HABIB_METRO("HabibMetro", "HMBL", 0xFF1E3A5F, 0xFF0F172A, 0xFF93C5FD, BankCategory.TRADITIONAL, "PK", 3.5, 0.75, "Visa", "Debit"),
    JS_BANK("JS Bank", "JSBL", 0xFF1D4ED8, 0xFF0C4A6E, 0xFF93C5FD, BankCategory.TRADITIONAL, "PK", 3.5, 1.0, "Mastercard", "Credit"),
    SONERI("Soneri Bank", "SONERI", 0xFFB45309, 0xFF451A03, 0xFFFCD34D, BankCategory.TRADITIONAL, "PK", 3.5, 0.5, "Mastercard", "Debit"),
    NBP("National Bank (NBP)", "NBP", 0xFF166534, 0xFF052E16, 0xFF86EFAC, BankCategory.TRADITIONAL, "PK", 3.5, 0.5, "PayPak", "Debit"),
    BANKISLAMI("BankIslami", "BIPL", 0xFF0F766E, 0xFF042F2E, 0xFF5EEAD4, BankCategory.TRADITIONAL, "PK", 3.5, 0.75, "Mastercard", "Debit"),
    DUBAI_ISLAMIC("Dubai Islamic Bank", "DIB", 0xFF047857, 0xFF064E3B, 0xFFA7F3D0, BankCategory.TRADITIONAL, "PK", 3.5, 0.75, "Visa", "Debit"),
    MCB_ISLAMIC("MCB Islamic", "MIB", 0xFF1E40AF, 0xFF064E3B, 0xFF93C5FD, BankCategory.TRADITIONAL, "PK", 3.5, 0.5, "Visa", "Debit"),
    SAMBA("Samba Bank", "SAMBA", 0xFF1E3A8A, 0xFF172554, 0xFF7DD3FC, BankCategory.TRADITIONAL, "PK", 3.5, 1.0, "Mastercard", "Debit"),
    AL_BARAKA("Al Baraka Bank", "ALBARAKA", 0xFF115E59, 0xFF0F172A, 0xFF99F6E4, BankCategory.TRADITIONAL, "PK", 3.5, 0.5, "Mastercard", "Debit"),
    BOK("Bank of Khyber", "BOK", 0xFF14532D, 0xFF052E16, 0xFF86EFAC, BankCategory.TRADITIONAL, "PK", 3.5, 0.5, "PayPak", "Debit"),
    SINDH_BANK("Sindh Bank", "SINDH", 0xFF7C2D12, 0xFF431407, 0xFFFDBA74, BankCategory.TRADITIONAL, "PK", 3.5, 0.5, "PayPak", "Debit"),
    BANK_MAKRAMAH("Bank Makramah", "BML", 0xFF334155, 0xFF0F172A, 0xFFCBD5E1, BankCategory.TRADITIONAL, "PK", 3.5, 0.5, "Visa", "Debit"),
    FIRST_WOMEN("First Women Bank", "FWBL", 0xFF9D174D, 0xFF500724, 0xFFF9A8D4, BankCategory.TRADITIONAL, "PK", 3.5, 0.5, "PayPak", "Debit"),

    // Digital / Fintech / Microfinance Wallets
    NAYAPAY("NayaPay", "NAYA", 0xFFEA580C, 0xFF7C2D12, 0xFFFDBA74, BankCategory.DIGITAL_MICROFINANCE, "PK", 1.5, 1.0, "Visa", "Debit"),
    SADAPAY("SadaPay", "SADA", 0xFF0D9488, 0xFF115E59, 0xFF99F6E4, BankCategory.DIGITAL_MICROFINANCE, "PK", 1.0, 1.5, "Mastercard", "Debit"),
    JAZZCASH("JazzCash", "JAZZ", 0xFFB91C1C, 0xFF450A0A, 0xFFFCA5A5, BankCategory.DIGITAL_MICROFINANCE, "PK", 2.5, 1.0, "Mastercard", "Prepaid"),
    EASYPAISA("Easypaisa", "EP", 0xFF15803D, 0xFF052E16, 0xFF86EFAC, BankCategory.DIGITAL_MICROFINANCE, "PK", 2.5, 1.0, "Visa", "Prepaid"),
    UPAISA("UPaisa", "UPAISA", 0xFFEA580C, 0xFF431407, 0xFFFED7AA, BankCategory.DIGITAL_MICROFINANCE, "PK", 2.8, 0.75, "PayPak", "Prepaid"),
    ZINDIGI("Zindigi", "ZINDIGI", 0xFF0284C7, 0xFF082F49, 0xFFBAE6FD, BankCategory.DIGITAL_MICROFINANCE, "PK", 2.0, 1.25, "Mastercard", "Debit"),
    KHUSHHALI("Khushhali Bank", "KMBL", 0xFF166534, 0xFF064E3B, 0xFFA7F3D0, BankCategory.DIGITAL_MICROFINANCE, "PK", 3.0, 0.5, "PayPak", "Debit"),
    MASHREQ("Mashreq Pakistan", "MASHREQ", 0xFFC2410C, 0xFF1C1917, 0xFFFDBA74, BankCategory.DIGITAL_MICROFINANCE, "PK", 1.0, 2.0, "Visa", "Debit"),
    RAQAMI("Raqami", "RAQAMI", 0xFF0F766E, 0xFF1E293B, 0xFF5EEAD4, BankCategory.DIGITAL_MICROFINANCE, "PK", 1.5, 1.0, "Mastercard", "Debit"),
    U_MICROFINANCE("U Microfinance", "UBANK", 0xFF0369A1, 0xFF0C4A6E, 0xFF7DD3FC, BankCategory.DIGITAL_MICROFINANCE, "PK", 3.0, 0.5, "PayPak", "Debit"),

    // Global Region Sample Banks
    EMIRATES_NBD("Emirates NBD", "ENBD", 0xFF1E3A8A, 0xFF0F172A, 0xFF93C5FD, BankCategory.GLOBAL, "AE", 2.0, 2.0, "Visa", "Credit"),
    FAB("FAB", "FAB", 0xFF0F172A, 0xFF1E293B, 0xFFCBD5E1, BankCategory.GLOBAL, "AE", 2.0, 2.5, "Mastercard", "Credit"),
    AL_RAJHI("Al Rajhi", "RAJHI", 0xFF1D4ED8, 0xFF0F172A, 0xFF93C5FD, BankCategory.GLOBAL, "SA", 2.0, 1.5, "Visa", "Credit"),
    MONZO("Monzo", "MONZO", 0xFFE11D48, 0xFF4C0519, 0xFFFDA4AF, BankCategory.GLOBAL, "GB", 0.0, 1.0, "Mastercard", "Debit"),
    REVOLUT("Revolut", "REV", 0xFF18181B, 0xFF27272A, 0xFFA1A1AA, BankCategory.GLOBAL, "GB", 0.0, 1.5, "Visa", "Debit"),
    CHASE("Chase", "CHASE", 0xFF1D4ED8, 0xFF1E3A8A, 0xFF93C5FD, BankCategory.GLOBAL, "US", 0.0, 2.5, "Visa", "Credit"),
    AMEX("Amex", "AMEX", 0xFF0284C7, 0xFF0C4A6E, 0xFF7DD3FC, BankCategory.GLOBAL, "US", 0.0, 3.0, "Amex", "Credit"),
    MAYBANK("Maybank", "MBB", 0xFFCA8A04, 0xFF422006, 0xFFFDE047, BankCategory.GLOBAL, "MY", 1.5, 1.5, "Visa", "Credit"),
    DBS("DBS", "DBS", 0xFFDC2626, 0xFF450A0A, 0xFFFCA5A5, BankCategory.GLOBAL, "SG", 1.5, 2.0, "Visa", "Credit"),
    UNKNOWN("Other Bank", "BANK", 0xFF334155, 0xFF0F172A, 0xFFCBD5E1, BankCategory.GLOBAL, "INTL", 2.5, 0.5, "Visa", "Debit");

    val primaryColor: Color get() = Color(primaryHex)
    val secondaryColor: Color get() = Color(secondaryHex)
    val accentColor: Color get() = Color(accentHex)

    companion object {
        val selectableBanks: List<PakistaniBank>
            get() = entries.filter { it != UNKNOWN }

        fun fromName(name: String): PakistaniBank =
            entries.firstOrNull {
                it != UNKNOWN && (
                    it.displayName.equals(name, ignoreCase = true) ||
                        it.shortCode.equals(name, ignoreCase = true)
                    )
            } ?: UNKNOWN

        fun defaultTravelPerks(bank: PakistaniBank, tier: String, fxMarkup: Double): List<String> {
            val perks = mutableListOf<String>()
            val t = CardTier.fromName(tier)
            if (t.rank >= CardTier.PLATINUM.rank) {
                perks += "Free Airport Lounge"
            }
            if (t.rank >= CardTier.SIGNATURE.rank) {
                perks += "Travel Insurance"
            }
            if (fxMarkup <= 0.0) {
                perks += "0% FX Fee"
            } else if (fxMarkup <= 1.5) {
                perks += "Low FX (${fxMarkup}%)"
            }
            if (bank == MASHREQ || bank == REVOLUT || bank == MONZO || bank == CHASE) {
                if ("Global Travel Ready" !in perks) perks += "Global Travel Ready"
            }
            return perks.distinct()
        }
    }
}

enum class CardNetwork(val displayName: String) {
    VISA("Visa"),
    MASTERCARD("Mastercard"),
    PAYPAK("PayPak"),
    UNIONPAY("UnionPay"),
    AMEX("Amex");

    companion object {
        fun fromName(name: String): CardNetwork =
            entries.firstOrNull { it.displayName.equals(name, ignoreCase = true) } ?: VISA
    }
}

enum class CardType(val displayName: String) {
    CREDIT("Credit"),
    DEBIT("Debit"),
    PREPAID("Prepaid"),
    VIRTUAL("Virtual"),
    CORPORATE("Corporate"),
    SUPPLEMENTARY("Supplementary");

    companion object {
        fun fromName(name: String): CardType =
            entries.firstOrNull { it.displayName.equals(name, ignoreCase = true) } ?: DEBIT
    }
}

enum class CardTier(val displayName: String, val rank: Int) {
    CLASSIC("Classic", 1),
    GOLD("Gold", 2),
    PLATINUM("Platinum", 3),
    BUSINESS("Business", 3),
    TITANIUM("Titanium", 4),
    SIGNATURE("Signature", 5),
    INFINITE("Infinite", 6),
    WORLD("World", 7),
    WORLD_ELITE("World Elite", 8);

    companion object {
        fun fromName(name: String): CardTier =
            entries.firstOrNull { it.displayName.equals(name, ignoreCase = true) } ?: CLASSIC
    }
}

enum class MerchantCategory(val displayName: String) {
    DINING("Dining"),
    GROCERY("Grocery"),
    FUEL("Fuel"),
    CINEMA("Cinema"),
    HEALTH("Health"),
    ONLINE("Online"),
    TRAVEL("Travel");

    companion object {
        fun fromName(name: String): MerchantCategory =
            entries.firstOrNull { it.displayName.equals(name, ignoreCase = true) } ?: DINING
    }
}

enum class OrderType(val displayName: String) {
    DINE_IN("Dine-In"),
    TAKEAWAY("Takeaway"),
    DELIVERY("Delivery");

    companion object {
        fun fromName(name: String): OrderType =
            entries.firstOrNull { it.displayName.equals(name, ignoreCase = true) } ?: DINE_IN
    }
}

fun DayOfWeek.toShortDayCode(): String = when (this) {
    DayOfWeek.MONDAY -> "MON"
    DayOfWeek.TUESDAY -> "TUE"
    DayOfWeek.WEDNESDAY -> "WED"
    DayOfWeek.THURSDAY -> "THU"
    DayOfWeek.FRIDAY -> "FRI"
    DayOfWeek.SATURDAY -> "SAT"
    DayOfWeek.SUNDAY -> "SUN"
}
