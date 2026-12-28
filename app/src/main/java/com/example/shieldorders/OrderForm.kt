package com.example.shieldorders

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel

val customerFields = listOf("Customer Name", "School Name", "Contact", "Address", "Delivery Date")
val shields = listOf("Color Awards Set", "Mold 2 Tone Award", "Mold Black", "PVC Award",
    "Black Award", "Crystal Shields", "6X8\"/5X7\" Shields", "UV Shields")
val medals = listOf("Fancy Medal", "Chrome Medal", "Jali Medal", "3D Medal")
val colors = listOf("Dark Blue", "Sky Blue", "Red", "Green", "Yellow")
const val BOX_CATEGORY = "6X8\"/5X7\" Shields"

class Item {
    var detail by mutableStateOf("")
    var quantity by mutableStateOf("")
    var price by mutableStateOf("")
    var box by mutableStateOf(false)
    var boxPrice by mutableStateOf("")
    val colorQty = mutableStateMapOf<String, String>() // ticked colors only

    fun count(isMedal: Boolean): Long =
        if (isMedal) colorQty.values.sumOf { it.num() } else quantity.num()

    fun total(isMedal: Boolean): Long =
        count(isMedal) * (price.num() + if (box) boxPrice.num() else 0L)
}

fun String.num(): Long = toLongOrNull() ?: 0L

class OrderViewModel : ViewModel() {
    val customer = mutableStateMapOf<String, String>()
    val shieldItems = shields.associateWith { Item() }
    val medalItems = medals.associateWith { Item() }
    val grandTotal: Long
        get() = shieldItems.values.sumOf { it.total(false) } +
            medalItems.values.sumOf { it.total(true) }
}
