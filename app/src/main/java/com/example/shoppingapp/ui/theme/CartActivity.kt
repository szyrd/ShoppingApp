package com.example.shoppingapp.ui.theme

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.shoppingapp.OrderActivity
import com.example.shoppingapp.R
import com.example.shoppingapp.adapters.CartAdapter
import com.example.shoppingapp.data.AppDatabase
import com.example.shoppingapp.data.CartItem
import com.example.shoppingapp.data.Product
import com.example.shoppingapp.data.ProductRepository
import com.example.shoppingapp.ui.OrderListActivity
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CartActivity : AppCompatActivity() {

    private lateinit var recyclerView:    RecyclerView
    private lateinit var cartAdapter:     CartAdapter
    private val cartItems = mutableListOf<CartItem>()
    private var productList: List<Product> = emptyList()
    private lateinit var totalTextView:   TextView
    private lateinit var emptyCartLayout: View

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_cart)

        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = getString(R.string.title_cart)
        }

        recyclerView    = findViewById(R.id.cartRecyclerView)
        totalTextView   = findViewById(R.id.cartTotal)
        emptyCartLayout = findViewById(R.id.emptyCartLayout)

        val clearCartButton  = findViewById<MaterialButton>(R.id.btnClearCart)
        val placeOrderButton = findViewById<MaterialButton>(R.id.placeOrderButton)
        val viewOrdersButton = findViewById<MaterialButton>(R.id.viewOrdersButton)

        recyclerView.layoutManager = LinearLayoutManager(this)

        // Adapter is created with an empty list; products are loaded from Room below so
        // cart item names/prices always match whatever was actually stored by MainActivity
        // (which may have fetched from the API rather than the local JSON asset).
        cartAdapter = CartAdapter(
            cartItems        = cartItems,
            products         = productList,
            onQuantityChange = { item -> updateCartItem(item) },
            onRemoveItem     = { item -> removeCartItem(item) }
        )
        recyclerView.adapter = cartAdapter

        lifecycleScope.launch(Dispatchers.IO) {
            val db = AppDatabase.getDatabase(this@CartActivity)
            val productsFromDb = db.productDao().getAllProducts()
            // Fall back to the bundled JSON only if Room is completely empty
            productList = productsFromDb.ifEmpty {
                ProductRepository.loadProductsFromJson(this@CartActivity)
                    .also { db.productDao().insertAll(it) }
            }
            withContext(Dispatchers.Main) {
                cartAdapter.updateProducts(productList)
                loadCartItems()
            }
        }

        clearCartButton.setOnClickListener  { clearCart() }

        placeOrderButton.setOnClickListener {
            if (cartItems.isEmpty()) {
                Toast.makeText(this, getString(R.string.cart_empty), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val intent = Intent(this, OrderActivity::class.java)
            intent.putExtra("cartItems", ArrayList(cartItems))
            startActivity(intent)
        }

        viewOrdersButton.setOnClickListener {
            startActivity(Intent(this, OrderListActivity::class.java))
        }
    }

    private fun loadCartItems() {
        lifecycleScope.launch(Dispatchers.IO) {
            val items = AppDatabase.getDatabase(this@CartActivity).cartItemDao().getAllCartItems()
            withContext(Dispatchers.Main) {
                cartItems.clear()
                cartItems.addAll(items)
                cartAdapter.notifyDataSetChanged()
                updateEmptyState()
                calculateTotal()
            }
        }
    }

    private fun calculateTotal() {
        val total = cartItems.sumOf { item ->
            val price = productList.find { it.productId == item.productId }?.price ?: 0.0
            price * item.quantity
        }
        totalTextView.text = "$%.2f".format(total)
    }

    private fun updateEmptyState() {
        emptyCartLayout.visibility = if (cartItems.isEmpty()) View.VISIBLE else View.GONE
        recyclerView.visibility    = if (cartItems.isEmpty()) View.GONE   else View.VISIBLE
    }

    private fun updateCartItem(updatedItem: CartItem) {
        lifecycleScope.launch(Dispatchers.IO) {
            AppDatabase.getDatabase(this@CartActivity).cartItemDao().updateCartItem(updatedItem)
            withContext(Dispatchers.Main) { calculateTotal() }
        }
    }

    private fun removeCartItem(cartItem: CartItem) {
        lifecycleScope.launch(Dispatchers.IO) {
            AppDatabase.getDatabase(this@CartActivity).cartItemDao().deleteCartItem(cartItem)
            withContext(Dispatchers.Main) {
                updateEmptyState()
                calculateTotal()
            }
        }
    }

    private fun clearCart() {
        lifecycleScope.launch(Dispatchers.IO) {
            AppDatabase.getDatabase(this@CartActivity).cartItemDao().clearCart()
            withContext(Dispatchers.Main) {
                cartItems.clear()
                cartAdapter.notifyDataSetChanged()
                updateEmptyState()
                calculateTotal()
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
