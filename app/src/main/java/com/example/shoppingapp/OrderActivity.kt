package com.example.shoppingapp

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.MenuItem
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.shoppingapp.adapters.OrderItemAdapter
import com.example.shoppingapp.data.*
import com.example.shoppingapp.ui.CardPaymentActivity
import com.example.shoppingapp.ui.OrderListActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import android.app.DatePickerDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

class OrderActivity : AppCompatActivity() {

    private lateinit var orderRecyclerView: RecyclerView
    private lateinit var totalAmountTextView: TextView
    private lateinit var payNowButton: MaterialButton

    private lateinit var streetEditText:   TextInputEditText
    private lateinit var cityEditText:     TextInputEditText
    private lateinit var stateEditText:    TextInputEditText
    private lateinit var zipCodeEditText:  TextInputEditText
    private lateinit var rgPaymentMethod:  RadioGroup

    private var orderTotal: Double = 0.0
    private var cartItems: List<CartItem> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_order)

        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = getString(R.string.title_checkout)
        }

        cartItems = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayListExtra("cartItems", CartItem::class.java) ?: emptyList()
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableArrayListExtra("cartItems") ?: emptyList()
        }

        orderRecyclerView  = findViewById(R.id.orderRecyclerView)
        totalAmountTextView = findViewById(R.id.totalAmountTextView)
        payNowButton       = findViewById(R.id.payNowButton)
        streetEditText     = findViewById(R.id.streetEditText)
        cityEditText       = findViewById(R.id.cityEditText)
        stateEditText      = findViewById(R.id.stateEditText)
        zipCodeEditText    = findViewById(R.id.zipCodeEditText)
        rgPaymentMethod    = findViewById(R.id.rgPaymentMethod)

        lifecycleScope.launch(Dispatchers.IO) {
            val productList = AppDatabase.getDatabase(this@OrderActivity).productDao().getAllProducts()
            val items = cartItems.mapIndexed { idx, ci ->
                val price = productList.find { it.productId == ci.productId }?.price ?: 0.0
                OrderItem(orderItemId = idx + 1, orderId = 0, productId = ci.productId,
                          quantity = ci.quantity, price = price)
            }
            val total = items.sumOf { it.quantity * it.price }

            withContext(Dispatchers.Main) {
                orderTotal = total
                orderRecyclerView.layoutManager = LinearLayoutManager(this@OrderActivity)
                orderRecyclerView.adapter = OrderItemAdapter(items)
                totalAmountTextView.text = "$%.2f".format(total)
            }
        }

        payNowButton.setOnClickListener { validateAndProceed() }
    }

    private fun validateAndProceed() {
        val street = streetEditText.text.toString().trim()
        val city   = cityEditText.text.toString().trim()
        val state  = stateEditText.text.toString().trim()
        val zip    = zipCodeEditText.text.toString().trim()

        if (street.isEmpty() || city.isEmpty() || state.isEmpty() || zip.isEmpty()) {
            Toast.makeText(this, getString(R.string.error_fill_address), Toast.LENGTH_SHORT).show()
            return
        }

        val isCard = findViewById<RadioButton>(R.id.rbCard).isChecked

        if (isCard) {
            val intent = Intent(this, CardPaymentActivity::class.java)
            intent.putExtra("orderTotal", orderTotal)
            intent.putParcelableArrayListExtra("cartItems", ArrayList(cartItems))
            startActivity(intent)
        } else {
            placeOrderCash()
        }
    }

    private fun placeOrderCash() {
        payNowButton.isEnabled = false
        lifecycleScope.launch(Dispatchers.IO) {
            val db    = AppDatabase.getDatabase(this@OrderActivity)
            val today = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
            val order = Order(
                userId      = UserRepository.currentUserId,
                orderDate   = today,
                totalAmount = orderTotal,
                status      = "Pending (Cash)"
            )
            db.orderDao().insertOrder(order)
            db.cartItemDao().clearCart()

            withContext(Dispatchers.Main) {
                Toast.makeText(this@OrderActivity, getString(R.string.success_order_placed), Toast.LENGTH_LONG).show()
                val intent = Intent(this@OrderActivity, OrderListActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                startActivity(intent)
                finish()
            }
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> { onBackPressedDispatcher.onBackPressed(); true }
            else -> super.onOptionsItemSelected(item)
        }
    }
}
