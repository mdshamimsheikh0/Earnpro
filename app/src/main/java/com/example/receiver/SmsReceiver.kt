package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.example.data.AppDatabase
import com.example.data.SmsParser
import com.example.data.SupabaseRepository
import com.example.data.TransactionEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Telephony.Sms.Intents.SMS_RECEIVED_ACTION) {
            val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
            if (messages != null) {
                val db = AppDatabase.getDatabase(context)
                val dao = db.transactionDao()
                val supabase = SupabaseRepository(context)
                val scope = CoroutineScope(Dispatchers.IO)

                for (msg in messages) {
                    val sender = msg.originatingAddress ?: "Unknown"
                    val body = msg.messageBody ?: ""

                    val parsed = SmsParser.parse(sender, body)

                    scope.launch {
                        val entity = TransactionEntity(
                            trxId = parsed.trxId,
                            sender = parsed.sender,
                            amount = parsed.amount,
                            gateway = parsed.gateway,
                            senderPhone = parsed.senderPhone,
                            messageBody = body,
                            timestamp = System.currentTimeMillis(),
                            status = parsed.status,
                            synced = false
                        )

                        val id = dao.insertTransaction(entity)
                        val success = supabase.syncTransaction(entity.copy(id = id))
                        if (success) {
                            dao.updateSynced(id, true)
                        }
                    }
                }
            }
        }
    }
}
