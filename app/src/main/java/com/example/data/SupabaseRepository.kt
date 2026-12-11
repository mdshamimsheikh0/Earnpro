package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class SupabaseRepository(context: Context) {
    private val prefs = context.getSharedPreferences("supabase_prefs", Context.MODE_PRIVATE)
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    fun getSupabaseUrl(): String = prefs.getString("supabase_url", "") ?: ""
    fun getSupabaseKey(): String = prefs.getString("supabase_key", "") ?: ""

    fun saveConfig(url: String, key: String) {
        prefs.edit().putString("supabase_url", url.trim()).putString("supabase_key", key.trim()).apply()
    }

    suspend fun syncTransaction(tx: TransactionEntity): Boolean = withContext(Dispatchers.IO) {
        val url = getSupabaseUrl()
        val key = getSupabaseKey()
        if (url.isEmpty() || key.isEmpty()) return@withContext false

        try {
            val json = JSONObject().apply {
                put("trx_id", tx.trxId)
                put("sender", tx.sender)
                put("amount", tx.amount)
                put("gateway", tx.gateway)
                put("sender_phone", tx.senderPhone)
                put("message_body", tx.messageBody)
                put("timestamp", tx.timestamp)
                put("status", tx.status)
            }

            val body = json.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
            val endpoint = if (url.endsWith("/")) "${url}rest/v1/transactions" else "$url/rest/v1/transactions"

            val request = Request.Builder()
                .url(endpoint)
                .addHeader("apikey", key)
                .addHeader("Authorization", "Bearer $key")
                .addHeader("Content-Type", "application/json")
                .addHeader("Prefer", "resolution=merge-duplicates")
                .post(body)
                .build()

            val response = client.newCall(request).execute()
            response.isSuccessful
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
