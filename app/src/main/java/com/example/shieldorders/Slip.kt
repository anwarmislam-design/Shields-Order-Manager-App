package com.example.shieldorders

import android.graphics.*
import android.text.*

private const val NAVY = 0xFF17365D.toInt()

fun makeSlip(vm: OrderViewModel, o: Order): Bitmap {
    val pic = Picture()
    val c = pic.beginRecording(1080, 20000)
    val p = TextPaint(Paint.ANTI_ALIAS_FLAG)
    var y = 50f
    fun text(s: String, x: Float, w: Int, size: Float, bold: Boolean = false, color: Int = Color.DKGRAY): Int {
        p.textSize = size; p.color = color
        p.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        val l = StaticLayout.Builder.obtain(s, 0, s.length, p, w).build()
        c.save(); c.translate(x, y); l.draw(c); c.restore()
        return l.height
    }
    fun line(s: String, size: Float, x: Float = 60f, w: Int = 960) { y += text(s, x, w, size, true, NAVY) + 8 }
    fun row(label: String, value: String) {
        val a = text(label, 60f, 390, 30f)
        val b = text(value, 470f, 550, 30f, true, Color.BLACK)
        y += maxOf(a, b) + 12
    }
    fun head(s: String) {
        y += 14
        p.color = NAVY; c.drawRoundRect(50f, y, 1030f, y + 56, 12f, 12f, p)
        y += 9; text(s, 70f, 940, 30f, true, Color.WHITE); y += 62
    }
    val logo = runCatching {
        vm.getApplication<android.app.Application>().assets.open("ma_logo.png").use { BitmapFactory.decodeStream(it) }
    }.getOrNull()
    val x = if (logo != null) 250f else 60f
    if (logo != null) c.drawBitmap(logo, null, RectF(60f, y, 220f, y + 140), Paint(Paint.FILTER_BITMAP_FLAG))
    line(vm.setting("business", "MUGHAL ARTS"), 58f, x, 1020 - x.toInt())
    line(vm.setting("phone", "03455267175"), 28f, x, 1020 - x.toInt())
    line(vm.setting("address", "Kiyani Road Rawalpindi"), 28f, x, 1020 - x.toInt())
    y = maxOf(y, 210f)
    line("AGREEMENT SLIP", 42f)
    row("Order Number", o.number())
    row("Date", date(o.num("date")))
    head("CUSTOMER INFORMATION")
    listOf("name" to "Customer Name", "school" to "School Name", "contact" to "Contact", "address" to "Address")
        .forEach { row(it.second, o.text(it.first)) }
    fun item(name: String, detail: String, qty: Long, price: Long, total: Long, extra: String) {
        if (qty == 0L && price == 0L && detail.isBlank() && extra.isBlank()) return
        line(name, 32f)
        if (detail.isNotBlank()) row("Detail", detail)
        if (extra.isNotBlank()) row("Extra", extra)
        row("$qty x Rs $price", "Rs $total")
    }
    head("SHIELDS DETAILS")
    shields.forEachIndexed { i, n ->
        val box = if (o.text("s$i.box") == "1") "Box: Rs ${o.num("s$i.bp")} each" else ""
        item(n, o.text("s$i.d"), o.num("s$i.q"), o.num("s$i.p"), o.shieldTotal(i), box)
    }
    head("MEDALS DETAILS")
    medals.forEachIndexed { i, n ->
        val cols = colors.indices.filter { o.num("m$i.c$it") > 0 }
            .joinToString { "${colors[it]}: ${o.num("m$i.c$it")}" }
        item(n, o.text("m$i.d"), o.medalQty(i), o.num("m$i.p"), o.medalTotal(i), cols)
    }
    head("PAYMENT DETAILS")
    row("Total Amount", "Rs ${o.total()}")
    row("Advance Payment", "Rs ${o.num("advance")}")
    row("Remaining Balance", "Rs ${o.total() - o.num("advance")}")
    row("Payment Status", if (o.paid()) "Paid" else "Pending")
    row("Delivery Date", date(o.num("delivery")))
    if (o.text("notes").isNotBlank()) { head("SPECIAL INSTRUCTIONS"); line(o.text("notes"), 30f) }
    y += 20
    line(vm.setting("footer", "Thank you for your order!"), 32f)
    pic.endRecording()
    val bmp = Bitmap.createBitmap(1080, y.toInt() + 40, Bitmap.Config.ARGB_8888)
    Canvas(bmp).apply { drawColor(Color.WHITE); drawPicture(pic) }
    return bmp
}
