package com.example.shieldorders

import android.graphics.*
import android.text.*

private const val NAVY = 0xFF002F6C.toInt()
private const val GRID = 0xFFBBBBBB.toInt()

private class Line(val name: String, val qty: Long, val price: Long)

private fun lines(o: Order): List<Line> {
    val list = mutableListOf<Line>()
    fun add(title: String, extra: List<String>, qty: Long, price: Long) {
        if (qty == 0L && price == 0L && extra.all { it.isBlank() }) return
        list += Line((listOf(title) + extra).filter { it.isNotBlank() }.joinToString("\n"), qty, price)
    }
    shields.forEachIndexed { i, n ->
        if (i == UV) {
            var detail = o.text("s$i.d")
            sizes.forEachIndexed { k, size ->
                val q = o.num("s$i.q$k")
                val price = o.num("s$i.p$k")
                if (q != 0L || price != 0L) {
                    add("$n - $size", listOf(detail), q, price)
                    detail = ""
                }
            }
            add(n, listOf(detail), 0, 0)
            return@forEachIndexed
        }
        val box = if (o.text("s$i.box") == "1") o.num("s$i.bp") else 0L
        val note = if (o.text("s$i.box") == "1") "With box (Rs $box each, included)" else ""
        add(n, listOf(o.text("s$i.d"), note), o.num("s$i.q"), o.num("s$i.p") + box)
    }
    medals.forEachIndexed { i, n ->
        val cols = colors.indices.filter { o.num("m$i.c$it") > 0 }
            .joinToString { "${colors[it]}: ${o.num("m$i.c$it")}" }
        add(n, listOf(o.text("m$i.d"), cols), o.medalQty(i), o.num("m$i.p"))
    }
    o.extras().forEach {
        val title = o.text("x$it.t")
        add(title.ifBlank { "Extra Item" }, listOf(o.text("x$it.d")), o.num("x$it.q"), o.num("x$it.p"))
    }
    return list
}

fun makeSlip(vm: OrderViewModel, o: Order): Bitmap {
    val pic = Picture()
    val c = pic.beginRecording(1240, 30000)
    val p = TextPaint(Paint.ANTI_ALIAS_FLAG)
    fun text(s: String, x: Float, y: Float, w: Int, size: Float = 26f, bold: Boolean = false,
             color: Int = Color.BLACK, right: Boolean = false): Float {
        p.style = Paint.Style.FILL; p.textSize = size; p.color = color
        p.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        val l = StaticLayout.Builder.obtain(s, 0, s.length, p, w)
            .setAlignment(if (right) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL).build()
        c.save(); c.translate(x, y); l.draw(c); c.restore()
        return l.height.toFloat()
    }
    fun box(l: Float, t: Float, r: Float, b: Float, color: Int, fill: Boolean = true) {
        p.color = color; p.style = if (fill) Paint.Style.FILL else Paint.Style.STROKE
        p.strokeWidth = 2f; c.drawRect(l, t, r, b, p)
    }

    val logo = runCatching {
        vm.getApplication<android.app.Application>().assets.open("ma_logo.png").use { BitmapFactory.decodeStream(it) }
    }.getOrNull()
    if (logo != null) c.drawBitmap(logo, null, RectF(60f, 50f, 210f, 200f), Paint(Paint.FILTER_BITMAP_FLAG))
    text("Agreement Slip", 560f, 70f, 620, 62f, true, NAVY, true)

    var left = 220f
    left += text(vm.setting("business", "MUGHAL ARTS"), 60f, left, 560, 34f, true)
    left += text(vm.setting("address", "Kiyani Road Rawalpindi"), 60f, left, 560)
    left += text("Phone: " + vm.setting("phone", "03455267175"), 60f, left, 560)
    listOf("Date" to date(o.num("date")), "Slip #" to o.number(), "Delivery" to date(o.num("delivery")),
        "Status" to if (o.paid()) "Paid" else "Pending").forEachIndexed { i, (k, v) ->
        text(k, 750f, 220f + i * 38, 160, bold = true)
        text(v, 910f, 220f + i * 38, 270, right = true)
    }

    var y = maxOf(left, 380f) + 20
    box(60f, y, 620f, y + 50, NAVY)
    text("Customer", 75f, y + 9, 500, bold = true, color = Color.WHITE)
    y += 62
    listOf("name" to "Name", "school" to "School", "contact" to "Contact", "address" to "Address").forEach { (k, label) ->
        y += text("$label: ${o.text(k)}", 75f, y, 1090) + 4
    }
    y += 30

    val xs = floatArrayOf(60f, 130f, 700f, 820f, 990f, 1180f)
    fun row(cells: List<String>, header: Boolean = false) {
        var h = 46f
        if (header) box(60f, y, 1180f, y + h, NAVY)
        cells.forEachIndexed { i, s ->
            val used = text(s, xs[i] + 10, y + 8, (xs[i + 1] - xs[i] - 20).toInt(), 25f, header,
                if (header) Color.WHITE else Color.BLACK, i > 1)
            h = maxOf(h, used + 16)
        }
        for (i in 0..4) box(xs[i], y, xs[i + 1], y + h, GRID, false)
        y += h
    }
    row(listOf("#", "Description", "Qty", "Unit Price", "Amount"), true)
    val items = lines(o)
    items.forEachIndexed { i, it ->
        row(listOf("${i + 1}", it.name, "${it.qty}", "Rs ${it.price}", "Rs ${it.qty * it.price}"))
    }
    repeat(maxOf(0, 6 - items.size)) { row(listOf("", "", "", "", "")) }

    val top = y
    val note = text("Comments", 75f, top + 10, 600, bold = true)
    val noteEnd = top + 20 + note + text(o.text("notes"), 75f, top + 14 + note, 610)
    listOf("TOTAL" to o.total(), "ADVANCE" to o.num("advance"),
        "BALANCE" to o.total() - o.num("advance")).forEach { (k, v) ->
        if (k == "BALANCE") box(700f, y, 1180f, y + 56, 0xFFD0DAEA.toInt())
        box(700f, y, 1180f, y + 56, GRID, false)
        text(k, 715f, y + 12, 200, bold = true)
        text("Rs $v", 900f, y + 12, 265, bold = true, right = true)
        y += 56
    }
    y = maxOf(y, noteEnd)
    box(60f, top, 700f, y, GRID, false)

    y += 90
    text("Authorized by ______________________", 60f, y, 640)
    text("Date ______________", 780f, y, 400, right = true)
    y += 80
    val footer = vm.setting("footer", "Thank you for your order!")
    box(60f, y, 1180f, y + 60, NAVY)
    text(footer, 75f, y + 13, 1090, 28f, true, Color.WHITE)
    y += 100
    pic.endRecording()
    val bmp = Bitmap.createBitmap(1240, y.toInt(), Bitmap.Config.ARGB_8888)
    Canvas(bmp).apply { drawColor(Color.WHITE); drawPicture(pic) }
    return bmp
}
