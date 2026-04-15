package com.example.sarisource.data

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.tasks.await

class FirestoreRepository {
    private fun requireDb(): FirebaseFirestore {
        return runCatching { FirebaseFirestore.getInstance() }
            .getOrElse { error("Firebase Firestore is not configured. Add app/google-services.json and rebuild.") }
    }

    suspend fun getUserProfile(email: String, uid: String? = null): UserProfile? {
        val db = requireDb()
        val byEmail = db.collection("UserProfile")
            .whereEqualTo("email", email)
            .limit(1)
            .get()
            .await()
        val found = byEmail.toObjects(UserProfile::class.java).firstOrNull()
        if (found != null) {
            return found.copy(id = byEmail.documents.first().id)
        }
        if (!uid.isNullOrBlank()) {
            val byUid = db.collection("UserProfile")
                .whereEqualTo("uid", uid)
                .limit(1)
                .get()
                .await()
            val uidFound = byUid.toObjects(UserProfile::class.java).firstOrNull()
            if (uidFound != null) return uidFound.copy(id = byUid.documents.first().id)
        }
        return null
    }

    suspend fun saveUserProfile(profile: UserProfile) {
        val db = requireDb()
        if (profile.id.isNotBlank()) {
            db.collection("UserProfile").document(profile.id).set(profile).await()
            return
        }
        val existing = getUserProfile(profile.email, profile.uid)
        if (existing != null && existing.id.isNotBlank()) {
            db.collection("UserProfile").document(existing.id).set(profile).await()
        } else {
            db.collection("UserProfile").add(profile).await()
        }
    }

    suspend fun markOnboardingCompleted(email: String, uid: String?) {
        val profile = getUserProfile(email, uid) ?: return
        if (profile.id.isNotBlank()) {
            requireDb().collection("UserProfile").document(profile.id)
                .update("onboarding_completed", true).await()
        }
    }

    suspend fun getSuppliers(): List<Supplier> =
        requireDb().collection("Supplier").get().await().toObjects(Supplier::class.java)

    suspend fun getProducts(): List<Product> =
        requireDb().collection("Product").get().await().toObjects(Product::class.java)

    suspend fun getSupplierProducts(): List<SupplierProduct> =
        requireDb().collection("SupplierProduct").get().await().toObjects(SupplierProduct::class.java)

    suspend fun getSupplierByOwner(email: String): Supplier? {
        val docs = requireDb().collection("Supplier").whereEqualTo("owner_email", email).get().await()
        return docs.toObjects(Supplier::class.java).firstOrNull()
    }

    suspend fun getSupplierById(id: String): Supplier? {
        val doc = requireDb().collection("Supplier").document(id).get().await()
        return doc.toObject(Supplier::class.java)
    }

    suspend fun getOrderById(id: String): Order? {
        val doc = requireDb().collection("Order").document(id).get().await()
        return doc.toObject(Order::class.java)
    }

    suspend fun getProductById(id: String): Product? {
        val doc = requireDb().collection("Product").document(id).get().await()
        return doc.toObject(Product::class.java)
    }

    suspend fun getProductCards(
        category: String? = null,
        query: String = "",
        sortBy: String = "name"
    ): List<ProductCard> = coroutineScope {
        val products = getProducts().filter {
            (category.isNullOrBlank() || it.category == category) &&
                (query.isBlank() || it.name.contains(query, ignoreCase = true))
        }
        val suppliers = getSuppliers().associateBy { it.id }
        val supplierProducts = getSupplierProducts()
        val mapped = products.map { product ->
            async {
                val offers = supplierProducts.filter { it.product_id == product.id }
                val startPrice = offers.minOfOrNull { it.price } ?: 0.0
                val ratings = offers.mapNotNull { suppliers[it.supplier_id]?.rating }
                val bestOffer = offers.minByOrNull { it.price }
                ProductCard(
                    product = product,
                    supplierName = bestOffer?.supplier_id?.let { suppliers[it]?.business_name }.orEmpty(),
                    startingPrice = startPrice,
                    supplierCount = offers.size,
                    bestRating = ratings.maxOrNull() ?: 0.0,
                    promoLabel = offers.firstOrNull { it.promo_label.isNotBlank() }?.promo_label.orEmpty()
                )
            }
        }.awaitAll()
        when (sortBy) {
            "price" -> mapped.sortedBy { it.startingPrice }
            else -> mapped.sortedBy { it.product.name.lowercase() }
        }
    }

    suspend fun getProductOffers(productId: String): List<ProductOffer> {
        val suppliers = getSuppliers().associateBy { it.id }
        val offers = getSupplierProducts().filter { it.product_id == productId }
        return offers.mapNotNull { sp ->
            suppliers[sp.supplier_id]?.let { ProductOffer(it, sp) }
        }.sortedBy { it.supplierProduct.price }
    }

    suspend fun getSupplierProductsBySupplier(supplierId: String): List<Pair<Product, SupplierProduct>> {
        val products = getProducts().associateBy { it.id }
        return getSupplierProducts()
            .filter { it.supplier_id == supplierId }
            .mapNotNull { sp -> products[sp.product_id]?.let { it to sp } }
    }

    suspend fun getCartItems(email: String): List<CartItem> =
        requireDb().collection("CartItem")
            .whereEqualTo("buyer_email", email)
            .get()
            .await()
            .toObjects(CartItem::class.java)

    suspend fun addToCart(item: CartItem) {
        val existing = requireDb().collection("CartItem")
            .whereEqualTo("buyer_email", item.buyer_email)
            .whereEqualTo("supplier_product_id", item.supplier_product_id)
            .get()
            .await()
        val existingItem = existing.toObjects(CartItem::class.java).firstOrNull()
        if (existingItem == null) {
            requireDb().collection("CartItem").add(item).await()
        } else {
            requireDb().collection("CartItem").document(existing.documents.first().id)
                .update("quantity", existingItem.quantity + item.quantity)
                .await()
        }
    }

    suspend fun updateCartQuantity(cartItemId: String, quantity: Long) {
        requireDb().collection("CartItem").document(cartItemId).update("quantity", quantity).await()
    }

    suspend fun deleteCartItem(cartItemId: String) {
        requireDb().collection("CartItem").document(cartItemId).delete().await()
    }

    suspend fun placeCodOrders(
        email: String,
        deliveryAddress: String,
        notes: String
    ) {
        val items = getCartItems(email)
        val bySupplier = items.groupBy { it.supplier_id }
        bySupplier.forEach { (supplierId, supplierItems) ->
            val orderItems = supplierItems.map {
                OrderItem(
                    product_id = it.product_id,
                    product_name = it.product_name,
                    quantity = it.quantity,
                    unit_price = it.unit_price,
                    subtotal = it.unit_price * it.quantity
                )
            }
            val total = orderItems.sumOf { it.subtotal }
            val order = Order(
                buyer_email = email,
                supplier_id = supplierId,
                status = OrderStatus.pending.name,
                items = orderItems,
                total_amount = total,
                delivery_address = deliveryAddress,
                notes = notes,
                estimated_delivery = "1-3 days",
                created_at = System.currentTimeMillis()
            )
            requireDb().collection("Order").add(order).await()
        }
        items.forEach { requireDb().collection("CartItem").document(it.id).delete().await() }
    }

    suspend fun getBuyerOrders(email: String): List<Order> =
        requireDb().collection("Order")
            .whereEqualTo("buyer_email", email)
            .get()
            .await()
            .toObjects(Order::class.java)
            .sortedByDescending { it.created_at }

    suspend fun getSupplierOrders(
        supplierId: String,
        status: String?
    ): List<Order> {
        var query = requireDb().collection("Order").whereEqualTo("supplier_id", supplierId)
        if (!status.isNullOrBlank() && status != "all") {
            query = query.whereEqualTo("status", status)
        }
        return query.get().await().toObjects(Order::class.java).sortedByDescending { it.created_at }
    }

    suspend fun updateOrderStatus(orderId: String, newStatus: String) {
        val db = requireDb()
        val orderRef = db.collection("Order").document(orderId)
        val snap = orderRef.get().await()
        val order = snap.toObject(Order::class.java) ?: return
        val orderWithId = if (order.id.isBlank()) order.copy(id = orderId) else order

        val forwardFromPending = setOf("confirmed", "preparing", "shipped", "delivered")
        if (order.status == "pending" && newStatus in forwardFromPending) {
            decrementSupplierInventoryForOrder(orderWithId)
        }

        orderRef.update("status", newStatus).await()
    }

    /**
     * When an order leaves [pending] toward fulfillment, subtract line quantities from the supplier's
     * matching [SupplierProduct] rows (same behavior as the web supplier portal).
     */
    private suspend fun decrementSupplierInventoryForOrder(order: Order) {
        val db = requireDb()
        for (item in order.items) {
            val spSnap = db.collection("SupplierProduct")
                .whereEqualTo("supplier_id", order.supplier_id)
                .whereEqualTo("product_id", item.product_id)
                .limit(1)
                .get()
                .await()
            val doc = spSnap.documents.firstOrNull() ?: continue
            val sp = doc.toObject(SupplierProduct::class.java) ?: continue
            val newQty = (sp.stock_qty - item.quantity).coerceAtLeast(0)
            doc.reference.update(
                mapOf(
                    "stock_qty" to newQty,
                    "in_stock" to (newQty > 0),
                ),
            ).await()
        }
    }

    suspend fun bulkUpdateOrderStatus(orderIds: List<String>, status: String) {
        orderIds.forEach { updateOrderStatus(it, status) }
    }

    suspend fun upsertSupplierProduct(sp: SupplierProduct) {
        if (sp.id.isBlank()) requireDb().collection("SupplierProduct").add(sp).await()
        else requireDb().collection("SupplierProduct").document(sp.id).set(sp).await()
    }

    suspend fun deleteSupplierProduct(id: String) {
        requireDb().collection("SupplierProduct").document(id).delete().await()
    }

    suspend fun seedDemoData() {
        val db = requireDb()
        val batch = db.batch()
        val now = System.currentTimeMillis()

        val suppliers = listOf(
            mapOf(
                "id" to "sup_metro_wholesale",
                "business_name" to "Metro Wholesale Distributors",
                "owner_email" to "supplier.metro@sarisource.app",
                "logo_url" to "",
                "description" to "Leading wholesale distributor of beverages and snacks in Metro Manila.",
                "location" to "Quezon City",
                "rating" to 4.8,
                "total_orders" to 320L,
                "verified" to true,
                "delivery_areas" to listOf("Quezon City", "Manila", "Cebu"),
                "delivery_time" to "1-2 days",
                "created_at" to now
            ),
            mapOf(
                "id" to "sup_luzminda",
                "business_name" to "LuzMinda Trading Co.",
                "owner_email" to "supplier.luzminda@sarisource.app",
                "logo_url" to "",
                "description" to "Trusted canned goods and household supplier.",
                "location" to "Manila",
                "rating" to 4.6,
                "total_orders" to 210L,
                "verified" to true,
                "delivery_areas" to listOf("Manila", "Makati", "Pasig"),
                "delivery_time" to "1-3 days",
                "created_at" to now
            ),
            mapOf(
                "id" to "sup_metro_manila",
                "business_name" to "Metro Manila Distributors",
                "owner_email" to "supplier.mmd@sarisource.app",
                "logo_url" to "",
                "description" to "Largest FMCG distributor in Metro Manila.",
                "location" to "Quezon City",
                "rating" to 4.8,
                "total_orders" to 12540L,
                "verified" to true,
                "delivery_areas" to listOf("Quezon City", "Taguig", "Paranaque"),
                "delivery_time" to "1-2 days",
                "created_at" to now
            )
        )
        suppliers.forEach { s ->
            val id = s["id"] as String
            batch.set(db.collection("Supplier").document(id), s - "id")
        }

        val products = listOf(
            mapOf(
                "id" to "prod_coke_15",
                "name" to "Coca-Cola 1.5L",
                "description" to "Classic soft drink, 1.5 liter bottle.",
                "category" to "drinks",
                "image_url" to "https://images.unsplash.com/photo-1554866585-cd94860890b7",
                "unit" to "bottle",
                "min_order_qty" to 1L,
                "created_at" to now
            ),
            mapOf(
                "id" to "prod_lucky_me",
                "name" to "Lucky Me Instant Noodles",
                "description" to "Instant noodles, chicken flavor.",
                "category" to "snacks",
                "image_url" to "https://images.unsplash.com/photo-1612929633738-8fe44f7ec841",
                "unit" to "pack",
                "min_order_qty" to 1L,
                "created_at" to now
            ),
            mapOf(
                "id" to "prod_safeguard",
                "name" to "Safeguard Soap Bar",
                "description" to "Antibacterial soap bar.",
                "category" to "personal_care",
                "image_url" to "https://images.unsplash.com/photo-1584305574647-acf8069a3d23",
                "unit" to "bar",
                "min_order_qty" to 1L,
                "created_at" to now
            ),
            mapOf(
                "id" to "prod_argentina",
                "name" to "Argentina Corned Beef 260g",
                "description" to "Premium canned corned beef.",
                "category" to "canned_goods",
                "image_url" to "https://images.unsplash.com/photo-1615485737651-8f4f97c7e05e",
                "unit" to "can",
                "min_order_qty" to 1L,
                "created_at" to now
            ),
            mapOf(
                "id" to "prod_century_tuna",
                "name" to "Century Tuna Flakes",
                "description" to "Premium tuna flakes in oil, 180g can.",
                "category" to "canned_goods",
                "image_url" to "https://images.unsplash.com/photo-1584473457406-6240486418e9",
                "unit" to "can",
                "min_order_qty" to 1L,
                "created_at" to now
            )
        )
        products.forEach { p ->
            val id = p["id"] as String
            batch.set(db.collection("Product").document(id), p - "id")
        }

        val supplierProducts = listOf(
            mapOf(
                "id" to "sp_coke_metro",
                "supplier_id" to "sup_metro_wholesale",
                "product_id" to "prod_coke_15",
                "price" to 42.0,
                "bulk_price" to 38.0,
                "bulk_min_qty" to 48L,
                "stock_qty" to 500L,
                "in_stock" to true,
                "promo_label" to "Buy 48 Get 4 Free"
            ),
            mapOf(
                "id" to "sp_lucky_metro",
                "supplier_id" to "sup_metro_wholesale",
                "product_id" to "prod_lucky_me",
                "price" to 12.5,
                "bulk_price" to 10.0,
                "bulk_min_qty" to 60L,
                "stock_qty" to 1000L,
                "in_stock" to true,
                "promo_label" to "Bulk Deal"
            ),
            mapOf(
                "id" to "sp_argentina_luzminda",
                "supplier_id" to "sup_luzminda",
                "product_id" to "prod_argentina",
                "price" to 55.0,
                "bulk_price" to 50.0,
                "bulk_min_qty" to 48L,
                "stock_qty" to 300L,
                "in_stock" to true,
                "promo_label" to ""
            ),
            mapOf(
                "id" to "sp_tuna_luzminda",
                "supplier_id" to "sup_luzminda",
                "product_id" to "prod_century_tuna",
                "price" to 28.0,
                "bulk_price" to 24.0,
                "bulk_min_qty" to 48L,
                "stock_qty" to 400L,
                "in_stock" to true,
                "promo_label" to "Best Price"
            ),
            mapOf(
                "id" to "sp_safeguard_mmd",
                "supplier_id" to "sup_metro_manila",
                "product_id" to "prod_safeguard",
                "price" to 22.0,
                "bulk_price" to 20.0,
                "bulk_min_qty" to 72L,
                "stock_qty" to 250L,
                "in_stock" to true,
                "promo_label" to ""
            )
        )
        supplierProducts.forEach { sp ->
            val id = sp["id"] as String
            batch.set(db.collection("SupplierProduct").document(id), sp - "id")
        }

        val order = mapOf(
            "buyer_email" to "test@sarisource.app",
            "supplier_id" to "sup_metro_wholesale",
            "status" to "pending",
            "items" to listOf(
                mapOf(
                    "product_id" to "prod_lucky_me",
                    "product_name" to "Lucky Me Instant Noodles",
                    "quantity" to 2L,
                    "unit_price" to 12.5,
                    "subtotal" to 25.0
                ),
                mapOf(
                    "product_id" to "prod_coke_15",
                    "product_name" to "Coca-Cola 1.5L",
                    "quantity" to 1L,
                    "unit_price" to 42.0,
                    "subtotal" to 42.0
                )
            ),
            "total_amount" to 67.0,
            "delivery_address" to "Quezon City, Metro Manila",
            "notes" to "Please deliver in the afternoon.",
            "estimated_delivery" to "1-2 days",
            "created_at" to now
        )
        batch.set(db.collection("Order").document("ord_demo_001"), order)

        val cartItem = mapOf(
            "buyer_email" to "test@sarisource.app",
            "supplier_product_id" to "sp_tuna_luzminda",
            "supplier_id" to "sup_luzminda",
            "product_id" to "prod_century_tuna",
            "product_name" to "Century Tuna Flakes",
            "supplier_name" to "LuzMinda Trading Co.",
            "quantity" to 1L,
            "unit_price" to 28.0
        )
        batch.set(db.collection("CartItem").document("cart_demo_001"), cartItem)

        batch.commit().await()
    }
}
