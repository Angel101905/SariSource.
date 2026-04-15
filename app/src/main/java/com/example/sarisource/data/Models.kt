package com.example.sarisource.data

import com.google.firebase.firestore.DocumentId

enum class ProductCategory {
    drinks, snacks, toiletries, hardware, canned_goods, condiments, household, personal_care, rice_essentials
}

enum class OrderStatus {
    pending, confirmed, preparing, shipped, delivered, cancelled
}

data class Supplier(
    @DocumentId val id: String = "",
    val business_name: String = "",
    val owner_email: String = "",
    val logo_url: String = "",
    val description: String = "",
    val location: String = "",
    val rating: Double = 0.0,
    val total_orders: Long = 0,
    val verified: Boolean = false,
    val delivery_areas: List<String> = emptyList(),
    val delivery_time: String = "",
    val created_at: Long = System.currentTimeMillis()
)

data class Product(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = ProductCategory.snacks.name,
    val image_url: String = "",
    val images: List<String> = emptyList(),
    val unit: String = "",
    val min_order_qty: Long = 1,
    val created_at: Long = System.currentTimeMillis()
)

data class SupplierProduct(
    @DocumentId val id: String = "",
    val supplier_id: String = "",
    val product_id: String = "",
    val price: Double = 0.0,
    val bulk_price: Double = 0.0,
    val bulk_min_qty: Long = 0,
    val stock_qty: Long = 0,
    val in_stock: Boolean = true,
    val promo_label: String = ""
)

data class OrderItem(
    val product_id: String = "",
    val product_name: String = "",
    val quantity: Long = 1,
    val unit_price: Double = 0.0,
    val subtotal: Double = 0.0
)

data class Order(
    @DocumentId val id: String = "",
    val buyer_email: String = "",
    val supplier_id: String = "",
    val status: String = OrderStatus.pending.name,
    val items: List<OrderItem> = emptyList(),
    val total_amount: Double = 0.0,
    val delivery_address: String = "",
    val notes: String = "",
    val estimated_delivery: String = "",
    val created_at: Long = System.currentTimeMillis()
)

data class CartItem(
    @DocumentId val id: String = "",
    val buyer_email: String = "",
    val supplier_product_id: String = "",
    val supplier_id: String = "",
    val product_id: String = "",
    val product_name: String = "",
    val supplier_name: String = "",
    val quantity: Long = 1,
    val unit_price: Double = 0.0
)

data class ProductCard(
    val product: Product = Product(),
    val supplierName: String = "",
    val startingPrice: Double = 0.0,
    val supplierCount: Int = 0,
    val bestRating: Double = 0.0,
    val promoLabel: String = ""
)

data class ProductOffer(
    val supplier: Supplier = Supplier(),
    val supplierProduct: SupplierProduct = SupplierProduct()
)

data class UserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val full_name: String = "",
    val phone: String = "",
    val location: String = "",
    val onboarding_completed: Boolean = false,
    val created_at: Long = System.currentTimeMillis()
)
