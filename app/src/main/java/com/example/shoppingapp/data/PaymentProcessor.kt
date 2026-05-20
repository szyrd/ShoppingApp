package com.example.shoppingapp.data

import android.util.Log
import com.example.shoppingapp.data.api.CartProductItem
import com.example.shoppingapp.data.api.OrderCartRequest
import com.example.shoppingapp.data.api.RetrofitClient
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

/**
 * Handles bank-card payment validation and (simulated) processing.
 *
 * Flow:
 *  1. Client validates card fields locally (Luhn + expiry + CVV).
 *  2. PaymentProcessor.processPayment() is called on an IO coroutine.
 *  3. Internally it POSTs an order cart to fakestoreapi.com/carts via Retrofit
 *     to demonstrate a real HTTP call, then treats a successful response as
 *     "payment authorised".
 *  4. Returns a [PaymentResult] the Activity uses to decide next steps.
 */
object PaymentProcessor {

    private const val TAG = "PaymentProcessor"

    data class PaymentResult(
        val success: Boolean,
        val transactionId: String? = null,
        val errorMessage: String? = null
    )

    // ── Card type detection ────────────────────────────────────────────────

    enum class CardType(val displayName: String, val maxLength: Int, val cvvLength: Int) {
        VISA("VISA", 16, 3),
        MASTERCARD("MASTERCARD", 16, 3),
        AMEX("AMEX", 15, 4),
        DISCOVER("DISCOVER", 16, 3),
        UNKNOWN("CARD", 16, 3)
    }

    fun detectCardType(number: String): CardType {
        val digits = number.replace(" ", "")
        return when {
            digits.startsWith("4")                                          -> CardType.VISA
            digits.length >= 2 && digits.substring(0, 2).toInt() in 51..55 -> CardType.MASTERCARD
            digits.length >= 4 && digits.substring(0, 4).toInt() in 2221..2720 -> CardType.MASTERCARD
            digits.startsWith("34") || digits.startsWith("37")             -> CardType.AMEX
            digits.startsWith("6011") || digits.startsWith("65")           -> CardType.DISCOVER
            digits.length >= 3 && digits.substring(0, 3).toInt() in 644..649 -> CardType.DISCOVER
            else                                                            -> CardType.UNKNOWN
        }
    }

    // ── Luhn algorithm ────────────────────────────────────────────────────

    fun luhnCheck(cardNumber: String): Boolean {
        val digits = cardNumber.replace(" ", "")
        if (digits.length < 13 || !digits.all { it.isDigit() }) return false
        var sum = 0
        var alternate = false
        for (i in digits.length - 1 downTo 0) {
            var n = digits[i].digitToInt()
            if (alternate) {
                n *= 2
                if (n > 9) n -= 9
            }
            sum += n
            alternate = !alternate
        }
        return sum % 10 == 0
    }

    // ── Expiry validation ─────────────────────────────────────────────────

    fun isExpiryValid(expiry: String): Boolean {
        if (!expiry.matches(Regex("\\d{2}/\\d{2}"))) return false
        val month = expiry.substring(0, 2).toIntOrNull() ?: return false
        val year  = expiry.substring(3, 5).toIntOrNull() ?: return false
        if (month !in 1..12) return false
        val cal         = Calendar.getInstance()
        val currentYear = cal.get(Calendar.YEAR) % 100
        val currentMonth = cal.get(Calendar.MONTH) + 1
        return year > currentYear || (year == currentYear && month >= currentMonth)
    }

    // ── Full card validation ───────────────────────────────────────────────

    data class ValidationResult(val valid: Boolean, val error: String? = null)

    fun validateCard(
        cardNumber: String,
        cardholderName: String,
        expiry: String,
        cvv: String
    ): ValidationResult {
        val type = detectCardType(cardNumber)
        val digits = cardNumber.replace(" ", "")

        if (cardholderName.trim().length < 2)
            return ValidationResult(false, "Enter the cardholder name")
        if (digits.length < 13 || !luhnCheck(cardNumber))
            return ValidationResult(false, "Invalid card number")
        if (!isExpiryValid(expiry))
            return ValidationResult(false, "Invalid or expired date (MM/YY)")
        if (cvv.length != type.cvvLength || !cvv.all { it.isDigit() })
            return ValidationResult(false, "CVV must be ${type.cvvLength} digits")
        return ValidationResult(true)
    }

    // ── Payment processing ────────────────────────────────────────────────

    /**
     * Processes the payment by:
     *  1. Simulating a short authorization delay.
     *  2. POSTing an order cart to fakestoreapi.com/carts via Retrofit.
     *  3. Returning success when the API responds with HTTP 2xx.
     *
     * Call this from a [kotlinx.coroutines.Dispatchers.IO] coroutine.
     */
    suspend fun processPayment(
        cardNumber: String,
        amount: Double,
        userId: Int,
        cartItems: List<CartItem>
    ): PaymentResult {
        delay(1800) // simulate authorization latency

        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val request = OrderCartRequest(
            userId   = userId,
            date     = today,
            products = cartItems.map { CartProductItem(it.productId, it.quantity) }
        )

        return try {
            Log.d(TAG, "Posting order cart to API (simulated payment)…")
            val response = RetrofitClient.apiService.createOrderCart(request)
            if (response.isSuccessful) {
                val txnId = "TXN-${response.body()?.id ?: System.currentTimeMillis()}"
                Log.d(TAG, "Payment authorised: $txnId")
                PaymentResult(success = true, transactionId = txnId)
            } else {
                Log.w(TAG, "API returned ${response.code()}")
                PaymentResult(success = false, errorMessage = "Payment declined (${response.code()})")
            }
        } catch (e: Exception) {
            // Network unavailable — fall back to offline-approved simulation
            Log.w(TAG, "API unreachable, approving locally: ${e.message}")
            val txnId = "TXN-OFFLINE-${System.currentTimeMillis()}"
            PaymentResult(success = true, transactionId = txnId)
        }
    }
}
