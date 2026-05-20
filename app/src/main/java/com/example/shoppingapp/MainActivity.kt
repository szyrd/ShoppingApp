package com.example.shoppingapp

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.shoppingapp.adapters.ProductAdapter
import com.example.shoppingapp.data.*
import com.example.shoppingapp.databinding.ActivityMainBinding
import com.example.shoppingapp.ui.ProductDetailsActivity
import com.example.shoppingapp.ui.ProfileActivity
import com.example.shoppingapp.ui.theme.CartActivity
import com.google.android.material.chip.Chip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private val db by lazy { AppDatabase.getDatabase(this) }

    private lateinit var productAdapter: ProductAdapter
    private var allProducts: List<Product> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        supportActionBar?.title = getString(R.string.title_products)

        setupRecyclerView()
        loadProducts()

        binding.fabCart.setOnClickListener {
            startActivity(Intent(this, CartActivity::class.java))
        }
    }

    private fun setupRecyclerView() {
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        productAdapter = ProductAdapter(
            products    = emptyList(),
            onAddToCart = { product -> addToCart(product) },
            onItemClick = { product -> openProductDetails(product) }
        )
        binding.recyclerView.adapter = productAdapter
    }

    private fun loadProducts() {
        lifecycleScope.launch(Dispatchers.IO) {
            val products = ProductRepository.loadProducts(this@MainActivity, db.productDao())
            withContext(Dispatchers.Main) {
                allProducts = products
                setupCategoryChips()
                updateProductList(products)
            }
        }
    }

    private fun setupCategoryChips() {
        CategoryRepository.loadCategoriesFromJson(this)
        val chipGroup = binding.chipGroupCategories

        val allChip = createChip(getString(R.string.category_all), checked = true)
        allChip.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) updateProductList(allProducts)
        }
        chipGroup.addView(allChip)

        CategoryRepository.categories.forEach { cat ->
            val chip = createChip(cat.categoryName, checked = false)
            chip.setOnCheckedChangeListener { _, isChecked ->
                if (isChecked) updateProductList(allProducts.filter { it.category == cat.categoryName })
            }
            chipGroup.addView(chip)
        }
    }

    private fun createChip(label: String, checked: Boolean) = Chip(this).apply {
        text        = label
        isCheckable = true
        isChecked   = checked
    }

    private fun updateProductList(products: List<Product>) {
        productAdapter.updateProducts(products)
        binding.tvProductCount.text =
            if (products.isEmpty()) getString(R.string.no_products)
            else getString(R.string.products_found, products.size)
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_profile -> {
                startActivity(Intent(this, ProfileActivity::class.java))
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun openProductDetails(product: Product) {
        startActivity(Intent(this, ProductDetailsActivity::class.java).apply {
            putExtra("product", product)
        })
    }

    /** Inserts to cart; if product already present, increments quantity instead. */
    private fun addToCart(product: Product) {
        lifecycleScope.launch(Dispatchers.IO) {
            val dao      = db.cartItemDao()
            val existing = dao.getCartItemByProductId(product.productId)
            if (existing != null) {
                dao.updateCartItem(existing.copy(quantity = existing.quantity + 1))
            } else {
                dao.insertCartItem(CartItem(cartId = 1, productId = product.productId, quantity = 1))
            }
            withContext(Dispatchers.Main) {
                Toast.makeText(
                    this@MainActivity,
                    getString(R.string.add_to_cart_message, product.name),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
}
