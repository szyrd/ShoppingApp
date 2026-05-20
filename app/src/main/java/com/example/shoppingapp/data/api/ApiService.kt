package com.example.shoppingapp.data.api

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

interface ApiService {

    /** Fetch up to [limit] products from the store catalog. */
    @GET("products")
    suspend fun getProducts(
        @Query("limit") limit: Int = 20
    ): List<FakeStoreProductDto>

    /** Fetch available category names. */
    @GET("products/categories")
    suspend fun getCategories(): List<String>

    /**
     * Submit an order cart.
     * Returns the created cart object (fakestoreapi always returns HTTP 200
     * with a JSON body; wrapped in Response<> so we can inspect the status code).
     */
    @POST("carts")
    suspend fun createOrderCart(
        @Body request: OrderCartRequest
    ): Response<OrderCartResponse>
}
