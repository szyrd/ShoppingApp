package com.example.shoppingapp.adapters

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.shoppingapp.R
import com.example.shoppingapp.ReviewActivity
import com.example.shoppingapp.data.Order
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip

class OrderAdapter(private val orders: List<Order>) :
    RecyclerView.Adapter<OrderAdapter.OrderViewHolder>() {

    class OrderViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val orderId:      TextView     = view.findViewById(R.id.orderIdTextView)
        val orderDate:    TextView     = view.findViewById(R.id.orderDateTextView)
        val totalAmount:  TextView     = view.findViewById(R.id.totalAmountTextView)
        val statusChip:   Chip         = view.findViewById(R.id.statusTextView)
        val reviewButton: MaterialButton = view.findViewById(R.id.reviewButton)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OrderViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_order, parent, false)
        return OrderViewHolder(view)
    }

    override fun onBindViewHolder(holder: OrderViewHolder, position: Int) {
        val order   = orders[position]
        val context = holder.itemView.context

        holder.orderId.text     = context.getString(R.string.order_id, order.orderId)
        holder.orderDate.text   = context.getString(R.string.order_date, order.orderDate)
        holder.totalAmount.text = context.getString(R.string.order_total, order.totalAmount)
        holder.statusChip.text  = order.status

        // Color-code the status chip
        val chipColor = when (order.status.lowercase()) {
            "shipped"    -> ContextCompat.getColor(context, R.color.colorStatusShipped)
            "delivered"  -> ContextCompat.getColor(context, R.color.colorStatusDelivered)
            "cancelled"  -> ContextCompat.getColor(context, R.color.colorStatusCancelled)
            else         -> ContextCompat.getColor(context, R.color.colorStatusProcessing)
        }
        holder.statusChip.setChipBackgroundColorResource(android.R.color.transparent)
        holder.statusChip.setTextColor(chipColor)

        holder.reviewButton.setOnClickListener {
            val intent = Intent(context, ReviewActivity::class.java)
            intent.putExtra("productId", order.orderId)
            intent.putExtra("userId",    order.userId)
            context.startActivity(intent)
        }
    }

    override fun getItemCount(): Int = orders.size
}
