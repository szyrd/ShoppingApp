package com.example.shoppingapp.ui

import android.content.Intent
import android.os.Bundle
import android.os.Build
import android.text.Editable
import android.text.TextWatcher
import android.view.MenuItem
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.shoppingapp.R
import com.example.shoppingapp.data.*
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

class CardPaymentActivity : AppCompatActivity() {

    private lateinit var etCardNumber:     TextInputEditText
    private lateinit var etCardholderName: TextInputEditText
    private lateinit var etExpiry:         TextInputEditText
    private lateinit var etCvv:            TextInputEditText
    private lateinit var tvAmountDue:      TextView
    private lateinit var tvCardNumberPreview: TextView
    private lateinit var tvCardNamePreview:   TextView
    private lateinit var tvCardExpiryPreview: TextView
    private lateinit var tvCardTypePreview:   TextView
    private lateinit var btnPay:           MaterialButton
    private lateinit var layoutProcessing: LinearLayout

    private var orderTotal: Double = 0.0
    private var cartItems: List<CartItem> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_card_payment)

        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = "Card Payment"
        }

        orderTotal = intent.getDoubleExtra("orderTotal", 0.0)
        cartItems  = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayListExtra("cartItems", CartItem::class.java) ?: emptyList()
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableArrayListExtra("cartItems") ?: emptyList()
        }

        bindViews()
        tvAmountDue.text = "$%.2f".format(orderTotal)
        btnPay.text      = "Pay  ${"$%.2f".format(orderTotal)}"

        setupCardNumberWatcher()
        setupExpiryWatcher()
        setupNameWatcher()

        btnPay.setOnClickListener { attemptPayment() }
    }

    private fun bindViews() {
        etCardNumber     = findViewById(R.id.etCardNumber)
        etCardholderName = findViewById(R.id.etCardholderName)
        etExpiry         = findViewById(R.id.etExpiry)
        etCvv            = findViewById(R.id.etCvv)
        tvAmountDue      = findViewById(R.id.tvAmountDue)
        tvCardNumberPreview = findViewById(R.id.tvCardNumberPreview)
        tvCardNamePreview   = findViewById(R.id.tvCardNamePreview)
        tvCardExpiryPreview = findViewById(R.id.tvCardExpiryPreview)
        tvCardTypePreview   = findViewById(R.id.tvCardTypePreview)
        btnPay           = findViewById(R.id.btnPay)
        layoutProcessing = findViewById(R.id.layoutProcessing)
    }

    // ── TextWatchers ──────────────────────────────────────────────────────

    private fun setupCardNumberWatcher() {
        etCardNumber.addTextChangedListener(object : TextWatcher {
            private var formatting = false
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable) {
                if (formatting) return
                formatting = true
                val digits = s.toString().replace(" ", "")
                val sb = StringBuilder()
                for (i in digits.indices) {
                    if (i > 0 && i % 4 == 0) sb.append(' ')
                    sb.append(digits[i])
                }
                s.replace(0, s.length, sb)
                formatting = false
                updateCardPreview()
            }
        })
    }

    private fun setupExpiryWatcher() {
        etExpiry.addTextChangedListener(object : TextWatcher {
            private var formatting = false
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable) {
                if (formatting) return
                formatting = true
                val digits = s.toString().replace("/", "")
                val result = if (digits.length > 2) "${digits.substring(0, 2)}/${digits.substring(2)}"
                             else digits
                s.replace(0, s.length, result)
                formatting = false
                tvCardExpiryPreview.text = if (s.isEmpty()) "MM/YY" else s.toString()
            }
        })
    }

    private fun setupNameWatcher() {
        etCardholderName.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable) {
                tvCardNamePreview.text = s.toString().uppercase().ifEmpty { "YOUR NAME" }
            }
        })
    }

    private fun updateCardPreview() {
        val raw = etCardNumber.text.toString()

        // Update card type label
        val type = PaymentProcessor.detectCardType(raw)
        tvCardTypePreview.text = type.displayName

        // Build masked preview: show digits, replace future positions with bullets
        val digits = raw.replace(" ", "")
        val masked = StringBuilder()
        for (i in 0 until type.maxLength) {
            if (i > 0 && i % 4 == 0) masked.append(' ')
            masked.append(if (i < digits.length) digits[i] else '•')
        }
        tvCardNumberPreview.text = masked.toString()
    }

    // ── Payment logic ─────────────────────────────────────────────────────

    private fun attemptPayment() {
        val cardNumber = etCardNumber.text.toString()
        val name       = etCardholderName.text.toString()
        val expiry     = etExpiry.text.toString()
        val cvv        = etCvv.text.toString()

        val validation = PaymentProcessor.validateCard(cardNumber, name, expiry, cvv)
        if (!validation.valid) {
            Toast.makeText(this, validation.error, Toast.LENGTH_LONG).show()
            return
        }

        setProcessingState(true)

        lifecycleScope.launch(Dispatchers.IO) {
            val result = PaymentProcessor.processPayment(
                cardNumber = cardNumber,
                amount     = orderTotal,
                userId     = UserRepository.currentUserId,
                cartItems  = cartItems
            )

            if (result.success) {
                // Persist order and clear cart
                val db     = AppDatabase.getDatabase(this@CardPaymentActivity)
                val today  = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
                val order  = Order(
                    userId      = UserRepository.currentUserId,
                    orderDate   = today,
                    totalAmount = orderTotal,
                    status      = "Processing"
                )
                db.orderDao().insertOrder(order)
                db.cartItemDao().clearCart()
            }

            withContext(Dispatchers.Main) {
                setProcessingState(false)
                if (result.success) {
                    Toast.makeText(
                        this@CardPaymentActivity,
                        "Payment approved!  ID: ${result.transactionId}",
                        Toast.LENGTH_LONG
                    ).show()
                    val intent = Intent(this@CardPaymentActivity, OrderListActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                    startActivity(intent)
                    finish()
                } else {
                    Toast.makeText(
                        this@CardPaymentActivity,
                        result.errorMessage ?: "Payment failed. Please try again.",
                        Toast.LENGTH_LONG
                    ).show()
                    btnPay.isEnabled = true
                }
            }
        }
    }

    private fun setProcessingState(processing: Boolean) {
        layoutProcessing.visibility = if (processing) View.VISIBLE else View.GONE
        btnPay.isEnabled            = !processing
        etCardNumber.isEnabled      = !processing
        etCardholderName.isEnabled  = !processing
        etExpiry.isEnabled          = !processing
        etCvv.isEnabled             = !processing
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> { onBackPressedDispatcher.onBackPressed(); true }
            else -> super.onOptionsItemSelected(item)
        }
    }
}
