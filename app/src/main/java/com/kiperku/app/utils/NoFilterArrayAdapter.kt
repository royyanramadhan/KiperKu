package com.kiperku.app.utils

import android.content.Context
import android.widget.ArrayAdapter
import android.widget.Filter

/**
 * Adapter untuk dropdown (ExposedDropdownMenu) yang SELALU menampilkan semua item,
 * walaupun field sudah terisi (mis. setelah rotasi layar atau mode edit).
 */
class NoFilterArrayAdapter(context: Context, private val items: List<String>) :
    ArrayAdapter<String>(context, android.R.layout.simple_list_item_1, items) {

    private val allPass = object : Filter() {
        override fun performFiltering(constraint: CharSequence?) = FilterResults().apply {
            values = items
            count = items.size
        }

        override fun publishResults(constraint: CharSequence?, results: FilterResults?) {
            notifyDataSetChanged()
        }
    }

    override fun getFilter(): Filter = allPass
}
