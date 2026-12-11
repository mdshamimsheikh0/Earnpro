package com.example

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)
    private val dao = db.transactionDao()
    private val supabase = SupabaseRepository(application)

    val allTransactions: StateFlow<List<TransactionEntity>> = dao.getAllTransactions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingTransactions: StateFlow<List<TransactionEntity>> = dao.getPendingTransactions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalVerifiedAmount: StateFlow<Double> = dao.getTotalVerifiedAmount()
        .map { it ?: 0.0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val supabaseUrl = MutableStateFlow(supabase.getSupabaseUrl())
    val supabaseKey = MutableStateFlow(supabase.getSupabaseKey())

    fun saveSupabaseConfig(url: String, key: String) {
        supabase.saveConfig(url, key)
        supabaseUrl.value = url
        supabaseKey.value = key
    }

    fun simulateSms(sender: String, body: String) {
        viewModelScope.launch {
            val parsed = SmsParser.parse(sender, body)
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

    fun updateStatus(id: Long, newStatus: String) {
        viewModelScope.launch {
            dao.updateStatus(id, newStatus)
            // find and sync update to supabase if needed
            val tx = allTransactions.value.find { it.id == id }
            if (tx != null) {
                supabase.syncTransaction(tx.copy(status = newStatus))
            }
        }
    }

    fun syncAllUnsynced() {
        viewModelScope.launch {
            val unsynced = dao.getUnsyncedTransactions()
            for (tx in unsynced) {
                val success = supabase.syncTransaction(tx)
                if (success) {
                    dao.updateSynced(tx.id, true)
                }
            }
        }
    }
}
