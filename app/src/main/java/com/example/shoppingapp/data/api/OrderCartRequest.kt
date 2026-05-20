package com.example.shoppingapp.data.api

import com.google.gson.annotations.SerializedName

data class OrderCartRequest(
    @SerializedName("userId")   val userId: Int,
    @SerializedName("date")     val date: String,
    @SerializedName("products") val products: List<CartProductItem>
)

data class CartProductItem(
    @SerializedName("productId") val productId: Int,
    @SerializedName("quantity")  val quantity: Int
)

data class OrderCartResponse(
    @SerializedName("id")       val id: Int,
    @SerializedName("userId")   val userId: Int,
    @SerializedName("date")     val date: String,
    @SerializedName("products") val products: List<CartProductItem>?
)
