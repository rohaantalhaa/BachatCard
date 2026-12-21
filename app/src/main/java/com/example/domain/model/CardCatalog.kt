package com.example.domain.model

data class CardCatalogEntry(
    val bank: String,
    val cardName: String,
    val network: String,
    val type: String,
    val tier: String,
    val fxMarkupPercent: Double,
    val rewardRatePercent: Double,
    val annualFeePkr: Int,
    val feeWaiverTargetPkr: Int,
    val loungeTotal: Int,
    val loungeLabel: String,
    val renewalMonthDefault: String = "Dec"
)

object CardCatalog {

    val entries: List<CardCatalogEntry> = listOf(
        // Meezan Bank
        CardCatalogEntry("Meezan Bank", "Platinum Debit", "Mastercard", "Debit", "Platinum", 3.5, 0.5, 3500, 150000, 4, "CIP Lounge PK", "Dec"),
        CardCatalogEntry("Meezan Bank", "World Debit", "Mastercard", "Debit", "World", 3.5, 1.0, 8500, 300000, 8, "Global + CIP", "Dec"),
        CardCatalogEntry("Meezan Bank", "Visa Infinite", "Visa", "Debit", "Infinite", 3.25, 1.25, 15000, 500000, 12, "Global Unlimited", "Dec"),
        CardCatalogEntry("Meezan Bank", "Titanium Debit", "Mastercard", "Debit", "Titanium", 3.5, 0.5, 2500, 100000, 2, "CIP Lounge PK", "Dec"),
        CardCatalogEntry("Meezan Bank", "Gold Debit", "Visa", "Debit", "Gold", 3.5, 0.25, 2000, 75000, 0, "", "Dec"),

        // HBL
        CardCatalogEntry("HBL", "World Elite Credit", "Mastercard", "Credit", "World Elite", 3.0, 2.0, 35000, 1000000, 12, "LoungeKey Global", "Mar"),
        CardCatalogEntry("HBL", "Platinum Credit", "Visa", "Credit", "Platinum", 3.5, 1.5, 14000, 450000, 6, "CIP + DragonPass", "Mar"),
        CardCatalogEntry("HBL", "Gold Credit", "Visa", "Credit", "Gold", 3.5, 1.0, 6000, 200000, 0, "", "Mar"),
        CardCatalogEntry("HBL", "Classic Credit", "Mastercard", "Credit", "Classic", 3.5, 0.5, 3500, 120000, 0, "", "Mar"),
        CardCatalogEntry("HBL", "Prestige Debit", "Visa", "Debit", "Infinite", 3.25, 1.0, 12000, 400000, 8, "Global Lounge", "Mar"),
        CardCatalogEntry("HBL", "Gold Debit", "Mastercard", "Debit", "Gold", 3.5, 0.5, 2500, 0, 0, "", "Mar"),

        // Bank Alfalah
        CardCatalogEntry("Bank Alfalah", "Optimus Credit", "Visa", "Credit", "Infinite", 3.0, 2.0, 25000, 800000, 10, "DragonPass Global", "Jun"),
        CardCatalogEntry("Bank Alfalah", "Platinum Credit", "Visa", "Credit", "Platinum", 3.25, 1.5, 12000, 350000, 6, "CIP Lounge PK", "Jun"),
        CardCatalogEntry("Bank Alfalah", "Gold Credit", "Mastercard", "Credit", "Gold", 3.25, 1.25, 6000, 200000, 2, "Domestic Lounge", "Jun"),
        CardCatalogEntry("Bank Alfalah", "Classic Credit", "Visa", "Credit", "Classic", 3.25, 0.75, 3000, 120000, 0, "", "Jun"),
        CardCatalogEntry("Bank Alfalah", "Ultra Cashback", "Visa", "Credit", "Signature", 3.25, 2.5, 15000, 500000, 6, "CIP + Global", "Jun"),
        CardCatalogEntry("Bank Alfalah", "Premier Debit", "Visa", "Debit", "Signature", 3.25, 1.0, 7500, 250000, 6, "CIP Lounge", "Jun"),

        // UBL
        CardCatalogEntry("UBL", "Platinum Credit", "Visa", "Credit", "Platinum", 3.5, 1.5, 12000, 350000, 6, "CIP Lounge PK", "Sep"),
        CardCatalogEntry("UBL", "Signature Credit", "Visa", "Credit", "Signature", 3.25, 1.75, 18000, 600000, 8, "Global Lounge", "Sep"),
        CardCatalogEntry("UBL", "Gold Credit", "Mastercard", "Credit", "Gold", 3.5, 1.0, 5500, 180000, 0, "", "Sep"),
        CardCatalogEntry("UBL", "Mega Rewards Debit", "Mastercard", "Debit", "Platinum", 3.5, 0.75, 3500, 0, 4, "Domestic CIP", "Sep"),

        // MCB
        CardCatalogEntry("MCB", "Platinum Credit", "Visa", "Credit", "Platinum", 3.5, 1.25, 11000, 350000, 4, "CIP Lounge PK", "Nov"),
        CardCatalogEntry("MCB", "Gold Credit", "Visa", "Credit", "Gold", 3.5, 1.0, 5500, 175000, 0, "", "Nov"),
        CardCatalogEntry("MCB", "Classic Credit", "Visa", "Credit", "Classic", 3.5, 0.5, 3000, 100000, 0, "", "Nov"),
        CardCatalogEntry("MCB", "Signature Debit", "Visa", "Debit", "Signature", 3.5, 1.0, 6500, 250000, 6, "CIP + Global", "Nov"),

        // Standard Chartered
        CardCatalogEntry("Standard Chartered", "Priority World", "Mastercard", "Credit", "World", 2.75, 2.0, 25000, 800000, 10, "LoungeKey Global", "Apr"),
        CardCatalogEntry("Standard Chartered", "Platinum Credit", "Mastercard", "Credit", "Platinum", 3.0, 1.5, 12000, 360000, 6, "CIP Lounge PK", "Apr"),
        CardCatalogEntry("Standard Chartered", "Easy Credit", "Mastercard", "Credit", "Gold", 3.0, 1.25, 6000, 180000, 0, "", "Apr"),
        CardCatalogEntry("Standard Chartered", "Priority Debit", "Visa", "Debit", "Signature", 2.75, 1.0, 0, 0, 6, "CIP + Global", "Apr"),

        // Faysal Bank
        CardCatalogEntry("Faysal Bank", "Noor World Credit", "Mastercard", "Credit", "World", 3.25, 1.75, 20000, 600000, 8, "Global Lounge", "Aug"),
        CardCatalogEntry("Faysal Bank", "Noor Platinum", "Mastercard", "Credit", "Platinum", 3.5, 1.25, 10000, 300000, 4, "CIP Lounge PK", "Aug"),
        CardCatalogEntry("Faysal Bank", "Noor Gold", "Mastercard", "Credit", "Gold", 3.5, 1.0, 5000, 150000, 0, "", "Aug"),

        // Askari Bank
        CardCatalogEntry("Askari Bank", "Platinum Credit", "Mastercard", "Credit", "Platinum", 3.5, 1.25, 10000, 300000, 4, "CIP Lounge PK", "Oct"),
        CardCatalogEntry("Askari Bank", "World Credit", "Mastercard", "Credit", "World", 3.5, 1.5, 18000, 550000, 8, "Global Lounge", "Oct"),
        CardCatalogEntry("Askari Bank", "Gold Credit", "Mastercard", "Credit", "Gold", 3.5, 0.75, 4500, 150000, 0, "", "Oct"),

        // Allied Bank
        CardCatalogEntry("Allied Bank", "Platinum Debit", "Visa", "Debit", "Platinum", 3.5, 0.75, 3500, 0, 4, "CIP Lounge PK", "Jan"),
        CardCatalogEntry("Allied Bank", "Gold Debit", "Visa", "Debit", "Gold", 3.5, 0.5, 2200, 0, 0, "", "Jan"),
        CardCatalogEntry("Allied Bank", "PayPak Classic", "PayPak", "Debit", "Classic", 0.0, 0.0, 1200, 0, 0, "", "Jan"),

        // Bank Al Habib
        CardCatalogEntry("Bank Al Habib", "Platinum Debit", "Visa", "Debit", "Platinum", 3.5, 0.75, 3500, 150000, 4, "CIP Lounge PK", "Jul"),
        CardCatalogEntry("Bank Al Habib", "Gold Debit", "Mastercard", "Debit", "Gold", 3.5, 0.5, 2200, 0, 0, "", "Jul"),
        CardCatalogEntry("Bank Al Habib", "Business Debit", "Visa", "Corporate", "Business", 3.5, 0.75, 4000, 200000, 4, "CIP Lounge PK", "Jul"),

        // HabibMetro / JS / Soneri / NBP / Islamic / Digital
        CardCatalogEntry("HabibMetro", "Platinum Debit", "Visa", "Debit", "Platinum", 3.5, 0.75, 3500, 0, 4, "CIP Lounge PK", "Feb"),
        CardCatalogEntry("HabibMetro", "Gold Debit", "Visa", "Debit", "Gold", 3.5, 0.5, 2000, 0, 0, "", "Feb"),
        CardCatalogEntry("JS Bank", "Platinum Credit", "Mastercard", "Credit", "Platinum", 3.5, 1.25, 10000, 300000, 4, "CIP Lounge PK", "May"),
        CardCatalogEntry("JS Bank", "Gold Credit", "Mastercard", "Credit", "Gold", 3.5, 1.0, 5000, 150000, 0, "", "May"),
        CardCatalogEntry("Soneri Bank", "Titanium Debit", "Mastercard", "Debit", "Titanium", 3.5, 0.5, 2800, 0, 2, "Domestic Lounge", "Dec"),
        CardCatalogEntry("National Bank (NBP)", "Gold Debit", "UnionPay", "Debit", "Gold", 3.5, 0.5, 2000, 0, 0, "", "Dec"),
        CardCatalogEntry("National Bank (NBP)", "PayPak Debit", "PayPak", "Debit", "Classic", 0.0, 0.0, 1200, 0, 0, "", "Dec"),
        CardCatalogEntry("BankIslami", "Platinum Debit", "Mastercard", "Debit", "Platinum", 3.5, 0.75, 3500, 150000, 4, "CIP Lounge PK", "Dec"),
        CardCatalogEntry("Dubai Islamic Bank", "Platinum Debit", "Visa", "Debit", "Platinum", 3.5, 0.75, 4000, 180000, 4, "CIP Lounge PK", "Dec"),
        CardCatalogEntry("MCB Islamic", "Platinum Debit", "Visa", "Debit", "Platinum", 3.5, 0.5, 3200, 0, 2, "CIP Lounge PK", "Dec"),
        CardCatalogEntry("Samba Bank", "Platinum Debit", "Mastercard", "Debit", "Platinum", 3.5, 1.0, 3500, 0, 4, "CIP Lounge PK", "Dec"),
        CardCatalogEntry("Silkbank", "Platinum Credit", "Mastercard", "Credit", "Platinum", 3.5, 1.25, 9500, 280000, 4, "CIP Lounge PK", "Dec"),
        CardCatalogEntry("Bank of Punjab", "Platinum Debit", "Mastercard", "Debit", "Platinum", 3.5, 0.5, 3000, 0, 2, "Domestic Lounge", "Dec"),

        // Digital & Fintech Wallets
        CardCatalogEntry("SadaPay", "Physical Debit", "Mastercard", "Debit", "Platinum", 1.0, 1.5, 0, 0, 0, "", ""),
        CardCatalogEntry("SadaPay", "Virtual Card", "Mastercard", "Virtual", "Classic", 1.0, 1.5, 0, 0, 0, "", ""),
        CardCatalogEntry("NayaPay", "Physical Visa", "Visa", "Debit", "Classic", 1.5, 1.0, 0, 0, 0, "", ""),
        CardCatalogEntry("NayaPay", "Virtual Visa", "Visa", "Virtual", "Classic", 1.5, 1.0, 0, 0, 0, "", ""),
        CardCatalogEntry("JazzCash", "Mastercard Prepaid", "Mastercard", "Prepaid", "Classic", 2.5, 1.0, 0, 0, 0, "", ""),
        CardCatalogEntry("JazzCash", "Virtual Card", "Mastercard", "Virtual", "Classic", 2.5, 1.0, 0, 0, 0, "", ""),
        CardCatalogEntry("Easypaisa", "Visa Debit", "Visa", "Prepaid", "Classic", 2.5, 1.0, 0, 0, 0, "", ""),
        CardCatalogEntry("UPaisa", "PayPak Debit", "PayPak", "Prepaid", "Classic", 2.8, 0.75, 0, 0, 0, "", ""),
        CardCatalogEntry("Zindigi", "World Debit", "Mastercard", "Debit", "World", 2.0, 1.25, 2500, 0, 2, "Domestic Lounge", ""),
        CardCatalogEntry("Zindigi", "Virtual Card", "Mastercard", "Virtual", "Classic", 2.0, 1.25, 0, 0, 0, "", ""),
        CardCatalogEntry("Mashreq Pakistan", "NEO Visa Debit", "Visa", "Debit", "Platinum", 1.0, 2.0, 0, 0, 2, "Selected Lounges", ""),
        CardCatalogEntry("Raqami", "Digital Mastercard", "Mastercard", "Debit", "Platinum", 1.5, 1.0, 0, 0, 0, "", ""),

        // Global sample cards
        CardCatalogEntry("Emirates NBD", "Skywards Signature", "Visa", "Credit", "Signature", 2.0, 2.0, 0, 0, 8, "Global Lounge", "Dec"),
        CardCatalogEntry("FAB", "Cashback Credit", "Mastercard", "Credit", "Platinum", 2.0, 2.5, 0, 0, 6, "Global Lounge", "Dec"),
        CardCatalogEntry("Al Rajhi", "Signature Credit", "Visa", "Credit", "Signature", 2.0, 1.5, 0, 0, 6, "Global Lounge", "Dec"),
        CardCatalogEntry("Monzo", "Personal Debit", "Mastercard", "Debit", "Classic", 0.0, 1.0, 0, 0, 0, "", ""),
        CardCatalogEntry("Revolut", "Metal Debit", "Visa", "Debit", "Platinum", 0.0, 1.5, 0, 0, 4, "Lounge Pass", ""),
        CardCatalogEntry("Chase", "Sapphire Preferred", "Visa", "Credit", "Signature", 0.0, 2.5, 0, 0, 4, "Priority Pass", "Dec"),
        CardCatalogEntry("Amex", "Gold Charge", "Amex", "Credit", "Gold", 0.0, 3.0, 0, 0, 4, "Global Lounge", "Dec"),
        CardCatalogEntry("Maybank", "2 Platinum", "Visa", "Credit", "Platinum", 1.5, 1.5, 0, 0, 5, "Plaza Premium", "Dec"),
        CardCatalogEntry("DBS", "Altitude Visa", "Visa", "Credit", "Signature", 1.5, 2.0, 0, 0, 2, "Priority Pass", "Dec")
    )

    fun forBank(bankName: String): List<CardCatalogEntry> =
        entries.filter { it.bank.equals(bankName, ignoreCase = true) }
}
