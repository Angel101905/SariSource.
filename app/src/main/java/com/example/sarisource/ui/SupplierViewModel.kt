package com.example.sarisource.ui

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.sarisource.core.UiState
import com.example.sarisource.data.AuthRepository
import com.example.sarisource.data.FirestoreRepository
import com.example.sarisource.data.Order
import com.example.sarisource.data.Supplier
import com.example.sarisource.data.SupplierProduct
import kotlinx.coroutines.launch

class SupplierViewModel(
    private val repo: FirestoreRepository = FirestoreRepository(),
    private val auth: AuthRepository = AuthRepository()
) : ViewModel() {
    private val _supplier = MutableLiveData<UiState<Supplier>>(UiState.Loading)
    val supplier: LiveData<UiState<Supplier>> = _supplier

    private val _inventory = MutableLiveData<UiState<List<Pair<com.example.sarisource.data.Product, SupplierProduct>>>>(UiState.Loading)
    val inventory: LiveData<UiState<List<Pair<com.example.sarisource.data.Product, SupplierProduct>>>> = _inventory

    private val _orders = MutableLiveData<UiState<List<Order>>>(UiState.Loading)
    val orders: LiveData<UiState<List<Order>>> = _orders

    private val _message = MutableLiveData<String>()
    val message: LiveData<String> = _message

    var initialOrderFilter: String? = null

    fun loadSupplier() {
        val email = auth.currentEmail() ?: return
        viewModelScope.launch {
            _supplier.value = UiState.Loading
            runCatching { repo.getSupplierByOwner(email) }
                .onSuccess {
                    if (it == null) _supplier.value = UiState.Error("No linked supplier record for this account")
                    else _supplier.value = UiState.Success(it)
                }
                .onFailure { _supplier.value = UiState.Error(it.message ?: "Failed loading supplier") }
        }
    }

    fun loadInventory() {
        val sup = (supplier.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _inventory.value = UiState.Loading
            runCatching { repo.getSupplierProductsBySupplier(sup.id) }
                .onSuccess { _inventory.value = UiState.Success(it) }
                .onFailure { _inventory.value = UiState.Error(it.message ?: "Failed loading inventory") }
        }
    }

    fun loadOrders(status: String? = null) {
        val sup = (supplier.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _orders.value = UiState.Loading
            runCatching { repo.getSupplierOrders(sup.id, status) }
                .onSuccess { _orders.value = UiState.Success(it) }
                .onFailure { _orders.value = UiState.Error(it.message ?: "Failed loading orders") }
        }
    }

    fun advanceStatus(order: Order) {
        val next = when (order.status) {
            "pending" -> "confirmed"
            "confirmed" -> "preparing"
            "preparing" -> "shipped"
            "shipped" -> "delivered"
            else -> order.status
        }
        if (next == order.status) return
        viewModelScope.launch {
            runCatching { repo.updateOrderStatus(order.id, next) }
                .onSuccess {
                    _message.value = "Order updated to $next"
                    loadOrders()
                    loadInventory()
                }
                .onFailure { _message.value = it.message ?: "Status update failed" }
        }
    }

    fun cancelOrder(orderId: String) {
        viewModelScope.launch {
            runCatching { repo.updateOrderStatus(orderId, "cancelled") }
                .onSuccess {
                    _message.value = "Order cancelled"
                    loadOrders()
                    loadInventory()
                }
                .onFailure { _message.value = it.message ?: "Cancellation failed" }
        }
    }

    fun bulkUpdate(orderIds: List<String>, status: String) {
        if (orderIds.isEmpty()) return
        viewModelScope.launch {
            runCatching { repo.bulkUpdateOrderStatus(orderIds, status) }
                .onSuccess {
                    _message.value = "Updated ${orderIds.size} orders"
                    loadOrders()
                    loadInventory()
                }
                .onFailure { _message.value = it.message ?: "Bulk update failed" }
        }
    }

    fun updateStatus(orderId: String, newStatus: String) {
        viewModelScope.launch {
            runCatching { repo.updateOrderStatus(orderId, newStatus) }
                .onSuccess {
                    _message.value = "Order updated to $newStatus"
                    loadOrders()
                    loadInventory()
                }
                .onFailure { _message.value = it.message ?: "Status update failed" }
        }
    }

    fun upsertProduct(sp: SupplierProduct) {
        viewModelScope.launch {
            runCatching { repo.upsertSupplierProduct(sp) }
                .onSuccess {
                    _message.value = if (sp.id.isBlank()) "Product added" else "Product updated"
                    loadInventory()
                }
                .onFailure { _message.value = it.message ?: "Save failed" }
        }
    }

    fun deleteProduct(spId: String) {
        viewModelScope.launch {
            runCatching { repo.deleteSupplierProduct(spId) }
                .onSuccess {
                    _message.value = "Product removed from inventory"
                    loadInventory()
                }
                .onFailure { _message.value = it.message ?: "Delete failed" }
        }
    }
}
