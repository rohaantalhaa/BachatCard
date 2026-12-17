package com.example.domain.model

enum class AppCountry(
    val code: String,
    val displayName: String,
    val flagEmoji: String,
    val currencyCode: String,
    val currencySymbol: String,
    val defaultRateToPkr: Double,
    val sampleCity: String,
    val tier: Int = 1
) {
    // Tier 1 (Daily / Alt-Day)
    PAKISTAN("PK", "Pakistan", "🇵🇰", "PKR", "PKR", 1.0, "Lahore", 1),
    INDIA("IN", "India", "🇮🇳", "INR", "₹", 3.3, "Mumbai", 1),
    UAE("AE", "UAE", "🇦🇪", "AED", "AED", 75.8, "Dubai", 1),
    SAUDI_ARABIA("SA", "Saudi Arabia", "🇸🇦", "SAR", "SAR", 74.2, "Riyadh", 1),
    SINGAPORE("SG", "Singapore", "🇸🇬", "SGD", "S$", 207.5, "Singapore", 1),

    // Tier 2 (2x/Week)
    MALAYSIA("MY", "Malaysia", "🇲🇾", "MYR", "RM", 62.8, "Kuala Lumpur", 2),
    INDONESIA("ID", "Indonesia", "🇮🇩", "IDR", "Rp", 0.017, "Jakarta", 2),
    PHILIPPINES("PH", "Philippines", "🇵🇭", "PHP", "₱", 4.8, "Manila", 2),
    BANGLADESH("BD", "Bangladesh", "🇧🇩", "BDT", "৳", 2.33, "Dhaka", 2),
    QATAR("QA", "Qatar", "🇶🇦", "QAR", "QAR", 76.5, "Doha", 2),
    KUWAIT("KW", "Kuwait", "🇰🇼", "KWD", "KWD", 906.0, "Kuwait City", 2),
    THAILAND("TH", "Thailand", "🇹🇭", "THB", "฿", 8.1, "Bangkok", 2),
    HONG_KONG("HK", "Hong Kong", "🇭🇰", "HKD", "HK$", 35.8, "Hong Kong", 2),
    BAHRAIN("BH", "Bahrain", "🇧🇭", "BHD", "BHD", 738.5, "Manama", 2),
    OMAN("OM", "Oman", "🇴🇲", "OMR", "OMR", 723.0, "Muscat", 2),

    // Tier 3 (Weekly)
    USA("US", "USA", "🇺🇸", "USD", "$", 278.5, "New York", 3),
    UK("GB", "UK", "🇬🇧", "GBP", "£", 354.0, "London", 3),
    CANADA("CA", "Canada", "🇨🇦", "CAD", "C$", 198.0, "Toronto", 3),
    AUSTRALIA("AU", "Australia", "🇦🇺", "AUD", "A$", 178.0, "Sydney", 3),
    TURKEY("TR", "Turkey", "🇹🇷", "TRY", "₺", 8.0, "Istanbul", 3);

    val pillLabel: String
        get() = "$flagEmoji $code"

    val labelWithCurrency: String
        get() = "$flagEmoji $displayName ($currencyCode)"

    companion object {
        fun fromCode(code: String): AppCountry =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: PAKISTAN

        fun defaultFxRatesMap(): Map<String, Double> =
            entries.associate { it.currencyCode to it.defaultRateToPkr }
    }
}

data class OnlineMerchantPreset(
    val brandId: String,
    val brandName: String,
    val category: String,
    val defaultCurrency: String,
    val defaultAmount: Int
)

val globalOnlineMerchants = listOf(
    OnlineMerchantPreset("netflix", "Netflix", "Streaming", "USD", 15),
    OnlineMerchantPreset("spotify", "Spotify", "Streaming", "USD", 10),
    OnlineMerchantPreset("apple", "Apple / App Store", "Tech", "USD", 25),
    OnlineMerchantPreset("amazon", "Amazon", "Shopping", "USD", 50),
    OnlineMerchantPreset("aliexpress", "AliExpress", "Shopping", "USD", 30),
    OnlineMerchantPreset("foodpanda", "Foodpanda", "Dining", "PKR", 2000),
    OnlineMerchantPreset("daraz", "Daraz", "Shopping", "PKR", 3500),
    OnlineMerchantPreset("careem", "Careem", "Transport", "PKR", 1200)
)
