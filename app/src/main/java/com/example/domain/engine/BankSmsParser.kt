package com.example.domain.engine

import com.example.domain.model.PakistaniBank
import com.example.domain.model.WalletCard
import kotlin.math.roundToInt

data class ParsedBankSms(
    val amount: Double,
    val currencyCode: String,
    val merchantName: String,
    val detectedBank: String?,
    val matchedCard: WalletCard?,
    val rawSms: String
) {
    val amountInt: Int get() = amount.roundToInt()
}

object BankSmsParser {

    private val amountRegex = Regex(
        """(?i)\b(PKR|Rs\.?|USD|AED|GBP|SAR|EUR)\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)"""
    )

    private val merchantRegexes = listOf(
        Regex("""(?i)\b(?:at|@)\s+([A-Za-z0-9][A-Za-z0-9&'.\- ]{1,32}?)(?:\s+(?:on|dated|using|via|with|for|ref|bal|avl|available)\b|[.,;\n]|$)"""),
        Regex("""(?i)\bto\s+([A-Za-z0-9][A-Za-z0-9&'.\- ]{1,30}?)(?:\s+(?:on|via|using|from|ref|bal|avl)\b|[.,;\n]|$)""")
    )

    private val bankKeywordPairs: List<Pair<String, String>> = listOf(
        "meezan" to PakistaniBank.MEEZAN.displayName,
        "hbl" to PakistaniBank.HBL.displayName,
        "alfalah" to PakistaniBank.ALFALAH.displayName,
        "ubl" to PakistaniBank.UBL.displayName,
        "mcb" to PakistaniBank.MCB.displayName,
        "standard chartered" to PakistaniBank.STANDARD_CHARTERED.displayName,
        "scb" to PakistaniBank.STANDARD_CHARTERED.displayName,
        "faysal" to PakistaniBank.FAYSAL.displayName,
        "askari" to PakistaniBank.ASKARI.displayName,
        "allied" to PakistaniBank.ALLIED.displayName,
        "abl" to PakistaniBank.ALLIED.displayName,
        "al habib" to PakistaniBank.BANK_AL_HABIB.displayName,
        "bahl" to PakistaniBank.BANK_AL_HABIB.displayName,
        "habibmetro" to PakistaniBank.HABIB_METRO.displayName,
        "js bank" to PakistaniBank.JS_BANK.displayName,
        "soneri" to PakistaniBank.SONERI.displayName,
        "nbp" to PakistaniBank.NBP.displayName,
        "bankislami" to PakistaniBank.BANKISLAMI.displayName,
        "dubai islamic" to PakistaniBank.DUBAI_ISLAMIC.displayName,
        "sadapay" to PakistaniBank.SADAPAY.displayName,
        "nayapay" to PakistaniBank.NAYAPAY.displayName,
        "jazzcash" to PakistaniBank.JAZZCASH.displayName,
        "easypaisa" to PakistaniBank.EASYPAISA.displayName,
        "zindigi" to PakistaniBank.ZINDIGI.displayName,
        "mashreq" to PakistaniBank.MASHREQ.displayName,
        "silkbank" to PakistaniBank.SILKBANK.displayName,
        "bop" to PakistaniBank.BOP.displayName
    )

    fun parse(rawSms: String, ownedCards: List<WalletCard>): ParsedBankSms? {
        val text = rawSms.trim()
        if (text.length < 6) return null

        val amtMatch = amountRegex.find(text) ?: return null
        val rawCurr = amtMatch.groupValues[1].uppercase().replace(".", "")
        val currency = if (rawCurr == "RS") "PKR" else rawCurr
        val amount = amtMatch.groupValues[2].replace(",", "").toDoubleOrNull() ?: return null
        if (amount <= 0.0) return null

        var merchant = ""
        for (regex in merchantRegexes) {
            val found = regex.find(text)?.groupValues?.getOrNull(1)?.trim()
            if (!found.isNullOrBlank() && found.length >= 2) {
                merchant = found.replace(Regex("""\s+"""), " ")
                break
            }
        }
        if (merchant.isBlank()) {
            merchant = "Card Purchase"
        }

        val lower = text.lowercase()
        val detectedBank = bankKeywordPairs.firstOrNull { (kw, _) ->
            lower.contains(kw)
        }?.second

        val matchedCard = when {
            detectedBank != null -> ownedCards.firstOrNull {
                it.isEnabled && it.bank.equals(detectedBank, ignoreCase = true)
            } ?: ownedCards.firstOrNull { it.bank.equals(detectedBank, ignoreCase = true) }
            else -> ownedCards.firstOrNull { it.isEnabled }
        }

        return ParsedBankSms(
            amount = amount,
            currencyCode = currency,
            merchantName = merchant,
            detectedBank = detectedBank,
            matchedCard = matchedCard,
            rawSms = text
        )
    }
}
