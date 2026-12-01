package com.example.mynotes.data.repo

import com.example.mynotes.data.remote.ProductsApi
import com.example.mynotes.data.remote.RemoteProduct
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ExternalProduct(
    val id: Int,
    val title: String,
    val category: String,
    val brand: String,
    val price: Double,
    val rating: Double,
    val thumbnail: String
)

class ExternalProductRepository(private val api: ProductsApi) {

    suspend fun fetchProducts(limit: Int = 30): Result<List<ExternalProduct>> = withContext(Dispatchers.IO) {
        try {
            Result.success(api.getProducts(limit).products.map { it.toExternal() })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun RemoteProduct.toExternal() = ExternalProduct(
        id = id,
        title = title,
        category = category,
        brand = brand ?: "Без бренда",
        price = price,
        rating = rating,
        thumbnail = thumbnail
    )
}