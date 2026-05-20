package com.example.shoppingapp

import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.shoppingapp.adapters.OrderAdapter
import com.example.shoppingapp.data.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class OrderHistoryActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_order_history)

        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = getString(R.string.title_order_history)
        }

        val recyclerView = findViewById<RecyclerView>(R.id.orderRecyclerView)
        val emptyLayout  = findViewById<LinearLayout>(R.id.emptyHistoryLayout)
        recyclerView.layoutManager = LinearLayoutManager(this)

        lifecycleScope.launch(Dispatchers.IO) {
            val orders = AppDatabase.getDatabase(this@OrderHistoryActivity).orderDao().getAllOrders()
            withContext(Dispatchers.Main) {
                if (orders.isEmpty()) {
                    emptyLayout.visibility  = View.VISIBLE
                    recyclerView.visibility = View.GONE
                } else {
                    emptyLayout.visibility  = View.GONE
                    recyclerView.visibility = View.VISIBLE
                    recyclerView.adapter    = OrderAdapter(orders)
                }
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
