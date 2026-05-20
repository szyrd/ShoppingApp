package com.example.shoppingapp.data

import android.content.Context
import android.util.Log
import com.example.shoppingapp.data.api.RetrofitClient
import com.example.shoppingapp.data.api.toProduct
import kotlinx.serialization.json.Json
import kotlinx.serialization.decodeFromString

object ProductRepository {

    private const val TAG = "ProductRepository"

    /**
     * Loads products with an API-first strategy:
     *  1. Try fetching from fakestoreapi.com via Retrofit
     *  2. On any network error, fall back to bundled products.json
     *
     * In both cases the result is inserted into Room for offline access.
     */
    suspend fun loadProducts(context: Context, dao: ProductDao): List<Product> {
        return try {
            Log.d(TAG, "Fetching products from API…")
            val dtos      = RetrofitClient.apiService.getProducts(limit = 20)
            val products  = dtos.map { it.toProduct() }
            dao.insertAll(products)
            Log.d(TAG, "Fetched ${products.size} products from API")
            products
        } catch (e: Exception) {
            Log.w(TAG, "API unavailable, falling back to local JSON: ${e.message}")
            loadProductsFromJson(context).also { dao.insertAll(it) }
        }
    }

    /** Load the bundled asset catalog synchronously (fallback / offline). */
    fun loadProductsFromJson(context: Context): List<Product> {
        val json = context.assets.open("products.json").bufferedReader().use { it.readText() }
        return Json.decodeFromString(json)
    }
}
