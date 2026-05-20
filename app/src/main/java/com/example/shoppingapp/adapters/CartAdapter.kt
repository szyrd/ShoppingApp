package com.example.shoppingapp.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.shoppingapp.R
import com.example.shoppingapp.data.CartItem
import com.example.shoppingapp.data.Product
import com.google.android.material.button.MaterialButton

class CartAdapter(
    private val cartItems: MutableList<CartItem>,
    private var products: List<Product>,
    private val onQuantityChange: (CartItem) -> Unit,
    private val onRemoveItem: (CartItem) -> Unit
) : RecyclerView.Adapter<CartAdapter.CartViewHolder>() {

    fun updateProducts(newProducts: List<Product>) {
        products = newProducts
        notifyDataSetChanged()
    }

    inner class CartViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val productName:  TextView      = view.findViewById(R.id.cartProductName)
        val productPrice: TextView      = view.findViewById(R.id.cartProductPrice)
        val quantityText: TextView      = view.findViewById(R.id.cartQuantity)
        val qtyValue:     TextView      = view.findViewById(R.id.tvQuantityValue)
        val productImage: ImageView     = view.findViewById(R.id.cartProductImage)
        val plusButton:   MaterialButton = view.findViewById(R.id.btnIncreaseQuantity)
        val minusButton:  MaterialButton = view.findViewById(R.id.btnDecreaseQuantity)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CartViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_cart, parent, false)
        return CartViewHolder(view)
    }

    override fun onBindViewHolder(holder: CartViewHolder, position: Int) {
        val cartItem = cartItems[position]
        val product  = products.find { it.productId == cartItem.productId }

        holder.productName.text  = product?.name ?: "Unknown Product"
        holder.quantityText.text = "Qty: ${cartItem.quantity}"
        holder.qtyValue.text     = cartItem.quantity.toString()

        val unitPrice = product?.price ?: 0.0
        holder.productPrice.text = "$%.2f".format(unitPrice * cartItem.quantity)

        Glide.with(holder.productImage.context)
            .load(product?.imageUrl)
            .placeholder(R.drawable.ic_launcher_background)
            .into(holder.productImage)

        holder.plusButton.setOnClickListener {
            cartItem.quantity++
            onQuantityChange(cartItem)
            holder.quantityText.text = "Qty: ${cartItem.quantity}"
            holder.qtyValue.text     = cartItem.quantity.toString()
            holder.productPrice.text = "$%.2f".format(unitPrice * cartItem.quantity)
        }

        holder.minusButton.setOnClickListener {
            if (cartItem.quantity > 1) {
                cartItem.quantity--
                onQuantityChange(cartItem)
                holder.quantityText.text = "Qty: ${cartItem.quantity}"
                holder.qtyValue.text     = cartItem.quantity.toString()
                holder.productPrice.text = "$%.2f".format(unitPrice * cartItem.quantity)
            } else {
                onRemoveItem(cartItem)
                cartItems.removeAt(position)
                notifyItemRemoved(position)
                notifyItemRangeChanged(position, cartItems.size)
            }
        }
    }

    override fun getItemCount(): Int = cartItems.size
}
