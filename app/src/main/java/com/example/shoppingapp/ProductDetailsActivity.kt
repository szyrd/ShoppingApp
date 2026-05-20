package com.example.shoppingapp.ui

import android.os.Build
import android.os.Bundle
import android.view.MenuItem
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.example.shoppingapp.R
import com.example.shoppingapp.data.AppDatabase
import com.example.shoppingapp.data.CartItem
import com.example.shoppingapp.data.Product
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ProductDetailsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_product_details)

        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = getString(R.string.title_product_details)
        }

        val product: Product? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra("product", Product::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra("product")
        }
        if (product == null) { finish(); return }

        val productName        = findViewById<TextView>(R.id.productName)
        val productPrice       = findViewById<TextView>(R.id.productPrice)
        val productDescription = findViewById<TextView>(R.id.productDescription)
        val productImage       = findViewById<ImageView>(R.id.productImage)
        val chipCategory       = findViewById<Chip>(R.id.chipCategory)
        val addToCartButton    = findViewById<MaterialButton>(R.id.addToCartButton)

        productName.text        = product.name
        productPrice.text       = "$%.2f".format(product.price)
        productDescription.text = product.description
        chipCategory.text       = product.category

        Glide.with(this)
            .load(product.imageUrl)
            .placeholder(R.drawable.ic_launcher_background)
            .into(productImage)

        addToCartButton.setOnClickListener { addToCart(product) }
    }

    private fun addToCart(product: Product) {
        lifecycleScope.launch(Dispatchers.IO) {
            val dao      = AppDatabase.getDatabase(this@ProductDetailsActivity).cartItemDao()
            val existing = dao.getCartItemByProductId(product.productId)
            if (existing != null) {
                dao.updateCartItem(existing.copy(quantity = existing.quantity + 1))
            } else {
                dao.insertCartItem(CartItem(cartId = 1, productId = product.productId, quantity = 1))
            }
            withContext(Dispatchers.Main) {
                Toast.makeText(
                    this@ProductDetailsActivity,
                    getString(R.string.add_to_cart_message, product.name),
                    Toast.LENGTH_SHORT
                ).show()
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
