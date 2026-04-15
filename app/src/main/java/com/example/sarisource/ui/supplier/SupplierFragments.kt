package com.example.sarisource.ui.supplier

import android.app.AlertDialog
import android.app.Dialog
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.sarisource.R
import com.example.sarisource.core.Formatters
import com.example.sarisource.core.UiState
import com.example.sarisource.data.OrderStatus
import com.example.sarisource.data.Product
import com.example.sarisource.data.SupplierProduct
import com.example.sarisource.ui.InventoryAdapter
import com.example.sarisource.ui.OrderAdapter
import com.example.sarisource.ui.SupplierViewModel
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.snackbar.Snackbar

class SupplierDashboardFragment : Fragment() {
    private val vm: SupplierViewModel by activityViewModels()
    private var lowStockItems: List<Pair<Product, SupplierProduct>> = emptyList()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, s: Bundle?): View =
        inflater.inflate(R.layout.fragment_supplier_dashboard, container, false)

    override fun onViewCreated(view: View, s: Bundle?) {
        val tvName = view.findViewById<TextView>(R.id.tvSupplierName)
        val tvRevenue = view.findViewById<TextView>(R.id.tvRevenue)
        val tvTotalOrders = view.findViewById<TextView>(R.id.tvTotalOrders)
        val tvPending = view.findViewById<TextView>(R.id.tvPending)
        val tvLowStock = view.findViewById<TextView>(R.id.tvLowStock)
        val chartContainer = view.findViewById<LinearLayout>(R.id.chartContainer)
        val bestSellersContainer = view.findViewById<LinearLayout>(R.id.bestSellersContainer)
        val btnManageInventory = view.findViewById<View>(R.id.btnManageInventory)
        val cardPending = view.findViewById<MaterialCardView>(R.id.cardPending)
        val cardLowStock = view.findViewById<MaterialCardView>(R.id.cardLowStock)

        btnManageInventory.setOnClickListener {
            activity?.findViewById<BottomNavigationView>(R.id.bottomNav)?.selectedItemId = R.id.nav_inventory
        }

        cardPending.setOnClickListener {
            vm.initialOrderFilter = "pending"
            activity?.findViewById<BottomNavigationView>(R.id.bottomNav)?.selectedItemId = R.id.nav_supplier_orders
        }

        cardLowStock.setOnClickListener {
            showLowStockDialog()
        }

        vm.supplier.observe(viewLifecycleOwner) {
            when (it) {
                is UiState.Success -> {
                    tvName.text = it.data.business_name
                    vm.loadInventory()
                    vm.loadOrders()
                }
                is UiState.Error -> tvName.text = it.message
                else -> Unit
            }
        }

        vm.inventory.observe(viewLifecycleOwner) {
            if (it is UiState.Success) {
                lowStockItems = it.data.filter { p -> p.second.stock_qty < 10 }
                tvLowStock.text = lowStockItems.size.toString()

                val totalRevenue = it.data.sumOf { p -> p.second.price * p.second.stock_qty / 5.0 }
                tvRevenue.text = Formatters.php(totalRevenue)

                val top = it.data.sortedByDescending { p -> p.second.price * p.second.stock_qty }
                    .take(5)
                buildBestSellers(bestSellersContainer, top)
            }
        }

        vm.orders.observe(viewLifecycleOwner) {
            if (it is UiState.Success) {
                tvTotalOrders.text = it.data.size.toString()
                val pendingCount = it.data.count { o -> o.status == OrderStatus.pending.name }
                tvPending.text = pendingCount.toString()
                buildRevenueChart(chartContainer, it.data)
            }
        }
        vm.loadSupplier()
    }

    private fun dpToPx(dp: Float): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, dp, resources.displayMetrics
        ).toInt()
    }

    private fun buildRevenueChart(container: LinearLayout, orders: List<com.example.sarisource.data.Order>) {
        container.removeAllViews()
        val dayNames = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        val dayRevenue = DoubleArray(7)

        val delivered = orders.filter { it.status == "delivered" }
        delivered.forEach { order ->
            val dayIndex = ((order.created_at / (1000 * 60 * 60 * 24)) % 7).toInt()
            dayRevenue[dayIndex] += order.total_amount
        }

        val maxVal = dayRevenue.maxOrNull()?.coerceAtLeast(1.0) ?: 1.0
        val hasData = dayRevenue.any { it > 0 }
        val primaryColor = ContextCompat.getColor(requireContext(), R.color.ss_primary)
        val emptyBarColor = Color.parseColor("#F3F4F6")
        val mutedColor = ContextCompat.getColor(requireContext(), R.color.ss_muted)
        val maxBarHeightDp = 110f
        val minBarHeightDp = 6f
        val barWidthDp = 28f

        for (i in 0 until 7) {
            val col = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f).apply {
                    marginStart = dpToPx(3f)
                    marginEnd = dpToPx(3f)
                }
            }

            val barHeightDp = if (hasData && dayRevenue[i] > 0) {
                ((dayRevenue[i] / maxVal) * maxBarHeightDp).toFloat().coerceAtLeast(minBarHeightDp)
            } else {
                minBarHeightDp
            }

            val bar = View(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(dpToPx(barWidthDp), dpToPx(barHeightDp)).apply {
                    gravity = Gravity.CENTER_HORIZONTAL
                }
                background = ContextCompat.getDrawable(requireContext(), R.drawable.bg_bar_rounded)
                backgroundTintList = ColorStateList.valueOf(
                    if (dayRevenue[i] > 0) primaryColor else emptyBarColor
                )
            }

            val amountLabel = TextView(requireContext()).apply {
                text = if (dayRevenue[i] > 0) Formatters.php(dayRevenue[i]) else ""
                textSize = 9f
                setTextColor(primaryColor)
                gravity = Gravity.CENTER
                typeface = Typeface.DEFAULT_BOLD
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    gravity = Gravity.CENTER_HORIZONTAL
                    bottomMargin = dpToPx(3f)
                }
            }

            val barWrapper = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            }
            barWrapper.addView(amountLabel)
            barWrapper.addView(bar)

            val label = TextView(requireContext()).apply {
                text = dayNames[i]
                textSize = 11f
                setTextColor(mutedColor)
                gravity = Gravity.CENTER
                typeface = Typeface.DEFAULT
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = dpToPx(6f)
                }
            }
            col.addView(barWrapper)
            col.addView(label)
            container.addView(col)
        }
    }

    private fun buildBestSellers(container: LinearLayout, items: List<Pair<Product, SupplierProduct>>) {
        container.removeAllViews()
        val primaryColor = ContextCompat.getColor(requireContext(), R.color.ss_primary)
        val textColor = ContextCompat.getColor(requireContext(), R.color.ss_text)
        val mutedColor = ContextCompat.getColor(requireContext(), R.color.ss_muted)

        if (items.isEmpty()) {
            val empty = TextView(requireContext()).apply {
                text = "No products yet"
                textSize = 14f
                setTextColor(mutedColor)
                gravity = Gravity.CENTER
                setPadding(0, dpToPx(16f), 0, dpToPx(16f))
            }
            container.addView(empty)
            return
        }

        items.forEachIndexed { index, (product, sp) ->
            if (index > 0) {
                val divider = View(requireContext()).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(1f)
                    ).apply {
                        topMargin = dpToPx(10f)
                        bottomMargin = dpToPx(10f)
                    }
                    setBackgroundColor(Color.parseColor("#F3F4F6"))
                }
                container.addView(divider)
            }

            val row = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            }

            val rankBadge = TextView(requireContext()).apply {
                text = "${index + 1}"
                textSize = 12f
                setTextColor(primaryColor)
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                background = ContextCompat.getDrawable(requireContext(), R.drawable.bg_rank_badge)
                layoutParams = LinearLayout.LayoutParams(dpToPx(28f), dpToPx(28f))
            }

            val nameCol = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = dpToPx(12f)
                }
            }
            val tvName = TextView(requireContext()).apply {
                text = product.name
                textSize = 14f
                setTextColor(textColor)
                typeface = Typeface.DEFAULT_BOLD
                maxLines = 1
            }
            val tvUnits = TextView(requireContext()).apply {
                text = "${sp.stock_qty} units"
                textSize = 12f
                setTextColor(mutedColor)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dpToPx(1f) }
            }
            nameCol.addView(tvName)
            nameCol.addView(tvUnits)

            val tvRev = TextView(requireContext()).apply {
                text = Formatters.php(sp.price * sp.stock_qty / 5.0)
                textSize = 14f
                setTextColor(primaryColor)
                typeface = Typeface.DEFAULT_BOLD
            }

            row.addView(rankBadge)
            row.addView(nameCol)
            row.addView(tvRev)
            container.addView(row)
        }
    }

    private fun showLowStockDialog() {
        if (lowStockItems.isEmpty()) {
            Toast.makeText(requireContext(), "No low stock items", Toast.LENGTH_SHORT).show()
            return
        }

        val dialog = Dialog(requireContext())
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        val outerCard = MaterialCardView(requireContext()).apply {
            radius = dpToPx(20f).toFloat()
            cardElevation = dpToPx(8f).toFloat()
            setCardBackgroundColor(Color.WHITE)
            strokeWidth = 0
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        val root = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dpToPx(24f), dpToPx(24f), dpToPx(24f), dpToPx(20f))
        }

        val headerRow = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val warningIcon = ImageView(requireContext()).apply {
            setImageResource(R.drawable.ic_warning_24)
            imageTintList = ColorStateList.valueOf(Color.parseColor("#EF4444"))
            layoutParams = LinearLayout.LayoutParams(dpToPx(22f), dpToPx(22f)).apply {
                marginEnd = dpToPx(10f)
            }
        }

        val title = TextView(requireContext()).apply {
            text = "Low Stock Items"
            textSize = 18f
            setTextColor(ContextCompat.getColor(requireContext(), R.color.ss_text))
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val countBadge = TextView(requireContext()).apply {
            text = "${lowStockItems.size}"
            textSize = 12f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dpToPx(8f), dpToPx(3f), dpToPx(8f), dpToPx(3f))
            background = ContextCompat.getDrawable(requireContext(), R.drawable.bg_soft_surface)
            backgroundTintList = ColorStateList.valueOf(Color.parseColor("#EF4444"))
        }

        headerRow.addView(warningIcon)
        headerRow.addView(title)
        headerRow.addView(countBadge)
        root.addView(headerRow)

        val subtitle = TextView(requireContext()).apply {
            text = "Products with less than 10 units in stock"
            textSize = 13f
            setTextColor(ContextCompat.getColor(requireContext(), R.color.ss_muted))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dpToPx(6f) }
        }
        root.addView(subtitle)

        val dividerTop = View(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(1f)
            ).apply {
                topMargin = dpToPx(16f)
                bottomMargin = dpToPx(4f)
            }
            setBackgroundColor(Color.parseColor("#F3F4F6"))
        }
        root.addView(dividerTop)

        val scrollView = ScrollView(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dpToPx(4f)
            }
        }
        val listContainer = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
        }

        val primaryColor = ContextCompat.getColor(requireContext(), R.color.ss_primary)
        val textColor = ContextCompat.getColor(requireContext(), R.color.ss_text)
        val mutedColor = ContextCompat.getColor(requireContext(), R.color.ss_muted)

        lowStockItems.forEachIndexed { index, (product, sp) ->
            if (index > 0) {
                val divider = View(requireContext()).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(1f)
                    ).apply {
                        topMargin = dpToPx(8f)
                        bottomMargin = dpToPx(8f)
                    }
                    setBackgroundColor(Color.parseColor("#F9FAFB"))
                }
                listContainer.addView(divider)
            }

            val itemRow = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dpToPx(6f), 0, dpToPx(6f))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            }

            val infoCol = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val tvName = TextView(requireContext()).apply {
                text = product.name
                textSize = 14f
                setTextColor(textColor)
                typeface = Typeface.DEFAULT_BOLD
                maxLines = 1
            }
            val tvCategory = TextView(requireContext()).apply {
                text = product.category.replace("_", " ").replaceFirstChar { it.uppercase() }
                textSize = 12f
                setTextColor(mutedColor)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dpToPx(2f) }
            }
            infoCol.addView(tvName)
            infoCol.addView(tvCategory)

            val stockCol = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.END
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginStart = dpToPx(12f) }
            }
            val tvStock = TextView(requireContext()).apply {
                text = "${sp.stock_qty} units"
                textSize = 14f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(if (sp.stock_qty == 0L) Color.parseColor("#EF4444") else Color.parseColor("#EAB308"))
                gravity = Gravity.END
            }
            val tvPrice = TextView(requireContext()).apply {
                text = Formatters.php(sp.price)
                textSize = 12f
                setTextColor(primaryColor)
                gravity = Gravity.END
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dpToPx(2f) }
            }
            stockCol.addView(tvStock)
            stockCol.addView(tvPrice)

            itemRow.addView(infoCol)
            itemRow.addView(stockCol)
            listContainer.addView(itemRow)
        }

        scrollView.addView(listContainer)
        root.addView(scrollView)

        val btnClose = MaterialButton(requireContext()).apply {
            text = "Close"
            setTextColor(ContextCompat.getColor(requireContext(), R.color.ss_primary))
            backgroundTintList = ColorStateList.valueOf(Color.parseColor("#F0FDF4"))
            strokeColor = ColorStateList.valueOf(Color.parseColor("#DCFCE7"))
            strokeWidth = dpToPx(1f)
            cornerRadius = dpToPx(12f)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dpToPx(44f)
            ).apply {
                topMargin = dpToPx(16f)
            }
            insetTop = 0
            insetBottom = 0
            setOnClickListener { dialog.dismiss() }
        }
        root.addView(btnClose)

        outerCard.addView(root)
        dialog.setContentView(outerCard)
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.9).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        dialog.show()
    }
}

class SupplierInventoryFragment : Fragment() {
    private val vm: SupplierViewModel by activityViewModels()
    private lateinit var adapter: InventoryAdapter
    private var allItems: List<Pair<Product, SupplierProduct>> = emptyList()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, s: Bundle?): View =
        inflater.inflate(R.layout.fragment_supplier_inventory, container, false)

    override fun onViewCreated(view: View, s: Bundle?) {
        val search = view.findViewById<EditText>(R.id.etSearchInventory)
        val btnAdd = view.findViewById<View>(R.id.btnAddProduct)
        val rv = view.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rvInventory)
        adapter = InventoryAdapter(
            emptyList(),
            onEdit = { product, sp -> showEditDialog(product, sp) },
            onDelete = { product, sp -> showDeleteConfirmation(product, sp) }
        )
        rv.layoutManager = LinearLayoutManager(requireContext())
        rv.adapter = adapter

        search.doAfterTextChanged { q ->
            val query = q?.toString().orEmpty()
            adapter.submit(allItems.filter { it.first.name.contains(query, true) })
        }
        btnAdd.setOnClickListener { showEditDialog(null, null) }

        vm.inventory.observe(viewLifecycleOwner) {
            when (it) {
                is UiState.Success -> {
                    allItems = it.data
                    adapter.submit(allItems)
                }
                is UiState.Error -> Toast.makeText(requireContext(), it.message, Toast.LENGTH_SHORT).show()
                else -> Unit
            }
        }
        vm.message.observe(viewLifecycleOwner) { Snackbar.make(view, it, Snackbar.LENGTH_SHORT).show() }
        vm.loadSupplier()
        vm.loadInventory()
    }

    private fun showDeleteConfirmation(product: Product, sp: SupplierProduct) {
        AlertDialog.Builder(requireContext())
            .setTitle("Remove Product")
            .setMessage("Remove \"${product.name}\" from your inventory? This cannot be undone.")
            .setPositiveButton("Remove") { _, _ ->
                vm.deleteProduct(sp.id)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showEditDialog(product: Product?, sp: SupplierProduct?) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_edit_inventory, null)
        val etProductId = dialogView.findViewById<EditText>(R.id.etProductId)
        val etPrice = dialogView.findViewById<EditText>(R.id.etPrice)
        val etBulkPrice = dialogView.findViewById<EditText>(R.id.etBulkPrice)
        val etBulkMinQty = dialogView.findViewById<EditText>(R.id.etBulkMinQty)
        val etStockQty = dialogView.findViewById<EditText>(R.id.etStockQty)
        val etPromo = dialogView.findViewById<EditText>(R.id.etPromo)

        if (sp != null) {
            etProductId.setText(sp.product_id)
            etProductId.isEnabled = false
            etPrice.setText(sp.price.toString())
            etBulkPrice.setText(sp.bulk_price.toString())
            etBulkMinQty.setText(sp.bulk_min_qty.toString())
            etStockQty.setText(sp.stock_qty.toString())
            etPromo.setText(sp.promo_label)
        }

        AlertDialog.Builder(requireContext())
            .setTitle(if (sp == null) "Add Product Offer" else "Update Offer")
            .setView(dialogView)
            .setPositiveButton("Save") { _, _ ->
                val supplierId = (vm.supplier.value as? UiState.Success)?.data?.id ?: return@setPositiveButton
                val newSp = SupplierProduct(
                    id = sp?.id.orEmpty(),
                    supplier_id = supplierId,
                    product_id = etProductId.text.toString().trim(),
                    price = etPrice.text.toString().toDoubleOrNull() ?: 0.0,
                    bulk_price = etBulkPrice.text.toString().toDoubleOrNull() ?: 0.0,
                    bulk_min_qty = etBulkMinQty.text.toString().toLongOrNull() ?: 0,
                    stock_qty = etStockQty.text.toString().toLongOrNull() ?: 0,
                    in_stock = (etStockQty.text.toString().toLongOrNull() ?: 0) > 0,
                    promo_label = etPromo.text.toString().trim()
                )
                vm.upsertProduct(newSp)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}

class SupplierOrdersFragment : Fragment() {
    private val vm: SupplierViewModel by activityViewModels()
    private lateinit var adapter: OrderAdapter
    private var selectedFilter: String? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, s: Bundle?): View =
        inflater.inflate(R.layout.fragment_supplier_orders, container, false)

    override fun onViewCreated(view: View, s: Bundle?) {
        val btnBulk = view.findViewById<MaterialButton>(R.id.btnBulkUpdate)
        val rv = view.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rvSupplierOrders)
        adapter = OrderAdapter(
            emptyList(),
            showCheck = true,
            onStatusChange = { order, newStatus ->
                vm.updateStatus(order.id, newStatus)
            }
        )
        rv.layoutManager = LinearLayoutManager(requireContext())
        rv.adapter = adapter

        val chips = listOf(
            view.findViewById<MaterialButton>(R.id.chipAll) to null as String?,
            view.findViewById<MaterialButton>(R.id.chipPending) to "pending",
            view.findViewById<MaterialButton>(R.id.chipConfirmed) to "confirmed",
            view.findViewById<MaterialButton>(R.id.chipPreparing) to "preparing",
            view.findViewById<MaterialButton>(R.id.chipShipped) to "shipped",
            view.findViewById<MaterialButton>(R.id.chipDelivered) to "delivered",
            view.findViewById<MaterialButton>(R.id.chipCancelled) to "cancelled"
        )

        fun setActiveChip(target: MaterialButton) {
            chips.forEach { (chip, _) ->
                val isSelected = chip == target
                if (isSelected) {
                    chip.backgroundTintList = ColorStateList.valueOf(
                        ContextCompat.getColor(requireContext(), R.color.ss_primary)
                    )
                    chip.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.white))
                    chip.strokeWidth = 0
                } else {
                    chip.backgroundTintList = ColorStateList.valueOf(
                        ContextCompat.getColor(requireContext(), android.R.color.white)
                    )
                    chip.setTextColor(ContextCompat.getColor(requireContext(), R.color.ss_drawer_text))
                    chip.strokeWidth = 1
                    chip.strokeColor = ColorStateList.valueOf(
                        ContextCompat.getColor(requireContext(), R.color.ss_category_border)
                    )
                }
            }
        }

        chips.forEach { (chip, status) ->
            chip.setOnClickListener {
                setActiveChip(chip)
                selectedFilter = status
                vm.loadOrders(status)
            }
        }

        val initFilter = vm.initialOrderFilter
        if (initFilter != null) {
            vm.initialOrderFilter = null
            selectedFilter = initFilter
            val targetChip = chips.firstOrNull { it.second == initFilter }?.first
            if (targetChip != null) {
                setActiveChip(targetChip)
            }
        } else {
            setActiveChip(chips.first().first)
        }

        btnBulk.setOnClickListener {
            val ids = adapter.selectedOrderIds()
            if (ids.isEmpty()) {
                Toast.makeText(requireContext(), "Select orders using the checkboxes first", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            showBulkStatusPicker(ids)
        }

        vm.orders.observe(viewLifecycleOwner) {
            when (it) {
                is UiState.Success -> {
                    adapter.submit(it.data)
                    updateChipCounts(chips, it.data)
                }
                is UiState.Error -> Toast.makeText(requireContext(), it.message, Toast.LENGTH_SHORT).show()
                else -> Unit
            }
        }
        vm.message.observe(viewLifecycleOwner) { Snackbar.make(view, it, Snackbar.LENGTH_SHORT).show() }
        vm.loadSupplier()
        vm.loadOrders(selectedFilter)
    }

    private fun showBulkStatusPicker(orderIds: List<String>) {
        val statuses = OrderStatus.entries.map { it.name.replaceFirstChar { c -> c.uppercase() } }.toTypedArray()
        AlertDialog.Builder(requireContext())
            .setTitle("Update ${orderIds.size} order(s) to:")
            .setItems(statuses) { _, which ->
                val selectedStatus = OrderStatus.entries[which].name
                vm.bulkUpdate(orderIds, selectedStatus)
                adapter.clearSelection()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun updateChipCounts(
        chips: List<Pair<MaterialButton, String?>>,
        allOrders: List<com.example.sarisource.data.Order>
    ) {
        chips.forEach { (chip, status) ->
            if (status == null) {
                chip.text = "All (${allOrders.size})"
            } else {
                val count = allOrders.count { it.status == status }
                chip.text = "${status.replaceFirstChar { it.uppercase() }} ($count)"
            }
        }
    }
}
