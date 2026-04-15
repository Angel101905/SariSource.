package com.example.sarisource.ui.retailer

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.sarisource.R
import com.google.android.gms.location.LocationServices
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.FloatingActionButton
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import java.util.Locale

class MapPickerActivity : AppCompatActivity() {
    private lateinit var mapView: MapView
    private lateinit var etSearch: EditText
    private lateinit var btnClearSearch: ImageButton
    private lateinit var rvSuggestions: RecyclerView
    private lateinit var tvPlaceName: TextView
    private lateinit var tvPlaceDetail: TextView
    private lateinit var tvCoords: TextView

    private var selectedAddress = ""
    private var selectedLat = 0.0
    private var selectedLng = 0.0

    private val searchHandler = Handler(Looper.getMainLooper())
    private var searchRunnable: Runnable? = null
    private val suggestionAdapter = SuggestionAdapter { address ->
        onSuggestionClicked(address)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Configuration.getInstance().load(this, getSharedPreferences("osmdroid", MODE_PRIVATE))
        Configuration.getInstance().userAgentValue = packageName

        setContentView(R.layout.activity_map_picker)

        mapView = findViewById(R.id.mapView)
        tvPlaceName = findViewById(R.id.tvPlaceName)
        tvPlaceDetail = findViewById(R.id.tvPlaceDetail)
        tvCoords = findViewById(R.id.tvCoords)
        etSearch = findViewById(R.id.etSearch)
        btnClearSearch = findViewById(R.id.btnClearSearch)
        rvSuggestions = findViewById(R.id.rvSuggestions)
        val btnConfirm = findViewById<MaterialButton>(R.id.btnConfirm)
        val btnBack = findViewById<ImageButton>(R.id.btnBack)
        val fabMyLocation = findViewById<FloatingActionButton>(R.id.fabMyLocation)

        val cartoPositron = XYTileSource(
            "CartoDB-Positron", 0, 19, 256, ".png",
            arrayOf(
                "https://a.basemaps.cartocdn.com/light_all/",
                "https://b.basemaps.cartocdn.com/light_all/",
                "https://c.basemaps.cartocdn.com/light_all/"
            )
        )
        mapView.setTileSource(cartoPositron)
        mapView.setMultiTouchControls(true)
        mapView.controller.setZoom(15.0)
        mapView.controller.setCenter(GeoPoint(10.3157, 123.8854))

        val eventsOverlay = MapEventsOverlay(object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                hideSuggestions()
                hideKeyboard()
                resolveAndUpdate(p)
                return true
            }
            override fun longPressHelper(p: GeoPoint): Boolean = false
        })
        mapView.overlays.add(eventsOverlay)

        rvSuggestions.layoutManager = LinearLayoutManager(this)
        rvSuggestions.adapter = suggestionAdapter

        setupSearchAutocomplete()

        btnBack.setOnClickListener { finish() }

        btnConfirm.setOnClickListener {
            if (selectedAddress.isBlank()) {
                Toast.makeText(this, "Tap the map to select a location", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            setResult(RESULT_OK, Intent().putExtra(EXTRA_ADDRESS, selectedAddress))
            finish()
        }

        fabMyLocation.setOnClickListener { goToMyLocation() }

        etSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                val query = etSearch.text.toString()
                hideSuggestions()
                hideKeyboard()
                searchPlace(query)
                true
            } else false
        }

        goToMyLocation()
    }

    private fun setupSearchAutocomplete() {
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val query = s?.toString().orEmpty()
                btnClearSearch.visibility = if (query.isNotEmpty()) View.VISIBLE else View.GONE

                searchRunnable?.let { searchHandler.removeCallbacks(it) }

                if (query.length < 2) {
                    hideSuggestions()
                    return
                }

                searchRunnable = Runnable { fetchSuggestions(query) }
                searchHandler.postDelayed(searchRunnable!!, 400)
            }
        })

        btnClearSearch.setOnClickListener {
            etSearch.text.clear()
            hideSuggestions()
            etSearch.requestFocus()
        }
    }

    private fun fetchSuggestions(query: String) {
        Thread {
            val geocoder = Geocoder(this, Locale.getDefault())
            val results = runCatching {
                @Suppress("DEPRECATION")
                geocoder.getFromLocationName(query, 5) ?: emptyList()
            }.getOrDefault(emptyList())

            runOnUiThread {
                if (results.isNotEmpty() && etSearch.text.toString().length >= 2) {
                    suggestionAdapter.submit(results)
                    rvSuggestions.visibility = View.VISIBLE
                } else {
                    hideSuggestions()
                }
            }
        }.start()
    }

    private fun onSuggestionClicked(address: Address) {
        hideSuggestions()
        hideKeyboard()
        val fullAddress = address.getAddressLine(0) ?: ""
        etSearch.setText(fullAddress)
        etSearch.setSelection(etSearch.text.length)

        val point = GeoPoint(address.latitude, address.longitude)
        mapView.controller.setZoom(16.0)
        resolveAndUpdate(point)
    }

    private fun hideSuggestions() {
        rvSuggestions.visibility = View.GONE
        suggestionAdapter.submit(emptyList())
    }

    private fun hideKeyboard() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(etSearch.windowToken, 0)
    }

    private fun resolveAndUpdate(point: GeoPoint) {
        selectedLat = point.latitude
        selectedLng = point.longitude
        mapView.controller.animateTo(point)
        tvCoords.text = "%.6f,  %.6f".format(selectedLat, selectedLng)

        val geocoder = Geocoder(this, Locale.getDefault())
        runCatching {
            @Suppress("DEPRECATION")
            geocoder.getFromLocation(point.latitude, point.longitude, 1)?.firstOrNull()
        }.onSuccess { addr ->
            if (addr != null) {
                val locality = addr.locality ?: addr.subAdminArea ?: ""
                val subLocality = addr.subLocality ?: addr.thoroughfare ?: ""
                tvPlaceName.text = if (subLocality.isNotBlank()) "$subLocality, $locality" else locality.ifBlank { "Selected Location" }
                val detail = listOfNotNull(addr.adminArea, addr.postalCode).joinToString(", ")
                tvPlaceDetail.text = if (locality.isNotBlank()) "$locality, $detail" else detail
                selectedAddress = addr.getAddressLine(0) ?: "$selectedLat, $selectedLng"
            } else {
                tvPlaceName.text = "Selected Location"
                tvPlaceDetail.text = ""
                selectedAddress = "$selectedLat, $selectedLng"
            }
        }.onFailure {
            tvPlaceName.text = "Selected Location"
            tvPlaceDetail.text = ""
            selectedAddress = "$selectedLat, $selectedLng"
        }
    }

    private fun searchPlace(query: String) {
        if (query.isBlank()) return
        val geocoder = Geocoder(this, Locale.getDefault())
        runCatching {
            @Suppress("DEPRECATION")
            geocoder.getFromLocationName(query, 1)?.firstOrNull()
        }.onSuccess { addr ->
            if (addr != null) {
                val point = GeoPoint(addr.latitude, addr.longitude)
                mapView.controller.setZoom(16.0)
                resolveAndUpdate(point)
            } else {
                Toast.makeText(this, "Place not found", Toast.LENGTH_SHORT).show()
            }
        }.onFailure {
            Toast.makeText(this, "Search failed: ${it.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun goToMyLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 1001)
            return
        }
        LocationServices.getFusedLocationProviderClient(this).lastLocation.addOnSuccessListener { loc ->
            if (loc != null) {
                val point = GeoPoint(loc.latitude, loc.longitude)
                mapView.controller.setZoom(17.0)
                resolveAndUpdate(point)
            }
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 1001 && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            goToMyLocation()
        }
    }

    override fun onResume() {
        super.onResume()
        mapView.onResume()
    }

    override fun onPause() {
        super.onPause()
        mapView.onPause()
    }

    companion object {
        const val EXTRA_ADDRESS = "extra_address"
    }
}

private class SuggestionAdapter(
    private val onClick: (Address) -> Unit
) : RecyclerView.Adapter<SuggestionAdapter.VH>() {
    private var items: List<Address> = emptyList()

    fun submit(data: List<Address>) {
        items = data
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_search_suggestion, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(items[position], onClick)
    override fun getItemCount(): Int = items.size

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        fun bind(address: Address, onClick: (Address) -> Unit) {
            val text = address.getAddressLine(0) ?: "${address.latitude}, ${address.longitude}"
            itemView.findViewById<TextView>(R.id.tvSuggestion).text = text
            itemView.setOnClickListener { onClick(address) }
        }
    }
}
