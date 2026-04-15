package com.example.sarisource.ui

import android.animation.ValueAnimator
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.widget.PopupMenu
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.sarisource.R
import com.example.sarisource.core.Formatters
import com.example.sarisource.data.CartItem
import com.example.sarisource.data.Order
import com.example.sarisource.data.OrderStatus
import com.example.sarisource.data.ProductCard
import com.example.sarisource.data.ProductOffer
import com.example.sarisource.data.Product
import com.example.sarisource.data.SupplierProduct
import com.example.sarisource.data.Supplier
import com.google.android.material.button.MaterialButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ProductCardAdapter(
    private var items: List<ProductCard>,
    private val onClick: (ProductCard) -> Unit
) : RecyclerView.Adapter<ProductCardAdapter.VH>() {
    fun submit(data: List<ProductCard>) {
        items = data
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_product, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(items[position], onClick)
    override fun getItemCount(): Int = items.size

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        fun bind(item: ProductCard, onClick: (ProductCard) -> Unit) {
            val iv = itemView.findViewById<ImageView>(R.id.ivImage)
            val tvSupplier = itemView.findViewById<TextView>(R.id.tvSupplier)
            val tvBadge = itemView.findViewById<TextView>(R.id.tvBadge)
            itemView.findViewById<TextView>(R.id.tvName).text = item.product.name
            tvSupplier.text = if (item.supplierName.isBlank()) {
                "${item.supplierCount} suppliers"
            } else {
                item.supplierName
            }
            itemView.findViewById<TextView>(R.id.tvPrice).text = Formatters.php(item.startingPrice)
            itemView.findViewById<TextView>(R.id.tvRating).text = "⭐ ${"%.1f".format(item.bestRating)}"
            if (item.promoLabel.isBlank()) {
                tvBadge.visibility = View.GONE
            } else {
                tvBadge.visibility = View.VISIBLE
                tvBadge.text = item.promoLabel
            }
            Glide.with(itemView).load(item.product.image_url).placeholder(R.drawable.ic_image_placeholder_24).into(iv)
            itemView.findViewById<View>(R.id.btnAdd).setOnClickListener { onClick(item) }
            itemView.setOnClickListener { onClick(item) }
        }
    }
}

class BrowseProductAdapter(
    private var items: List<ProductCard>,
    private val onClick: (ProductCard) -> Unit
) : RecyclerView.Adapter<BrowseProductAdapter.VH>() {
    fun submit(data: List<ProductCard>) {
        items = data
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_browse_product, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(items[position], onClick)
    override fun getItemCount(): Int = items.size

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        fun bind(item: ProductCard, onClick: (ProductCard) -> Unit) {
            itemView.findViewById<TextView>(R.id.tvName).text = item.product.name
            itemView.findViewById<TextView>(R.id.tvCategory).text = item.product.category.replace("_", " ")
            itemView.findViewById<TextView>(R.id.tvPrice).text = Formatters.php(item.startingPrice)
            val suppliersText = if (item.supplierCount == 1) "1 supplier" else "${item.supplierCount} suppliers"
            itemView.findViewById<TextView>(R.id.tvMeta).text = "⭐ ${"%.1f".format(item.bestRating)}  $suppliersText"
            val promo = itemView.findViewById<TextView>(R.id.tvPromo)
            if (item.promoLabel.isBlank()) {
                promo.visibility = View.GONE
            } else {
                promo.visibility = View.VISIBLE
                promo.text = item.promoLabel
            }
            Glide.with(itemView).load(item.product.image_url)
                .placeholder(R.drawable.ic_image_placeholder_24)
                .into(itemView.findViewById(R.id.ivImage))
            itemView.setOnClickListener { onClick(item) }
        }
    }
}

class SupplierAdapter(
    private var items: List<Supplier>,
    private val onClick: (Supplier) -> Unit
) : RecyclerView.Adapter<SupplierAdapter.VH>() {
    fun submit(data: List<Supplier>) {
        items = data
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_supplier, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(items[position], onClick)
    override fun getItemCount(): Int = items.size

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        fun bind(item: Supplier, onClick: (Supplier) -> Unit) {
            itemView.findViewById<TextView>(R.id.tvInitial).text = item.business_name.take(1).uppercase()
            itemView.findViewById<TextView>(R.id.tvName).text = item.business_name
            itemView.findViewById<TextView>(R.id.tvCity).text = item.location
            itemView.findViewById<TextView>(R.id.tvRating).text = "⭐ ${"%.1f".format(item.rating)}"
            itemView.findViewById<TextView>(R.id.tvDelivery).text = item.delivery_time
            itemView.findViewById<TextView>(R.id.tvOrders).text = "${item.total_orders} orders"
            itemView.findViewById<ImageView>(R.id.ivVerified).visibility = if (item.verified) View.VISIBLE else View.GONE
            itemView.setOnClickListener { onClick(item) }
        }
    }
}

class SupplierCardAdapter(
    private var items: List<Supplier>,
    private val onClick: (Supplier) -> Unit
) : RecyclerView.Adapter<SupplierCardAdapter.VH>() {
    fun submit(data: List<Supplier>) {
        items = data
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_supplier_card, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(items[position], onClick)
    override fun getItemCount(): Int = items.size

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        fun bind(item: Supplier, onClick: (Supplier) -> Unit) {
            itemView.findViewById<TextView>(R.id.tvInitial).text = item.business_name.take(1).uppercase()
            itemView.findViewById<TextView>(R.id.tvName).text = item.business_name
            itemView.findViewById<TextView>(R.id.tvCity).text = item.location
            itemView.findViewById<TextView>(R.id.tvDescription).text =
                if (item.description.isBlank()) "Trusted wholesale supplier in ${item.location}."
                else item.description
            itemView.findViewById<TextView>(R.id.tvRating).text = "%.1f".format(item.rating)
            itemView.findViewById<TextView>(R.id.tvDelivery).text = item.delivery_time
            itemView.findViewById<TextView>(R.id.tvOrders).text = "${item.total_orders} orders"
            itemView.findViewById<ImageView>(R.id.ivVerified).visibility = if (item.verified) View.VISIBLE else View.GONE
            itemView.setOnClickListener { onClick(item) }
        }
    }
}

class ProductOfferAdapter(
    private var items: List<ProductOffer>,
    private val onAdd: (ProductOffer, Long) -> Unit
) : RecyclerView.Adapter<ProductOfferAdapter.VH>() {
    fun submit(data: List<ProductOffer>) {
        items = data
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_offer, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(items[position], onAdd)
    override fun getItemCount(): Int = items.size

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        fun bind(item: ProductOffer, onAdd: (ProductOffer, Long) -> Unit) {
            var qty = 1L
            val etQty = itemView.findViewById<EditText>(R.id.etQty)
            itemView.findViewById<TextView>(R.id.tvSupplier).text = item.supplier.business_name
            itemView.findViewById<ImageView>(R.id.ivVerified).visibility =
                if (item.supplier.verified) View.VISIBLE else View.GONE
            itemView.findViewById<TextView>(R.id.tvUnitPrice).text = Formatters.php(item.supplierProduct.price)
            itemView.findViewById<TextView>(R.id.tvBulkPrice).text =
                "${Formatters.php(item.supplierProduct.bulk_price)}\nmin ${item.supplierProduct.bulk_min_qty}"
            itemView.findViewById<TextView>(R.id.tvRating).text = "⭐ ${"%.1f".format(item.supplier.rating)}"
            itemView.findViewById<TextView>(R.id.tvDelivery).text = item.supplier.delivery_time
            itemView.findViewById<TextView>(R.id.tvStock).text = "In stock\n(${item.supplierProduct.stock_qty})"

            val promo = itemView.findViewById<TextView>(R.id.tvPromo)
            if (item.supplierProduct.promo_label.isBlank()) {
                promo.visibility = View.GONE
            } else {
                promo.visibility = View.VISIBLE
                promo.text = item.supplierProduct.promo_label
            }

            etQty.setText(qty.toString())
            etQty.setOnFocusChangeListener { _, hasFocus ->
                if (!hasFocus) {
                    qty = etQty.text.toString().toLongOrNull()?.coerceAtLeast(1) ?: 1
                    etQty.setText(qty.toString())
                }
            }
            itemView.findViewById<ImageButton>(R.id.btnMinus).setOnClickListener {
                qty = (etQty.text.toString().toLongOrNull() ?: qty).minus(1).coerceAtLeast(1)
                etQty.setText(qty.toString())
            }
            itemView.findViewById<ImageButton>(R.id.btnPlus).setOnClickListener {
                qty = (etQty.text.toString().toLongOrNull() ?: qty).plus(1)
                etQty.setText(qty.toString())
            }
            itemView.findViewById<View>(R.id.btnAdd).setOnClickListener {
                qty = etQty.text.toString().toLongOrNull()?.coerceAtLeast(1) ?: 1
                onAdd(item, qty)
            }
        }
    }
}

class CartAdapter(
    private var items: List<CartItem>,
    private val onMinus: (CartItem) -> Unit,
    private val onPlus: (CartItem) -> Unit,
    private val onDelete: (CartItem) -> Unit,
    private val onQtyChanged: ((CartItem, Long) -> Unit)? = null
) : RecyclerView.Adapter<CartAdapter.VH>() {
    fun submit(data: List<CartItem>) {
        items = data
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_cart_item, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) =
        holder.bind(items[position], onMinus, onPlus, onDelete, onQtyChanged)

    override fun getItemCount(): Int = items.size

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        fun bind(
            item: CartItem,
            onMinus: (CartItem) -> Unit,
            onPlus: (CartItem) -> Unit,
            onDelete: (CartItem) -> Unit,
            onQtyChanged: ((CartItem, Long) -> Unit)?
        ) {
            val etQty = itemView.findViewById<EditText>(R.id.etQty)
            itemView.findViewById<TextView>(R.id.tvName).text = item.product_name
            itemView.findViewById<TextView>(R.id.tvSupplier).text = item.supplier_name
            itemView.findViewById<TextView>(R.id.tvPrice).text =
                "${Formatters.php(item.unit_price)} x ${item.quantity}"
            itemView.findViewById<TextView>(R.id.tvLineTotal).text = Formatters.php(item.unit_price * item.quantity)
            etQty.setText(item.quantity.toString())

            etQty.setOnFocusChangeListener { _, hasFocus ->
                if (!hasFocus) {
                    val newQty = etQty.text.toString().toLongOrNull()?.coerceAtLeast(1) ?: item.quantity
                    if (newQty != item.quantity) {
                        onQtyChanged?.invoke(item, newQty)
                    } else {
                        etQty.setText(item.quantity.toString())
                    }
                }
            }
            etQty.setOnEditorActionListener { _, _, _ ->
                val newQty = etQty.text.toString().toLongOrNull()?.coerceAtLeast(1) ?: item.quantity
                if (newQty != item.quantity) {
                    onQtyChanged?.invoke(item, newQty)
                }
                etQty.clearFocus()
                true
            }

            itemView.findViewById<ImageButton>(R.id.btnMinus).setOnClickListener { onMinus(item) }
            itemView.findViewById<ImageButton>(R.id.btnPlus).setOnClickListener { onPlus(item) }
            itemView.findViewById<ImageButton>(R.id.btnDelete).setOnClickListener { onDelete(item) }
        }
    }
}

class OrderAdapter(
    private var items: List<Order>,
    private val showCheck: Boolean = false,
    private val selectedIds: MutableSet<String> = mutableSetOf(),
    private val onTrack: ((Order) -> Unit)? = null,
    private val onStatusChange: ((Order, String) -> Unit)? = null
) : RecyclerView.Adapter<OrderAdapter.VH>() {
    private val expandedIds: MutableSet<String> = mutableSetOf()
    fun submit(data: List<Order>) {
        items = data
        notifyDataSetChanged()
    }

    fun selectedOrderIds(): List<String> = selectedIds.toList()

    fun clearSelection() { selectedIds.clear(); notifyDataSetChanged() }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_order, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) =
        holder.bind(items[position], showCheck, selectedIds, expandedIds, onTrack, onStatusChange) { notifyItemChanged(position) }

    override fun getItemCount(): Int = items.size

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        fun bind(
            item: Order,
            showCheck: Boolean,
            selectedIds: MutableSet<String>,
            expandedIds: MutableSet<String>,
            onTrack: ((Order) -> Unit)?,
            onStatusChange: ((Order, String) -> Unit)?,
            notify: () -> Unit
        ) {
            val initial = item.supplier_id.takeLastWhile { it.isLetterOrDigit() }
                .split("_", "-", " ")
                .firstOrNull()
                ?.take(1)
                ?.uppercase()
                .orEmpty()
                .ifBlank { "S" }
            val name = item.supplier_id
                .replace("sup_", "")
                .replace("_", " ")
                .split(" ")
                .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
            itemView.findViewById<TextView>(R.id.tvInitial).text = initial
            itemView.findViewById<TextView>(R.id.tvName).text = name
            itemView.findViewById<TextView>(R.id.tvDate).text = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(item.created_at))

            val tvStatus = itemView.findViewById<TextView>(R.id.tvStatus)
            val statusLower = item.status.lowercase()
            if (statusLower == "pending") {
                tvStatus.background = itemView.context.getDrawable(R.drawable.bg_status_chip_pending)
                tvStatus.setTextColor(0xFFA16207.toInt())
                tvStatus.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_clock_12, 0, 0, 0)
                tvStatus.text = "Pending"
            } else if (statusLower == "confirmed") {
                tvStatus.background = itemView.context.getDrawable(R.drawable.bg_status_chip_confirmed)
                tvStatus.setTextColor(0xFF2563EB.toInt())
                tvStatus.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_check_12, 0, 0, 0)
                tvStatus.text = "Confirmed"
            } else {
                tvStatus.background = itemView.context.getDrawable(R.drawable.bg_status_chip_default)
                tvStatus.setTextColor(itemView.context.getColor(R.color.ss_muted))
                tvStatus.setCompoundDrawablesWithIntrinsicBounds(0, 0, 0, 0)
                tvStatus.text = statusLower.replaceFirstChar { it.uppercase() }
            }
            itemView.findViewById<TextView>(R.id.tvAmount).text = Formatters.php(item.total_amount)

            val isExpanded = expandedIds.contains(item.id)
            val detailSection = itemView.findViewById<View>(R.id.detailSection)
            val chevron = itemView.findViewById<ImageView>(R.id.ivChevron)
            setExpandedState(detailSection, chevron, isExpanded, animate = false)

            val address = item.delivery_address.ifBlank { "Address not set" }
            itemView.findViewById<TextView>(R.id.tvAddress).text = address
            itemView.findViewById<TextView>(R.id.tvItems).text =
                item.items.joinToString("\n") { "${it.quantity}× ${it.product_name}" }
            itemView.findViewById<TextView>(R.id.tvTotal).text = Formatters.php(item.total_amount)
            itemView.findViewById<TextView>(R.id.tvPayment).text = "Payment: cod"

            val tvTrack = itemView.findViewById<TextView>(R.id.tvTrack)
            if (onTrack != null) {
                tvTrack.visibility = View.VISIBLE
                tvTrack.setOnClickListener { onTrack(item) }
            } else {
                tvTrack.visibility = View.GONE
            }

            itemView.findViewById<View>(R.id.headerRow).setOnClickListener {
                val shouldExpand = !expandedIds.contains(item.id)
                if (shouldExpand) expandedIds.add(item.id) else expandedIds.remove(item.id)
                setExpandedState(detailSection, chevron, shouldExpand, animate = true)
            }
            chevron.setOnClickListener {
                val shouldExpand = !expandedIds.contains(item.id)
                if (shouldExpand) expandedIds.add(item.id) else expandedIds.remove(item.id)
                setExpandedState(detailSection, chevron, shouldExpand, animate = true)
            }

            val cbSelect = itemView.findViewById<CheckBox>(R.id.cbSelect)
            val canSelect = showCheck && item.status != "delivered" && item.status != "cancelled"
            if (canSelect) {
                cbSelect.visibility = View.VISIBLE
                cbSelect.setOnCheckedChangeListener(null)
                cbSelect.isChecked = selectedIds.contains(item.id)
                cbSelect.setOnCheckedChangeListener { _, isChecked ->
                    if (isChecked) selectedIds.add(item.id) else selectedIds.remove(item.id)
                }
            } else {
                cbSelect.visibility = View.GONE
                selectedIds.remove(item.id)
            }

            val btnChangeStatus = itemView.findViewById<MaterialButton>(R.id.btnChangeStatus)
            if (onStatusChange != null && item.status != "delivered" && item.status != "cancelled") {
                btnChangeStatus.visibility = View.VISIBLE
                btnChangeStatus.setOnClickListener { anchor ->
                    val popup = PopupMenu(itemView.context, anchor)
                    OrderStatus.entries.forEach { status ->
                        if (status.name != item.status) {
                            popup.menu.add(status.name.replaceFirstChar { it.uppercase() })
                        }
                    }
                    popup.setOnMenuItemClickListener { menuItem ->
                        val selected = menuItem.title.toString().lowercase()
                        onStatusChange(item, selected)
                        true
                    }
                    popup.show()
                }
            } else {
                btnChangeStatus.visibility = View.GONE
            }
        }

        private fun setExpandedState(
            detailSection: View,
            chevron: ImageView,
            expanded: Boolean,
            animate: Boolean
        ) {
            if (!animate) {
                detailSection.visibility = if (expanded) View.VISIBLE else View.GONE
                detailSection.alpha = if (expanded) 1f else 0f
                chevron.rotation = if (expanded) 270f else 90f
                return
            }

            if (expanded) {
                detailSection.visibility = View.VISIBLE
                detailSection.measure(
                    View.MeasureSpec.makeMeasureSpec((detailSection.parent as View).width, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
                )
                val targetHeight = detailSection.measuredHeight
                detailSection.layoutParams.height = 0
                detailSection.alpha = 0f
                detailSection.requestLayout()

                ValueAnimator.ofInt(0, targetHeight).apply {
                    duration = 220
                    addUpdateListener {
                        detailSection.layoutParams.height = it.animatedValue as Int
                        detailSection.requestLayout()
                    }
                    start()
                }
                detailSection.animate().alpha(1f).setDuration(180).start()
                chevron.animate().rotation(270f).setDuration(220).start()
            } else {
                val startHeight = detailSection.height.coerceAtLeast(1)
                ValueAnimator.ofInt(startHeight, 0).apply {
                    duration = 200
                    addUpdateListener {
                        detailSection.layoutParams.height = it.animatedValue as Int
                        detailSection.requestLayout()
                    }
                    start()
                }
                detailSection.animate().alpha(0f).setDuration(160).withEndAction {
                    detailSection.visibility = View.GONE
                    detailSection.layoutParams.height = ViewGroup.LayoutParams.WRAP_CONTENT
                    detailSection.alpha = 1f
                }.start()
                chevron.animate().rotation(90f).setDuration(200).start()
            }
        }
    }
}

class SupplierCatalogAdapter(
    private var items: List<Pair<Product, SupplierProduct>>,
    private val onClick: (Product) -> Unit
) : RecyclerView.Adapter<SupplierCatalogAdapter.VH>() {
    fun submit(data: List<Pair<Product, SupplierProduct>>) {
        items = data
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_supplier_catalog_product, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(items[position], onClick)
    override fun getItemCount(): Int = items.size

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        fun bind(item: Pair<Product, SupplierProduct>, onClick: (Product) -> Unit) {
            val (product, sp) = item
            itemView.findViewById<TextView>(R.id.tvName).text = product.name
            itemView.findViewById<TextView>(R.id.tvCategory).text =
                product.category.replace("_", " ").replaceFirstChar { it.uppercase() }
            itemView.findViewById<TextView>(R.id.tvPrice).text = Formatters.php(sp.price)
            itemView.findViewById<TextView>(R.id.tvStock).text = if (sp.in_stock) "In Stock" else "Out of Stock"
            itemView.findViewById<TextView>(R.id.tvBulk).text = "Bulk ${Formatters.php(sp.bulk_price)}"
            val promo = itemView.findViewById<TextView>(R.id.tvPromo)
            if (sp.promo_label.isBlank()) {
                promo.visibility = View.GONE
            } else {
                promo.visibility = View.VISIBLE
                promo.text = sp.promo_label
            }
            Glide.with(itemView).load(product.image_url).placeholder(R.drawable.ic_image_placeholder_24)
                .into(itemView.findViewById(R.id.ivImage))
            itemView.setOnClickListener { onClick(product) }
        }
    }
}

class InventoryAdapter(
    private var items: List<Pair<Product, SupplierProduct>>,
    private val onEdit: (Product, SupplierProduct) -> Unit,
    private val onDelete: ((Product, SupplierProduct) -> Unit)? = null
) : RecyclerView.Adapter<InventoryAdapter.VH>() {
    fun submit(data: List<Pair<Product, SupplierProduct>>) {
        items = data
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_supplier_inventory, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(items[position], onEdit, onDelete)
    override fun getItemCount(): Int = items.size

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        fun bind(
            item: Pair<Product, SupplierProduct>,
            onEdit: (Product, SupplierProduct) -> Unit,
            onDelete: ((Product, SupplierProduct) -> Unit)?
        ) {
            val (product, sp) = item
            itemView.findViewById<TextView>(R.id.tvProductName).text = product.name
            itemView.findViewById<TextView>(R.id.tvCategory).text =
                product.category.replace("_", " ").replaceFirstChar { it.uppercase() }
            itemView.findViewById<TextView>(R.id.tvUnitPrice).text = Formatters.php(sp.price)
            itemView.findViewById<TextView>(R.id.tvBulkPrice).text =
                "${Formatters.php(sp.bulk_price)} (min ${sp.bulk_min_qty})"
            itemView.findViewById<TextView>(R.id.tvStock).text = sp.stock_qty.toString()

            val tvStatus = itemView.findViewById<TextView>(R.id.tvStatus)
            if (sp.in_stock && sp.stock_qty > 0) {
                tvStatus.text = if (sp.stock_qty < 10) "Low Stock" else "In Stock"
                tvStatus.setBackgroundResource(
                    if (sp.stock_qty < 10) R.drawable.bg_status_chip_pending
                    else R.drawable.bg_status_chip_confirmed
                )
                tvStatus.setTextColor(
                    if (sp.stock_qty < 10) itemView.context.getColor(R.color.ss_accent)
                    else itemView.context.getColor(R.color.ss_primary)
                )
            } else {
                tvStatus.text = "Out of Stock"
                tvStatus.setBackgroundResource(R.drawable.bg_status_chip_default)
                tvStatus.setTextColor(itemView.context.getColor(R.color.ss_muted))
            }

            itemView.findViewById<View>(R.id.btnEdit).setOnClickListener { onEdit(product, sp) }
            itemView.setOnClickListener { onEdit(product, sp) }

            val btnDelete = itemView.findViewById<View>(R.id.btnDelete)
            if (onDelete != null) {
                btnDelete.visibility = View.VISIBLE
                btnDelete.setOnClickListener { onDelete(product, sp) }
            } else {
                btnDelete.visibility = View.GONE
            }
        }
    }
}
