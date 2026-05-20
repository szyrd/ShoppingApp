package com.example.shoppingapp.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.shoppingapp.R
import com.example.shoppingapp.data.Product
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip

class ProductAdapter(
    private var products: List<Product>,
    private val onAddToCart: (Product) -> Unit,
    private val onItemClick: (Product) -> Unit
) : RecyclerView.Adapter<ProductAdapter.ProductViewHolder>() {

    inner class ProductViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val productName:  TextView     = view.findViewById(R.id.productName)
        val productPrice: TextView     = view.findViewById(R.id.productPrice)
        val categoryChip: Chip         = view.findViewById(R.id.productCategory)
        val addToCart:    MaterialButton = view.findViewById(R.id.addToCartButton)
        val productImage: ImageView    = view.findViewById(R.id.productImage)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_product, parent, false)
        return ProductViewHolder(view)
    }

    override fun onBindViewHolder(holder: ProductViewHolder, position: Int) {
        val product = products[position]
        holder.productName.text  = product.name
        holder.productPrice.text = "$%.2f".format(product.price)
        holder.categoryChip.text = product.category

        Glide.with(holder.productImage.context)
            .load(product.imageUrl)
            .placeholder(R.drawable.ic_launcher_background)
            .into(holder.productImage)

        holder.addToCart.setOnClickListener { onAddToCart(product) }
        holder.itemView.setOnClickListener  { onItemClick(product) }
    }

    override fun getItemCount(): Int = products.size

    fun updateProducts(newProducts: List<Product>) {
        products = newProducts
        notifyDataSetChanged()
    }
}
