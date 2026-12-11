package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val trxId: String,
    val sender: String,
    val amount: Double,
    val gateway: String, // bKash, Nagad, Rocket, Other
    val senderPhone: String,
    val messageBody: String,
    val timestamp: Long,
    val status: String, // VERIFIED, PENDING, REJECTED
    val synced: Boolean = false
)
