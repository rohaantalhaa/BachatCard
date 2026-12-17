package com.example.ocr

import com.example.domain.model.MerchantLocation
import kotlin.math.roundToInt

data class ParsedReceipt(
    val merchantBrandId: String?,
    val merchantName: String?,
    val totalAmount: Int?,
    val currencyCode: String?,
    val rawSnippet: String
)

object ReceiptParser {

    private val totalKeywords = listOf(
        "grand total", "net payable", "net total", "total due", "amount due",
        "bill total", "payable", "total amount", "total", "paid"
    )

    private val extraBrandAliases = mapOf(
        "kfc" to "KFC",
        "kentucky fried" to "KFC",
        "mcdonald" to "McDonald's",
        "optp" to "OPTP",
        "cheezious" to "Cheezious",
        "gloria jean" to "Gloria Jean's",
        "carrefour" to "Carrefour",
        "imtiaz" to "Imtiaz",
        "shell" to "Shell",
        "pso" to "PSO",
        "cinepax" to "Cinepax",
        "chughtai" to "Chughtai Lab",
        "foodpanda" to "Foodpanda",
        "daraz" to "Daraz",
        "careem" to "Careem",
        "al baik" to "Al Baik",
        "albaik" to "Al Baik",
        "tim hortons" to "Tim Hortons",
        "starbucks" to "Starbucks"
    )

    fun parse(rawText: String, knownMerchants: List<MerchantLocation> = emptyList()): ParsedReceipt {
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val normalizedAll = rawText.lowercase()

        // 1. Detect merchant from knownMerchants or alias map
        var matchedBrandId: String? = null
        var matchedBrandName: String? = null

        for (merchant in knownMerchants) {
            if (normalizedAll.contains(merchant.brandName.lowercase()) ||
                normalizedAll.contains(merchant.brandId.lowercase())
            ) {
                matchedBrandId = merchant.brandId
                matchedBrandName = merchant.brandName
                break
            }
        }
        if (matchedBrandId == null) {
            for ((alias, displayName) in extraBrandAliases) {
                if (normalizedAll.contains(alias)) {
                    matchedBrandId = alias.replace(" ", "_")
                    matchedBrandName = displayName
                    break
                }
            }
        }

        // 2. Detect currency
        val currencyCode = when {
            normalizedAll.contains("aed") -> "AED"
            normalizedAll.contains("sar") -> "SAR"
            normalizedAll.contains("gbp") || rawText.contains("£") -> "GBP"
            normalizedAll.contains("usd") || rawText.contains("$") -> "USD"
            normalizedAll.contains("pkr") || normalizedAll.contains("rs.") || normalizedAll.contains("rs ") -> "PKR"
            else -> null
        }

        // 3. Extract Total Amount: prioritize lines containing total keywords
        val prioritizedCandidates = mutableListOf<Int>()
        val fallbackCandidates = mutableListOf<Int>()

        lines.forEach { line ->
            val lower = line.lowercase()
            // Ignore obvious phone / NTN / date lines
            if (lower.contains("ntn") || lower.contains("strn") || lower.contains("tel") || lower.contains("phone")) {
                return@forEach
            }
            val numbers = extractNumbersFromLine(line)
            if (totalKeywords.any { lower.contains(it) } && numbers.isNotEmpty()) {
                prioritizedCandidates.add(numbers.max())
            } else {
                fallbackCandidates.addAll(numbers)
            }
        }

        val totalAmount = prioritizedCandidates.lastOrNull()
            ?: fallbackCandidates.filter { it in 50..500_000 }.maxOrNull()

        val snippet = lines.take(4).joinToString(" • ").take(140)

        return ParsedReceipt(
            merchantBrandId = matchedBrandId,
            merchantName = matchedBrandName,
            totalAmount = totalAmount,
            currencyCode = currencyCode,
            rawSnippet = snippet
        )
    }

    private fun extractNumbersFromLine(line: String): List<Int> {
        val regex = Regex("""\b\d{1,3}(?:,\d{3})*(?:\.\d{1,2})?\b|\b\d+(?:\.\d{1,2})?\b""")
        return regex.findAll(line).mapNotNull { match ->
            val cleaned = match.value.replace(",", "")
            val parsed = cleaned.toDoubleOrNull() ?: return@mapNotNull null
            val rounded = parsed.roundToInt()
            if (rounded in 1..1_000_000) rounded else null
        }.toList()
    }
}
