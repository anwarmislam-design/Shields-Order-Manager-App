package com.example.shieldorders

import android.app.Application
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

val shields = listOf("Color Awards", "Mold 2 Tone Award", "Mold Black", "PVC Award",
    "Black Award", "Crystal Shields", "6X8\"/5X7\" Shields", "UV Shields")
val medals = listOf("Fancy Medal", "Chrome Medal", "Jali Medal", "3D Medal")
val colors = listOf("Dark Blue", "Sky Blue", "Red", "Green", "Yellow")
const val BOX = 6
const val UV = 7
val sizes = listOf("Large", "Medium", "Small")

typealias Order = Map<String, String>
fun Order.text(k: String) = this[k] ?: ""
fun Order.num(k: String) = this[k]?.toLongOrNull() ?: 0L
fun Order.shieldTotal(i: Int) = if (i == UV)
    sizes.indices.sumOf { num("s$i.q$it") * num("s$i.p$it") } else
    num("s$i.q") * (num("s$i.p") + if (text("s$i.box") == "1") num("s$i.bp") else 0L)
fun Order.medalQty(i: Int) = colors.indices.sumOf { num("m$i.c$it") }
fun Order.medalTotal(i: Int) = medalQty(i) * num("m$i.p")
fun Order.extras() = keys.filter { it.startsWith("x") && it.endsWith(".on") }
    .map { it.drop(1).dropLast(3).toInt() }.sorted()
fun Order.extraTotal(n: Int) = num("x$n.p") * num("x$n.q")
fun Order.total() = extras().sumOf { extraTotal(it) } + shields.indices.sumOf { shieldTotal(it) } + medals.indices.sumOf { medalTotal(it) }
fun Order.items() = sizes.indices.sumOf { num("s$UV.q$it") } + extras().sumOf { num("x$it.q") } + shields.indices.sumOf { num("s$it.q") } + medals.indices.sumOf { medalQty(it) }
fun Order.number() = "SM-" + text("id").padStart(4, '0')
fun Order.paid() = text("paid") == "1"
fun date(ms: Long): String = if (ms == 0L) "" else
    SimpleDateFormat("dd MMM yyyy", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date(ms))

class OrderViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("data", 0)
    var orders by mutableStateOf(load())
    val form = mutableStateMapOf<String, String>()
    var screen by mutableStateOf("home")
    var current by mutableStateOf<Order>(emptyMap())

    private fun load(): List<Order> {
        val a = JSONArray(prefs.getString("orders", "[]"))
        return (0 until a.length()).map { n ->
            val o = a.getJSONObject(n)
            o.keys().asSequence().associateWith { o.getString(it) }
        }
    }
    fun newOrder() { form.clear(); screen = "new" }
    fun edit(o: Order) { form.clear(); form.putAll(o); screen = "new" }
    fun show(o: Order) { current = o; screen = "slip" }
    fun save() {
        if (form.isEmpty()) return
        val o = form.toMutableMap()
        if (o["id"] == null) {
            o["id"] = ((orders.maxOfOrNull { it.num("id") } ?: 0L) + 1).toString()
            o["date"] = System.currentTimeMillis().toString()
        }
        orders = listOf<Order>(o) + orders.filter { it["id"] != o["id"] }
        prefs.edit().putString("orders", JSONArray(orders.map { JSONObject(it) }).toString()).apply()
        form.clear()
        show(o)
    }
    fun delete(o: Order) {
        orders = orders.filter { it["id"] != o["id"] }
        prefs.edit().putString("orders", JSONArray(orders.map { JSONObject(it) }).toString()).apply()
        screen = "orders"
    }
    fun setting(k: String, def: String) = prefs.getString(k, def) ?: def
    fun setSetting(k: String, v: String) = prefs.edit().putString(k, v).apply()
}
