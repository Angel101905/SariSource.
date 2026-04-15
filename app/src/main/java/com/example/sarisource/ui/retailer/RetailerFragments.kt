package com.example.sarisource.ui.retailer

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.button.MaterialButton
import com.example.sarisource.MainActivity
import com.example.sarisource.R
import com.example.sarisource.core.Formatters
import com.example.sarisource.core.UiState
import com.example.sarisource.data.AuthRepository
import com.example.sarisource.data.CartItem
import com.example.sarisource.data.FirestoreRepository
import com.example.sarisource.data.Order
import com.example.sarisource.data.Supplier
import com.example.sarisource.ui.CartAdapter
import com.example.sarisource.ui.BrowseProductAdapter
import com.example.sarisource.ui.OrderAdapter
import com.example.sarisource.ui.ProductCardAdapter
import com.example.sarisource.ui.ProductImagePagerAdapter
import com.example.sarisource.ui.ProductOfferAdapter
import com.example.sarisource.ui.RetailerViewModel
import com.example.sarisource.ui.SupplierCatalogAdapter
import com.example.sarisource.ui.SupplierCardAdapter
import com.example.sarisource.ui.SupplierAdapter
import androidx.viewpager2.widget.ViewPager2
import com.example.sarisource.data.Product
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.LinkedHashSet
import java.util.Locale

private const val HOME_POPULAR_PRODUCT_LIMIT = 8

class HomeFragment : Fragment() {
    private val vm: RetailerViewModel by activityViewModels()
    private lateinit var productAdapter: ProductCardAdapter
    private lateinit var supplierAdapter: SupplierAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, s: Bundle?): View =
        inflater.inflate(R.layout.fragment_home, container, false)

    override fun onViewCreated(view: View, s: Bundle?) {
        val rvProducts = view.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rvFeaturedProducts)
        val rvSuppliers = view.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rvTopSuppliers)
        val skeletonProducts = view.findViewById<View>(R.id.skeletonProducts)
        val skeletonSuppliers = view.findViewById<View>(R.id.skeletonSuppliers)
        val tvEmptyProducts = view.findViewById<TextView>(R.id.tvEmptyProducts)
        val tvEmptySuppliers = view.findViewById<TextView>(R.id.tvEmptySuppliers)
        productAdapter = ProductCardAdapter(emptyList()) {
            (activity as? MainActivity)?.openProductDetail(it.product.id)
        }
        supplierAdapter = SupplierAdapter(emptyList()) {
            (activity as? MainActivity)?.openSupplierDetail(it.id, it.business_name)
        }
        rvProducts.layoutManager = GridLayoutManager(requireContext(), 2)
        rvProducts.adapter = productAdapter
        rvSuppliers.layoutManager = LinearLayoutManager(requireContext())
        rvSuppliers.adapter = supplierAdapter

        view.findViewById<View>(R.id.searchEntry).setOnClickListener {
            activity?.findViewById<BottomNavigationView>(R.id.bottomNav)?.selectedItemId = R.id.nav_browse
        }
        view.findViewById<View>(R.id.btnViewAllProducts).setOnClickListener {
            activity?.findViewById<BottomNavigationView>(R.id.bottomNav)?.selectedItemId = R.id.nav_browse
        }
        view.findViewById<View>(R.id.btnViewAllSuppliers).setOnClickListener {
            activity?.findViewById<BottomNavigationView>(R.id.bottomNav)?.selectedItemId = R.id.nav_suppliers
        }

        val categoryMap = mapOf(
            R.id.catDrinks to "drinks",
            R.id.catSnacks to "snacks",
            R.id.catToiletries to "toiletries",
            R.id.catHardware to "hardware",
            R.id.catCanned to "canned_goods",
            R.id.catCondiments to "condiments",
            R.id.catHousehold to "household",
            R.id.catPersonal to "personal_care"
        )
        categoryMap.forEach { (viewId, category) ->
            view.findViewById<View>(viewId)?.setOnClickListener {
                BrowseFragment.pendingCategory = category
                activity?.findViewById<BottomNavigationView>(R.id.bottomNav)?.selectedItemId = R.id.nav_browse
            }
        }

        vm.productCards.observe(viewLifecycleOwner) {
            when (it) {
                is UiState.Loading -> {
                    skeletonProducts.visibility = View.VISIBLE
                    rvProducts.visibility = View.GONE
                    tvEmptyProducts.visibility = View.GONE
                }
                is UiState.Success -> {
                    skeletonProducts.visibility = View.GONE
                    rvProducts.visibility = View.VISIBLE
                    productAdapter.submit(it.data.take(HOME_POPULAR_PRODUCT_LIMIT))
                    tvEmptyProducts.visibility = if (it.data.isEmpty()) View.VISIBLE else View.GONE
                }
                is UiState.Error -> {
                    skeletonProducts.visibility = View.GONE
                    rvProducts.visibility = View.GONE
                    tvEmptyProducts.visibility = View.VISIBLE
                }
                else -> Unit
            }
        }
        vm.suppliers.observe(viewLifecycleOwner) {
            when (it) {
                is UiState.Loading -> {
                    skeletonSuppliers.visibility = View.VISIBLE
                    rvSuppliers.visibility = View.GONE
                    tvEmptySuppliers.visibility = View.GONE
                }
                is UiState.Success -> {
                    skeletonSuppliers.visibility = View.GONE
                    rvSuppliers.visibility = View.VISIBLE
                    supplierAdapter.submit(it.data.sortedByDescending { s -> s.total_orders }.take(3))
                    tvEmptySuppliers.visibility = if (it.data.isEmpty()) View.VISIBLE else View.GONE
                }
                is UiState.Error -> {
                    skeletonSuppliers.visibility = View.GONE
                    rvSuppliers.visibility = View.GONE
                    tvEmptySuppliers.visibility = View.VISIBLE
                }
                else -> Unit
            }
        }
        vm.loadHome()
    }
}

class BrowseFragment : Fragment() {
    companion object {
        var pendingCategory: String? = null
    }

    private val vm: RetailerViewModel by activityViewModels()
    private lateinit var adapter: BrowseProductAdapter
    private var selectedCategory: String? = null
    private var selectedSort = "name"

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, s: Bundle?): View =
        inflater.inflate(R.layout.fragment_browse, container, false)

    override fun onViewCreated(view: View, s: Bundle?) {
        val etSearch = view.findViewById<EditText>(R.id.etSearch)
        val spnSort = view.findViewById<Spinner>(R.id.spnSort)
        val progress = view.findViewById<ProgressBar>(R.id.progress)
        val tvEmpty = view.findViewById<TextView>(R.id.tvEmpty)
        val tvResultCount = view.findViewById<TextView>(R.id.tvResultCount)
        val rv = view.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rvProducts)
        val chipRow = view.findViewById<LinearLayout>(R.id.categoryChipRow)

        adapter = BrowseProductAdapter(emptyList()) {
            (activity as? MainActivity)?.openProductDetail(it.product.id)
        }
        rv.layoutManager = GridLayoutManager(requireContext(), 2)
        rv.adapter = adapter

        val sortOptions = listOf("Name A–Z", "Price Low-High")
        spnSort.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, sortOptions)
        spnSort.setOnItemSelectedListener(SimpleItemSelectedListener {
            selectedSort = if (it.contains("Price", ignoreCase = true)) "price" else "name"
            vm.loadProducts(selectedCategory, etSearch.text.toString(), selectedSort)
        })
        setupCategoryChips(chipRow) { category ->
            selectedCategory = category
            vm.loadProducts(selectedCategory, etSearch.text.toString(), selectedSort)
        }

        val pending = pendingCategory
        if (pending != null) {
            pendingCategory = null
            selectedCategory = pending
            selectCategoryChip(chipRow, pending)
        }

        etSearch.doAfterTextChanged {
            vm.loadProducts(selectedCategory, it?.toString().orEmpty(), selectedSort)
        }
        vm.productCards.observe(viewLifecycleOwner) { state ->
            progress.visibility = if (state is UiState.Loading) View.VISIBLE else View.GONE
            if (state is UiState.Success) {
                adapter.submit(state.data)
                tvEmpty.visibility = if (state.data.isEmpty()) View.VISIBLE else View.GONE
                tvResultCount.text = "${state.data.size} products found • Page 1 of 2"
            } else if (state is UiState.Error) {
                Toast.makeText(requireContext(), state.message, Toast.LENGTH_SHORT).show()
            }
        }
        vm.loadProducts(selectedCategory)
    }

    private fun setupCategoryChips(
        container: LinearLayout,
        onCategorySelected: (String?) -> Unit
    ) {
        val chips = listOf(
            container.findViewById<MaterialButton>(R.id.chipAll) to null,
            container.findViewById<MaterialButton>(R.id.chipDrinks) to "drinks",
            container.findViewById<MaterialButton>(R.id.chipSnacks) to "snacks",
            container.findViewById<MaterialButton>(R.id.chipToiletries) to "toiletries",
            container.findViewById<MaterialButton>(R.id.chipHardware) to "hardware",
            container.findViewById<MaterialButton>(R.id.chipCannedGoods) to "canned_goods",
            container.findViewById<MaterialButton>(R.id.chipCondiments) to "condiments",
            container.findViewById<MaterialButton>(R.id.chipHousehold) to "household",
            container.findViewById<MaterialButton>(R.id.chipPersonalCare) to "personal_care"
        )
        fun setActive(target: MaterialButton) {
            chips.forEach { (chip, _) ->
                val selected = chip == target
                chip.isChecked = selected
                if (selected) {
                    chip.backgroundTintList = ColorStateList.valueOf(requireContext().getColor(R.color.ss_primary))
                    chip.setTextColor(requireContext().getColor(android.R.color.white))
                    chip.strokeWidth = 0
                } else {
                    chip.backgroundTintList = ColorStateList.valueOf(requireContext().getColor(android.R.color.white))
                    chip.setTextColor(requireContext().getColor(R.color.ss_drawer_text))
                    chip.strokeWidth = 1
                    chip.strokeColor = ColorStateList.valueOf(requireContext().getColor(R.color.ss_category_border))
                }
            }
        }
        chips.forEach { (chip, category) ->
            chip.setOnClickListener {
                setActive(chip)
                onCategorySelected(category)
            }
        }
        setActive(chips.first().first)
    }

    private fun selectCategoryChip(container: LinearLayout, category: String) {
        val chipMap = mapOf(
            "drinks" to R.id.chipDrinks,
            "snacks" to R.id.chipSnacks,
            "toiletries" to R.id.chipToiletries,
            "hardware" to R.id.chipHardware,
            "canned_goods" to R.id.chipCannedGoods,
            "condiments" to R.id.chipCondiments,
            "household" to R.id.chipHousehold,
            "personal_care" to R.id.chipPersonalCare
        )
        val chipId = chipMap[category]
        if (chipId != null) {
            container.findViewById<MaterialButton>(chipId)?.performClick()
        }
    }
}

class ProductDetailFragment : Fragment() {
    private val vm: RetailerViewModel by activityViewModels()
    private val auth = AuthRepository()
    private lateinit var offerAdapter: ProductOfferAdapter
    private lateinit var imagePagerAdapter: ProductImagePagerAdapter
    private var displayName: String = ""
    private var pageIndicatorCallback: ViewPager2.OnPageChangeCallback? = null
    private var vpProductImagesRef: ViewPager2? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, s: Bundle?): View =
        inflater.inflate(R.layout.fragment_product_detail, container, false)

    override fun onViewCreated(view: View, s: Bundle?) {
        val productId = requireArguments().getString(ARG_PRODUCT_ID).orEmpty()
        val tvBestPrice = view.findViewById<TextView>(R.id.tvBestPrice)
        val tvSupplierAvailable = view.findViewById<TextView>(R.id.tvSupplierAvailable)
        val etBestQty = view.findViewById<EditText>(R.id.etBestQty)
        val btnBestMinus = view.findViewById<View>(R.id.btnBestMinus)
        val btnBestPlus = view.findViewById<View>(R.id.btnBestPlus)
        val btnBestAdd = view.findViewById<View>(R.id.btnBestAdd)
        val vpImages = view.findViewById<ViewPager2>(R.id.vpProductImages).also { vpProductImagesRef = it }
        val llDots = view.findViewById<LinearLayout>(R.id.llImageDots)
        var bestQty = 1L
        var bestOffer: com.example.sarisource.data.ProductOffer? = null

        imagePagerAdapter = ProductImagePagerAdapter(emptyList())
        vpImages.adapter = imagePagerAdapter
        vpImages.offscreenPageLimit = 1

        vm.productDetail.observe(viewLifecycleOwner) { state ->
            when (state) {
                is UiState.Success -> {
                    val p = state.data
                    displayName = p.name
                    view.findViewById<TextView>(R.id.tvName).text = p.name
                    view.findViewById<TextView>(R.id.tvDescription).text = p.description
                    val urls = imageUrlsForProduct(p)
                    imagePagerAdapter.submit(urls)
                    bindImagePageIndicator(llDots, vpImages, urls.size)
                }
                is UiState.Error -> Toast.makeText(requireContext(), state.message, Toast.LENGTH_SHORT).show()
                else -> Unit
            }
        }
        vm.loadProductById(productId)

        etBestQty.setText(bestQty.toString())
        etBestQty.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                bestQty = etBestQty.text.toString().toLongOrNull()?.coerceAtLeast(1) ?: 1
                etBestQty.setText(bestQty.toString())
            }
        }
        btnBestMinus.setOnClickListener {
            bestQty = (etBestQty.text.toString().toLongOrNull() ?: bestQty).minus(1).coerceAtLeast(1)
            etBestQty.setText(bestQty.toString())
        }
        btnBestPlus.setOnClickListener {
            bestQty = (etBestQty.text.toString().toLongOrNull() ?: bestQty).plus(1)
            etBestQty.setText(bestQty.toString())
        }
        btnBestAdd.setOnClickListener {
            bestQty = etBestQty.text.toString().toLongOrNull()?.coerceAtLeast(1) ?: 1
            val offer = bestOffer ?: return@setOnClickListener
            val email = auth.currentEmail()
            if (email.isNullOrBlank()) {
                Toast.makeText(requireContext(), "Please login first", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            vm.addToCart(
                CartItem(
                    buyer_email = email,
                    supplier_product_id = offer.supplierProduct.id,
                    supplier_id = offer.supplier.id,
                    product_id = offer.supplierProduct.product_id,
                    product_name = displayName.ifBlank { offer.supplierProduct.product_id },
                    supplier_name = offer.supplier.business_name,
                    quantity = bestQty,
                    unit_price = offer.supplierProduct.price
                )
            )
        }

        val rv = view.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rvOffers)
        offerAdapter = ProductOfferAdapter(emptyList()) { offer, qty ->
            val email = auth.currentEmail()
            if (email.isNullOrBlank()) {
                Toast.makeText(requireContext(), "Please login first", Toast.LENGTH_SHORT).show()
                return@ProductOfferAdapter
            }
            vm.addToCart(
                CartItem(
                    buyer_email = email,
                    supplier_product_id = offer.supplierProduct.id,
                    supplier_id = offer.supplier.id,
                    product_id = offer.supplierProduct.product_id,
                    product_name = displayName.ifBlank { offer.supplierProduct.product_id },
                    supplier_name = offer.supplier.business_name,
                    quantity = qty,
                    unit_price = offer.supplierProduct.price
                )
            )
        }
        rv.layoutManager = LinearLayoutManager(requireContext())
        rv.adapter = offerAdapter
        vm.offers.observe(viewLifecycleOwner) {
            when (it) {
                is UiState.Success -> {
                    offerAdapter.submit(it.data)
                    val best = it.data.minByOrNull { offer -> offer.supplierProduct.price }
                    bestOffer = best
                    tvBestPrice.text = if (best != null) Formatters.php(best.supplierProduct.price) else "₱0.00"
                    tvSupplierAvailable.text = "${it.data.size} supplier available"
                    btnBestAdd.isEnabled = best != null
                    bestQty = 1L
                    etBestQty.setText(bestQty.toString())
                }
                is UiState.Error -> Toast.makeText(requireContext(), it.message, Toast.LENGTH_SHORT).show()
                else -> Unit
            }
        }
        vm.message.observe(viewLifecycleOwner) { Toast.makeText(requireContext(), it, Toast.LENGTH_SHORT).show() }
        vm.loadOffers(productId)
    }

    override fun onDestroyView() {
        pageIndicatorCallback?.let { cb -> vpProductImagesRef?.unregisterOnPageChangeCallback(cb) }
        pageIndicatorCallback = null
        vpProductImagesRef = null
        super.onDestroyView()
    }

    private fun imageUrlsForProduct(p: Product): List<String> {
        val set = LinkedHashSet<String>()
        if (p.image_url.isNotBlank()) set.add(p.image_url)
        p.images.forEach { if (it.isNotBlank()) set.add(it) }
        return set.toList().ifEmpty { listOf("") }
    }

    private fun bindImagePageIndicator(dots: LinearLayout, vp: ViewPager2, count: Int) {
        pageIndicatorCallback?.let { vp.unregisterOnPageChangeCallback(it) }
        pageIndicatorCallback = null
        dots.removeAllViews()
        if (count <= 1) {
            dots.visibility = View.GONE
            return
        }
        dots.visibility = View.VISIBLE
        val density = resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()
        repeat(count) { i ->
            val dot = View(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(dp(7), dp(7)).apply {
                    marginStart = if (i == 0) 0 else dp(5)
                }
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(0xFFFFFFFF.toInt())
                }
                alpha = if (i == 0) 1f else 0.35f
            }
            dots.addView(dot)
        }
        val cb = object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                for (i in 0 until dots.childCount) {
                    dots.getChildAt(i).alpha = if (i == position) 1f else 0.35f
                }
            }
        }
        vp.registerOnPageChangeCallback(cb)
        pageIndicatorCallback = cb
    }

    companion object {
        private const val ARG_PRODUCT_ID = "arg_product_id"

        fun newInstance(productId: String): ProductDetailFragment =
            ProductDetailFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_PRODUCT_ID, productId)
                }
            }
    }
}

class SuppliersFragment : Fragment() {
    private val vm: RetailerViewModel by activityViewModels()
    private lateinit var adapter: SupplierCardAdapter
    private var full: List<com.example.sarisource.data.Supplier> = emptyList()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, s: Bundle?): View =
        inflater.inflate(R.layout.fragment_suppliers, container, false)

    override fun onViewCreated(view: View, s: Bundle?) {
        val rv = view.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rvSuppliers)
        val search = view.findViewById<EditText>(R.id.etSearchSupplier)
        val tvCount = view.findViewById<TextView>(R.id.tvSupplierCount)
        adapter = SupplierCardAdapter(emptyList()) {
            (activity as? MainActivity)?.openSupplierDetail(it.id, it.business_name)
        }
        rv.layoutManager = GridLayoutManager(requireContext(), 1)
        rv.adapter = adapter
        search.doAfterTextChanged { q ->
            val query = q?.toString().orEmpty()
            val filtered = full.filter {
                it.business_name.contains(query, true) || it.location.contains(query, true)
            }
            adapter.submit(filtered)
            tvCount.text = "${filtered.size} suppliers found"
        }
        vm.suppliers.observe(viewLifecycleOwner) {
            when (it) {
                is UiState.Success -> {
                    full = it.data
                    adapter.submit(it.data)
                    tvCount.text = "${it.data.size} suppliers found"
                }
                is UiState.Error -> Toast.makeText(requireContext(), it.message, Toast.LENGTH_SHORT).show()
                else -> Unit
            }
        }
        vm.loadSuppliers()
    }
}

class SupplierDetailFragment : Fragment() {
    private val repo = FirestoreRepository()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, s: Bundle?): View =
        inflater.inflate(R.layout.fragment_supplier_detail, container, false)

    override fun onViewCreated(view: View, s: Bundle?) {
        val supplierId = requireArguments().getString(ARG_SUPPLIER_ID).orEmpty()
        val name = requireArguments().getString(ARG_NAME).orEmpty()
        val tvTitle = view.findViewById<TextView>(R.id.tvSupplierTitle)
        val tvMeta = view.findViewById<TextView>(R.id.tvSupplierMeta)
        val tvInitial = view.findViewById<TextView>(R.id.tvSupplierInitial)
        val tvCity = view.findViewById<TextView>(R.id.tvSupplierCity)
        val tvRating = view.findViewById<TextView>(R.id.tvSupplierRating)
        val tvDelivery = view.findViewById<TextView>(R.id.tvSupplierDelivery)
        val tvOrders = view.findViewById<TextView>(R.id.tvSupplierOrders)
        val tvVerifiedLabel = view.findViewById<TextView>(R.id.tvVerifiedLabel)
        val tvCatalogTitle = view.findViewById<TextView>(R.id.tvCatalogTitle)
        tvTitle.text = name
        tvInitial.text = name.take(1).uppercase()
        view.findViewById<View>(R.id.btnBackSuppliers).setOnClickListener {
            parentFragmentManager.popBackStack()
        }
        val rv = view.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rvSupplierProducts)
        val adapter = SupplierCatalogAdapter(emptyList()) {
            (activity as? MainActivity)?.openProductDetail(it.id)
        }
        rv.layoutManager = LinearLayoutManager(requireContext())
        rv.adapter = adapter

        lifecycleScope.launch {
            runCatching {
                val supplier = repo.getSupplierById(supplierId)
                val products = repo.getSupplierProductsBySupplier(supplierId)
                supplier to products
            }.onSuccess { (supplier, products) ->
                if (supplier != null) {
                    tvTitle.text = supplier.business_name
                    tvInitial.text = supplier.business_name.take(1).uppercase()
                    tvCity.text = supplier.location
                    tvRating.text = "%.1f".format(supplier.rating)
                    tvDelivery.text = supplier.delivery_time
                    tvOrders.text = "${supplier.total_orders} orders fulfilled"
                    tvMeta.text = if (supplier.description.isBlank()) {
                        "Trusted wholesale supplier in ${supplier.location}."
                    } else {
                        supplier.description
                    }
                    tvVerifiedLabel.visibility = if (supplier.verified) View.VISIBLE else View.GONE
                }
                tvCatalogTitle.text = "Product Catalog (${products.size})"
                adapter.submit(products)
            }.onFailure {
                Toast.makeText(requireContext(), it.message ?: "Failed loading supplier", Toast.LENGTH_SHORT).show()
            }
        }
    }

    companion object {
        private const val ARG_SUPPLIER_ID = "arg_supplier_id"
        private const val ARG_NAME = "arg_name"
        fun newInstance(supplierId: String, name: String): SupplierDetailFragment =
            SupplierDetailFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_SUPPLIER_ID, supplierId)
                    putString(ARG_NAME, name)
                }
            }
    }
}

class CartFragment : Fragment() {
    private val vm: RetailerViewModel by activityViewModels()
    private lateinit var adapter: CartAdapter
    private var paymentMethod = "cod"
    private val mapPickerLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val address = result.data?.getStringExtra(MapPickerActivity.EXTRA_ADDRESS).orEmpty()
            view?.findViewById<EditText>(R.id.etAddress)?.setText(address)
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, s: Bundle?): View =
        inflater.inflate(R.layout.fragment_cart, container, false)

    override fun onViewCreated(view: View, s: Bundle?) {
        val rv = view.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rvCart)
        val tvItemsLabel = view.findViewById<TextView>(R.id.tvItemsLabel)
        val tvItemsValue = view.findViewById<TextView>(R.id.tvItemsValue)
        val tvDeliveryValue = view.findViewById<TextView>(R.id.tvDeliveryValue)
        val tvTotalValue = view.findViewById<TextView>(R.id.tvTotalValue)
        val etAddress = view.findViewById<EditText>(R.id.etAddress)
        val etNotes = view.findViewById<EditText>(R.id.etNotes)
        val btnMap = view.findViewById<View>(R.id.btnMap)
        val btnPaymentCod = view.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnPaymentCod)
        val btnPaymentCard = view.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnPaymentCard)
        val btnPlace = view.findViewById<View>(R.id.btnPlaceOrder)
        val cartContent = view.findViewById<View>(R.id.cartContent)
        val emptyState = view.findViewById<View>(R.id.emptyCartState)
        val btnBrowseProducts = view.findViewById<View>(R.id.btnBrowseProducts)

        adapter = CartAdapter(
            emptyList(),
            onMinus = { if (it.quantity > 1) vm.updateCartQuantity(it.id, it.quantity - 1) },
            onPlus = { vm.updateCartQuantity(it.id, it.quantity + 1) },
            onDelete = { vm.deleteCartItem(it.id) },
            onQtyChanged = { item, newQty -> vm.updateCartQuantity(item.id, newQty) }
        )
        rv.layoutManager = LinearLayoutManager(requireContext())
        rv.adapter = adapter

        btnMap.setOnClickListener {
            mapPickerLauncher.launch(Intent(requireContext(), MapPickerActivity::class.java))
        }
        fun updatePaymentButtons() {
            val selectedBg = android.content.res.ColorStateList.valueOf(
                ContextCompat.getColor(requireContext(), R.color.ss_drawer_active_bg)
            )
            val defaultBg = android.content.res.ColorStateList.valueOf(
                ContextCompat.getColor(requireContext(), android.R.color.white)
            )
            val selectedColor = ContextCompat.getColor(requireContext(), R.color.ss_primary)
            val normalColor = ContextCompat.getColor(requireContext(), R.color.ss_drawer_text)

            val codSelected = paymentMethod == "cod"
            btnPaymentCod.backgroundTintList = if (codSelected) selectedBg else defaultBg
            btnPaymentCard.backgroundTintList = if (codSelected) defaultBg else selectedBg
            btnPaymentCod.setTextColor(if (codSelected) selectedColor else normalColor)
            btnPaymentCard.setTextColor(if (codSelected) normalColor else selectedColor)
            btnPaymentCod.iconTint = android.content.res.ColorStateList.valueOf(if (codSelected) selectedColor else normalColor)
            btnPaymentCard.iconTint = android.content.res.ColorStateList.valueOf(if (codSelected) normalColor else selectedColor)
        }
        btnPaymentCod.setOnClickListener {
            paymentMethod = "cod"
            updatePaymentButtons()
        }
        btnPaymentCard.setOnClickListener {
            paymentMethod = "card"
            updatePaymentButtons()
        }
        updatePaymentButtons()
        btnPlace.setOnClickListener {
            val address = etAddress.text?.toString().orEmpty()
            val notes = etNotes.text?.toString().orEmpty()
            if (address.isBlank()) {
                Toast.makeText(requireContext(), "Delivery address is required", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (paymentMethod == "cod") {
                vm.placeOrderCod(address, notes)
            } else {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://checkout.stripe.com")))
            }
        }
        btnBrowseProducts.setOnClickListener {
            activity?.findViewById<BottomNavigationView>(R.id.bottomNav)?.selectedItemId = R.id.nav_browse
        }
        vm.cartItems.observe(viewLifecycleOwner) {
            when (it) {
                is UiState.Success -> {
                    adapter.submit(it.data)
                    val total = it.data.sumOf { ci -> ci.unit_price * ci.quantity }
                    val itemCount = it.data.sumOf { ci -> ci.quantity }.toInt()
                    tvItemsLabel.text = "Items ($itemCount)"
                    tvItemsValue.text = Formatters.php(total)
                    tvDeliveryValue.text = "Free"
                    tvTotalValue.text = Formatters.php(total)
                    val isEmpty = it.data.isEmpty()
                    emptyState.visibility = if (isEmpty) View.VISIBLE else View.GONE
                    cartContent.visibility = if (isEmpty) View.GONE else View.VISIBLE
                }
                is UiState.Error -> Toast.makeText(requireContext(), it.message, Toast.LENGTH_SHORT).show()
                else -> Unit
            }
        }
        vm.message.observe(viewLifecycleOwner) { Toast.makeText(requireContext(), it, Toast.LENGTH_SHORT).show() }
        vm.loadCart()
    }
}

class OrdersFragment : Fragment() {
    private val vm: RetailerViewModel by activityViewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, s: Bundle?): View =
        inflater.inflate(R.layout.fragment_orders, container, false)

    override fun onViewCreated(view: View, s: Bundle?) {
        val rv = view.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rvOrders)
        val tvEmpty = view.findViewById<View>(R.id.tvEmpty)
        val adapter = OrderAdapter(emptyList(), onTrack = { order ->
            (activity as? MainActivity)?.openOrderTracking(order.id)
        })
        rv.layoutManager = LinearLayoutManager(requireContext())
        rv.adapter = adapter
        vm.orders.observe(viewLifecycleOwner) {
            when (it) {
                is UiState.Success -> {
                    adapter.submit(it.data)
                    tvEmpty.visibility = if (it.data.isEmpty()) View.VISIBLE else View.GONE
                }
                is UiState.Error -> Toast.makeText(requireContext(), it.message, Toast.LENGTH_SHORT).show()
                else -> Unit
            }
        }
        vm.loadOrders()
    }
}

class OrderTrackingFragment : Fragment() {
    private val vm: RetailerViewModel by activityViewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, s: Bundle?): View =
        inflater.inflate(R.layout.fragment_order_tracking, container, false)

    override fun onViewCreated(view: View, s: Bundle?) {
        val orderId = arguments?.getString(ARG_ORDER_ID) ?: return

        view.findViewById<View>(R.id.btnBack).setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        val tvOrderNumber = view.findViewById<TextView>(R.id.tvOrderNumber)
        val tvPlacedDate = view.findViewById<TextView>(R.id.tvPlacedDate)
        val tvStatus = view.findViewById<TextView>(R.id.tvStatus)
        val tvCity = view.findViewById<TextView>(R.id.tvCity)
        val tvFullAddress = view.findViewById<TextView>(R.id.tvFullAddress)
        val tvTotal = view.findViewById<TextView>(R.id.tvTotal)
        val tvNotes = view.findViewById<TextView>(R.id.tvNotes)
        val notesSection = view.findViewById<View>(R.id.notesSection)
        val itemsContainer = view.findViewById<LinearLayout>(R.id.itemsContainer)

        val tvSupplierInitial = view.findViewById<TextView>(R.id.tvSupplierInitial)
        val tvSupplierName = view.findViewById<TextView>(R.id.tvSupplierName)
        val tvSupplierCity = view.findViewById<TextView>(R.id.tvSupplierCity)
        val tvSupplierRating = view.findViewById<TextView>(R.id.tvSupplierRating)

        vm.trackingOrder.observe(viewLifecycleOwner) { state ->
            if (state !is UiState.Success) return@observe
            val order = state.data

            tvOrderNumber.text = "Order #${order.id.takeLast(7).uppercase()}"
            val dateFormat = SimpleDateFormat("MMMM dd, yyyy 'at' h:mm a", Locale.US)
            tvPlacedDate.text = "Placed on ${dateFormat.format(Date(order.created_at))}"

            applyStatusChip(tvStatus, order.status)
            applyTimeline(view, order.status)

            val addressParts = order.delivery_address.split(",").map { it.trim() }
            tvCity.text = if (addressParts.size >= 2) addressParts.takeLast(3).first() else "Delivery"
            tvFullAddress.text = order.delivery_address.ifBlank { "No address provided" }

            itemsContainer.removeAllViews()
            order.items.forEach { item ->
                val row = LinearLayout(requireContext()).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { topMargin = 8 }
                }

                val tvItem = TextView(requireContext()).apply {
                    text = "${item.quantity}x  ${item.product_name}"
                    textSize = 14f
                    setTextColor(ContextCompat.getColor(requireContext(), R.color.ss_text))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                }

                val tvSubtotal = TextView(requireContext()).apply {
                    text = Formatters.php(item.subtotal)
                    textSize = 14f
                    setTextColor(ContextCompat.getColor(requireContext(), R.color.ss_text))
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                }

                val tvDetail = TextView(requireContext()).apply {
                    text = "${item.quantity} x ${Formatters.php(item.unit_price)}"
                    textSize = 12f
                    setTextColor(ContextCompat.getColor(requireContext(), R.color.ss_muted))
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { topMargin = 2 }
                }

                val col = LinearLayout(requireContext()).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                }

                row.addView(tvItem)
                row.addView(tvSubtotal)

                col.addView(row)
                col.addView(tvDetail)
                itemsContainer.addView(col)
            }

            tvTotal.text = Formatters.php(order.total_amount)

            if (order.notes.isNotBlank()) {
                notesSection.visibility = View.VISIBLE
                tvNotes.text = "Payment: ${order.notes.ifBlank { "cod" }}"
            }
        }

        vm.trackingSupplier.observe(viewLifecycleOwner) { state ->
            if (state !is UiState.Success) return@observe
            val supplier = state.data
            tvSupplierInitial.text = supplier.business_name.firstOrNull()?.uppercase() ?: "S"
            tvSupplierName.text = supplier.business_name
            tvSupplierCity.text = supplier.location
            tvSupplierRating.text = supplier.rating.toString()
        }

        vm.loadOrderTracking(orderId)
    }

    private fun applyStatusChip(tv: TextView, status: String) {
        val (bgRes, textColor, icon) = when (status) {
            "pending" -> Triple(R.drawable.bg_status_chip_pending, "#92400E", R.drawable.ic_clock_outline_24)
            "confirmed" -> Triple(R.drawable.bg_status_chip_confirmed, "#166534", R.drawable.ic_check_circle_24)
            "preparing", "shipped" -> Triple(R.drawable.bg_status_chip_confirmed, "#1E40AF", R.drawable.ic_truck_outline_24)
            "delivered" -> Triple(R.drawable.bg_status_chip_confirmed, "#166534", R.drawable.ic_delivered_24)
            "cancelled" -> Triple(R.drawable.bg_status_chip_default, "#991B1B", R.drawable.ic_close_20)
            else -> Triple(R.drawable.bg_status_chip_default, "#6B7280", R.drawable.ic_clock_outline_24)
        }
        tv.setBackgroundResource(bgRes)
        tv.setTextColor(android.graphics.Color.parseColor(textColor))
        tv.text = status.replaceFirstChar { it.uppercase() }
        val d = ContextCompat.getDrawable(requireContext(), icon)?.apply {
            setBounds(0, 0, 36, 36)
            setTint(android.graphics.Color.parseColor(textColor))
        }
        tv.setCompoundDrawables(d, null, null, null)
    }

    private fun applyTimeline(view: View, status: String) {
        val stepsActive = when (status) {
            "pending" -> 1
            "confirmed" -> 2
            "preparing", "shipped" -> 3
            "delivered" -> 4
            else -> 0
        }

        val primaryColor = ContextCompat.getColor(requireContext(), R.color.ss_primary)
        val mutedColor = ContextCompat.getColor(requireContext(), R.color.ss_muted)
        val textColor = ContextCompat.getColor(requireContext(), R.color.ss_text)

        data class StepViews(val dot: View, val icon: ImageView, val line: View?, val title: TextView, val desc: TextView)

        val steps = listOf(
            StepViews(
                view.findViewById(R.id.dot1), view.findViewById(R.id.icon1),
                view.findViewById(R.id.line1), view.findViewById(R.id.title1), view.findViewById(R.id.desc1)
            ),
            StepViews(
                view.findViewById(R.id.dot2), view.findViewById(R.id.icon2),
                view.findViewById(R.id.line2), view.findViewById(R.id.title2), view.findViewById(R.id.desc2)
            ),
            StepViews(
                view.findViewById(R.id.dot3), view.findViewById(R.id.icon3),
                view.findViewById(R.id.line3), view.findViewById(R.id.title3), view.findViewById(R.id.desc3)
            ),
            StepViews(
                view.findViewById(R.id.dot4), view.findViewById(R.id.icon4),
                null, view.findViewById(R.id.title4), view.findViewById(R.id.desc4)
            )
        )

        steps.forEachIndexed { index, step ->
            val active = index < stepsActive
            step.dot.setBackgroundResource(
                if (active) R.drawable.bg_timeline_dot_active else R.drawable.bg_timeline_dot_inactive
            )
            step.icon.setColorFilter(if (active) primaryColor else mutedColor)
            step.line?.setBackgroundColor(if (active) primaryColor else ContextCompat.getColor(requireContext(), R.color.ss_divider))
            step.title.setTextColor(if (active) textColor else mutedColor)
        }
    }

    companion object {
        private const val ARG_ORDER_ID = "order_id"
        fun newInstance(orderId: String) = OrderTrackingFragment().apply {
            arguments = Bundle().apply { putString(ARG_ORDER_ID, orderId) }
        }
    }
}
