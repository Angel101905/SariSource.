package com.example.sarisource.ui

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.sarisource.core.UiState
import com.example.sarisource.data.AuthRepository
import com.example.sarisource.data.CartItem
import com.example.sarisource.data.FirestoreRepository
import com.example.sarisource.data.Order
import com.example.sarisource.data.Product
import com.example.sarisource.data.ProductCard
import com.example.sarisource.data.ProductOffer
import com.example.sarisource.data.Supplier
import kotlinx.coroutines.launch

class RetailerViewModel(
    private val repo: FirestoreRepository = FirestoreRepository(),
    private val auth: AuthRepository = AuthRepository()
) : ViewModel() {
    private val _productCards = MutableLiveData<UiState<List<ProductCard>>>(UiState.Loading)
    val productCards: LiveData<UiState<List<ProductCard>>> = _productCards

    private val _suppliers = MutableLiveData<UiState<List<Supplier>>>(UiState.Loading)
    val suppliers: LiveData<UiState<List<Supplier>>> = _suppliers

    private val _offers = MutableLiveData<UiState<List<ProductOffer>>>(UiState.Idle)
    val offers: LiveData<UiState<List<ProductOffer>>> = _offers

    private val _productDetail = MutableLiveData<UiState<Product>>(UiState.Idle)
    val productDetail: LiveData<UiState<Product>> = _productDetail

    private val _cartItems = MutableLiveData<UiState<List<CartItem>>>(UiState.Loading)
    val cartItems: LiveData<UiState<List<CartItem>>> = _cartItems

    private val _orders = MutableLiveData<UiState<List<Order>>>(UiState.Loading)
    val orders: LiveData<UiState<List<Order>>> = _orders

    private val _message = MutableLiveData<String>()
    val message: LiveData<String> = _message

    fun loadHome() {
        loadProducts()
        loadSuppliers()
    }

    fun loadProducts(category: String? = null, query: String = "", sortBy: String = "name") {
        viewModelScope.launch {
            _productCards.value = UiState.Loading
            runCatching { repo.getProductCards(category, query, sortBy) }
                .onSuccess { _productCards.value = UiState.Success(it) }
                .onFailure { _productCards.value = UiState.Error(it.message ?: "Failed loading products") }
        }
    }

    fun loadSuppliers() {
        viewModelScope.launch {
            _suppliers.value = UiState.Loading
            runCatching { repo.getSuppliers().sortedByDescending { it.rating } }
                .onSuccess { _suppliers.value = UiState.Success(it) }
                .onFailure { _suppliers.value = UiState.Error(it.message ?: "Failed loading suppliers") }
        }
    }

    fun loadOffers(productId: String) {
        viewModelScope.launch {
            _offers.value = UiState.Loading
            runCatching { repo.getProductOffers(productId) }
                .onSuccess { _offers.value = UiState.Success(it) }
                .onFailure { _offers.value = UiState.Error(it.message ?: "Failed loading offers") }
        }
    }

    fun loadProductById(productId: String) {
        viewModelScope.launch {
            _productDetail.value = UiState.Loading
            runCatching { repo.getProductById(productId) }
                .onSuccess { p ->
                    if (p == null) {
                        _productDetail.value = UiState.Error("Product not found")
                    } else {
                        _productDetail.value = UiState.Success(p)
                    }
                }
                .onFailure { _productDetail.value = UiState.Error(it.message ?: "Failed loading product") }
        }
    }

    fun addToCart(item: CartItem) {
        viewModelScope.launch {
            runCatching { repo.addToCart(item) }
                .onSuccess {
                    _message.value = "Added to cart"
                    loadCart()
                }
                .onFailure { _message.value = it.message ?: "Unable to add to cart" }
        }
    }

    fun loadCart() {
        val email = auth.currentEmail() ?: return
        viewModelScope.launch {
            _cartItems.value = UiState.Loading
            runCatching { repo.getCartItems(email) }
                .onSuccess { _cartItems.value = UiState.Success(it) }
                .onFailure { _cartItems.value = UiState.Error(it.message ?: "Failed loading cart") }
        }
    }

    fun updateCartQuantity(id: String, qty: Long) {
        viewModelScope.launch {
            runCatching { repo.updateCartQuantity(id, qty) }
                .onSuccess { loadCart() }
                .onFailure { _message.value = it.message ?: "Failed to update cart" }
        }
    }

    fun deleteCartItem(id: String) {
        viewModelScope.launch {
            runCatching { repo.deleteCartItem(id) }
                .onSuccess { loadCart() }
                .onFailure { _message.value = it.message ?: "Failed to remove cart item" }
        }
    }

    fun placeOrderCod(address: String, notes: String) {
        val email = auth.currentEmail() ?: return
        viewModelScope.launch {
            runCatching { repo.placeCodOrders(email, address, notes) }
                .onSuccess {
                    _message.value = "Order placed successfully"
                    loadCart()
                    loadOrders()
                }
                .onFailure { _message.value = it.message ?: "Failed placing order" }
        }
    }

    fun loadOrders() {
        val email = auth.currentEmail() ?: return
        viewModelScope.launch {
            _orders.value = UiState.Loading
            runCatching { repo.getBuyerOrders(email) }
                .onSuccess { _orders.value = UiState.Success(it) }
                .onFailure { _orders.value = UiState.Error(it.message ?: "Failed loading orders") }
        }
    }

    private val _trackingOrder = MutableLiveData<UiState<Order>>(UiState.Idle)
    val trackingOrder: LiveData<UiState<Order>> = _trackingOrder

    private val _trackingSupplier = MutableLiveData<UiState<Supplier>>(UiState.Idle)
    val trackingSupplier: LiveData<UiState<Supplier>> = _trackingSupplier

    fun loadOrderTracking(orderId: String) {
        viewModelScope.launch {
            _trackingOrder.value = UiState.Loading
            runCatching { repo.getOrderById(orderId) }
                .onSuccess { order ->
                    if (order == null) {
                        _trackingOrder.value = UiState.Error("Order not found")
                        return@launch
                    }
                    _trackingOrder.value = UiState.Success(order)
                    runCatching { repo.getSupplierById(order.supplier_id) }
                        .onSuccess { supplier ->
                            if (supplier != null) _trackingSupplier.value = UiState.Success(supplier)
                        }
                }
                .onFailure { _trackingOrder.value = UiState.Error(it.message ?: "Failed loading order") }
        }
    }
}
