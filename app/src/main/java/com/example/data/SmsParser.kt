package com.example.data

data class ParsedSmsResult(
    val trxId: String,
    val sender: String,
    val amount: Double,
    val gateway: String, // bKash, Nagad, Rocket, Other
    val senderPhone: String,
    val status: String // VERIFIED or PENDING
)

object SmsParser {
    fun parse(senderAddress: String, body: String): ParsedSmsResult {
        val lowerSender = senderAddress.lowercase()
        val lowerBody = body.lowercase()

        // Determine gateway and official status
        val isOfficialBcash = lowerSender.contains("bkash") || lowerSender.contains("16247")
        val isOfficialNagad = lowerSender.contains("nagad") || lowerSender.contains("16167")
        val isOfficialRocket = lowerSender.contains("rocket") || lowerSender.contains("16216")

        val gateway = when {
            isOfficialBcash -> "bKash"
            isOfficialNagad -> "Nagad"
            isOfficialRocket -> "Rocket"
            else -> "Other"
        }

        // If it's from official sender AND indicates money received (Cash In, Received, Payment), verify automatically
        val isMoneyReceived = lowerBody.contains("cash in") || 
                              lowerBody.contains("received") || 
                              lowerBody.contains("payment") || 
                              lowerBody.contains("tk") || 
                              lowerBody.contains("৳")

        val status = if (gateway != "Other" && isMoneyReceived) {
            "VERIFIED"
        } else {
            "PENDING"
        }

        // Extract TrxID using regex (alphanumeric 8-12 chars, usually starts after TrxID: or similar)
        val trxIdRegex = Regex("(?:trxid|trx|trxi)\\s*:?\\s*([a-zA-Z0-9]{8,12})", RegexOption.IGNORE_CASE)
        val trxMatch = trxIdRegex.find(body)
        val trxId = trxMatch?.groupValues?.get(1)?.uppercase() ?: generateFallbackTrxId(body)

        // Extract Amount (e.g. Tk 500, ৳500, 500.00)
        val amountRegex = Regex("(?:tk|৳|bdt)\\s*([0-9,]+\\.?[0-9]*)", RegexOption.IGNORE_CASE)
        val amountMatch = amountRegex.find(body)
        val amountStr = amountMatch?.groupValues?.get(1)?.replace(",", "") ?: "0.0"
        val amount = amountStr.toDoubleOrNull() ?: 0.0

        // Extract Sender Phone (e.g. 017..., 018...)
        val phoneRegex = Regex("(01[3-9]\\d{8})")
        val phoneMatch = phoneRegex.find(body)
        val senderPhone = phoneMatch?.groupValues?.get(1) ?: "Unknown"

        return ParsedSmsResult(
            trxId = trxId,
            sender = senderAddress,
            amount = amount,
            gateway = gateway,
            senderPhone = senderPhone,
            status = status
        )
    }

    private fun generateFallbackTrxId(body: String): String {
        // Find any 10-char alphanumeric word
        val words = body.split(Regex("\\s+"))
        for (w in words) {
            val clean = w.replace(Regex("[^a-zA-Z0-9]"), "")
            if (clean.length in 8..12 && clean.any { it.isDigit() } && clean.any { it.isLetter() }) {
                return clean.uppercase()
            }
        }
        return "TRX" + (100000..999999).random()
    }
}
