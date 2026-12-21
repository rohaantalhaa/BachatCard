package com.example.data.repository

import android.content.Context
import com.example.domain.model.AppCountry
import com.example.domain.model.BankDeal
import com.example.domain.model.MerchantLocation
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File
import java.time.LocalDate

class DealsAssetDataSource(private val context: Context) {

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val dealsListType by lazy {
        Types.newParameterizedType(List::class.java, BankDeal::class.java)
    }

    private val cacheDir: File
        get() = File(context.filesDir, "deals_cache").apply { if (!exists()) mkdirs() }

    @Volatile
    private var cachedMerchants: List<MerchantLocation>? = null

    @Volatile
    private var cachedDeals: List<BankDeal>? = null

    fun loadMerchants(): List<MerchantLocation> {
        cachedMerchants?.let { return it }
        return synchronized(this) {
            cachedMerchants ?: run {
                val json = context.assets.open("merchants.json")
                    .bufferedReader()
                    .use { it.readText() }
                val type = Types.newParameterizedType(List::class.java, MerchantLocation::class.java)
                val adapter = moshi.adapter<List<MerchantLocation>>(type)
                (adapter.fromJson(json) ?: emptyList()).also { cachedMerchants = it }
            }
        }
    }

    fun loadDeals(forceReload: Boolean = false): List<BankDeal> {
        if (!forceReload) {
            cachedDeals?.let { return it }
        }
        return synchronized(this) {
            if (!forceReload) {
                cachedDeals?.let { return@synchronized it }
            }
            val adapter = moshi.adapter<List<BankDeal>>(dealsListType)
            val codes = (AppCountry.entries.map { it.code.lowercase() } + "global").distinct()
            val combined = codes.flatMap { code ->
                val filename = "deals_$code.json"
                val syncedFile = File(cacheDir, filename)
                val syncedDeals = if (syncedFile.exists()) {
                    runCatching {
                        val raw = syncedFile.readText(Charsets.UTF_8)
                        validateDeals(adapter.fromJson(raw).orEmpty())
                    }.getOrNull()?.takeIf { it.isNotEmpty() }
                } else {
                    null
                }
                syncedDeals ?: runCatching {
                    val json = context.assets.open(filename)
                        .bufferedReader()
                        .use { it.readText() }
                    validateDeals(adapter.fromJson(json).orEmpty())
                }.getOrDefault(emptyList())
            }.distinctBy { it.id }
            combined.also { cachedDeals = it }
        }
    }

    fun loadDealsForCountry(countryCode: String): List<BankDeal> {
        val code = countryCode.uppercase()
        return loadDeals().filter {
            it.countryCode.equals(code, ignoreCase = true) ||
                it.countryCode.equals("GLOBAL", ignoreCase = true)
        }
    }

    fun parseAndValidateDeals(rawJson: String, today: LocalDate = LocalDate.now()): List<BankDeal> {
        val adapter = moshi.adapter<List<BankDeal>>(dealsListType)
        val parsed = runCatching { adapter.fromJson(rawJson) }.getOrNull() ?: return emptyList()
        return validateDeals(parsed, today)
    }

    fun validateDeals(deals: List<BankDeal>, today: LocalDate = LocalDate.now()): List<BankDeal> {
        return deals.filter { deal ->
            val validDiscount = deal.discountPercent in 1..90
            val validAmounts = deal.maxCapAmount >= 0 && deal.minSpendAmount >= 0
            val notExpired = deal.validUntil.isNullOrBlank() || runCatching {
                !LocalDate.parse(deal.validUntil.take(10)).isBefore(today)
            }.getOrDefault(false)
            deal.id.isNotBlank() && deal.bank.isNotBlank() && validDiscount && validAmounts && notExpired
        }.distinctBy { it.id }
    }

    fun saveSyncedDeals(countryCode: String, deals: List<BankDeal>): Boolean {
        if (deals.isEmpty()) return false
        return synchronized(this) {
            val adapter = moshi.adapter<List<BankDeal>>(dealsListType)
            val json = adapter.toJson(deals)
            val target = File(cacheDir, "deals_${countryCode.lowercase()}.json")
            target.writeText(json, Charsets.UTF_8)
            cachedDeals = null
            true
        }
    }

    fun invalidateDealsCache() {
        cachedDeals = null
    }

    fun clearSyncedDealsCache(): Int = synchronized(this) {
        var deleted = 0
        cacheDir.listFiles()?.forEach { file ->
            if (file.isFile && file.delete()) {
                deleted++
            }
        }
        cachedDeals = null
        deleted
    }
}
