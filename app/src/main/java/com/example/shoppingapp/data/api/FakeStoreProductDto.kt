package com.example.shoppingapp.data.api

import com.example.shoppingapp.data.Product
import com.google.gson.annotations.SerializedName

data class FakeStoreProductDto(
    @SerializedName("id")          val id: Int,
    @SerializedName("title")       val title: String,
    @SerializedName("price")       val price: Double,
    @SerializedName("description") val description: String,
    @SerializedName("category")    val category: String,
    @SerializedName("image")       val image: String,
    @SerializedName("rating")      val rating: FakeStoreRating? = null
)

data class FakeStoreRating(
    @SerializedName("rate")  val rate: Double,
    @SerializedName("count") val count: Int
)

fun FakeStoreProductDto.toProduct() = Product(
    productId   = id,
    name        = title,
    description = description,
    price       = price,
    imageUrl    = image,
    category    = category
)
