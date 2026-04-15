package com.example.sarisource.ui.retailer

import android.view.View
import android.widget.AdapterView

class SimpleItemSelectedListener(
    private val onSelected: (String) -> Unit
) : AdapterView.OnItemSelectedListener {
    override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
        onSelected(parent?.getItemAtPosition(position)?.toString().orEmpty())
    }

    override fun onNothingSelected(parent: AdapterView<*>?) = Unit
}
