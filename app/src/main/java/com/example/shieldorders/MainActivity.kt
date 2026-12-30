@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.example.shieldorders

import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import java.io.File

val Navy = Color(0xFF17365D)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Navy, background = Color(0xFFF5F7F9))) { App() }
        }
    }
}

@Composable
fun App(vm: OrderViewModel = viewModel()) {
    BackHandler(vm.screen != "home") { vm.screen = "home" }
    val tabs = listOf(Triple("home", "Home", Icons.Default.Home), Triple("orders", "Orders", Icons.Default.List),
        Triple("new", "New Order", Icons.Default.Add), Triple("settings", "Settings", Icons.Default.Settings))
    Scaffold(bottomBar = {
        NavigationBar {
            tabs.forEach { (id, label, icon) ->
                NavigationBarItem(selected = vm.screen == id,
                    onClick = { if (id == "new") vm.newOrder() else vm.screen = id },
                    icon = { Icon(icon, label) }, label = { Text(label) })
            }
        }
    }) { inner ->
        key(vm.screen) {
            Column(Modifier.padding(inner).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when (vm.screen) {
                    "home" -> Home(vm)
                    "orders" -> Orders(vm)
                    "new" -> Form(vm)
                    "slip" -> SlipScreen(vm)
                    else -> Settings(vm)
                }
            }
        }
    }
}

@Composable
fun Title(s: String) = Text(s, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Navy)

@Composable
fun Btn(s: String, onClick: () -> Unit) = Button(onClick, Modifier.fillMaxWidth().height(52.dp)) { Text(s) }

@Composable
fun Home(vm: OrderViewModel) {
    Title("Shields & Medals Manager")
    val paid = vm.orders.count { it.paid() }
    val pending = vm.orders.count { !it.paid() }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf("Total Orders" to vm.orders.size, "Pending" to pending).forEach { (label, n) ->
            ElevatedCard(Modifier.weight(1f)) {
                Column(Modifier.padding(16.dp)) { Text(label); Title("$n") }
            }
        }
    }
    Btn("+ New Order") { vm.newOrder() }
    Text("Recent Orders", style = MaterialTheme.typography.titleLarge)
    vm.orders.take(5).forEach { OrderCard(vm, it) }
}

@Composable
fun OrderCard(vm: OrderViewModel, o: Order) {
    ElevatedCard(onClick = { vm.show(o) }, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row { Text(o.number(), Modifier.weight(1f), color = Navy, fontWeight = FontWeight.Bold)
                Text(if (o.paid()) "Paid" else "Pending") }
            Text(o.text("name"), style = MaterialTheme.typography.titleMedium)
            Text("School: ${o.text("school")}")
            Text("Total Items: ${o.items()}   Amount: Rs ${o.total()}")
            Text("Delivery: ${date(o.num("delivery"))}")
        }
    }
}

@Composable
fun Orders(vm: OrderViewModel) {
    var q by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("All") }
    Title("Orders")
    Input("Search name, school, contact", q) { q = it }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("All", "Pending", "Paid").forEach { f ->
            FilterChip(selected = filter == f, onClick = { filter = f }, label = { Text(f) })
        }
    }
    vm.orders.filter { o ->
        (filter == "All" || o.paid() == (filter == "Paid")) &&
            listOf(o.number(), o.text("name"), o.text("school"), o.text("contact")).any { it.contains(q, true) }
    }.forEach { OrderCard(vm, it) }
}

@Composable
fun Input(label: String, value: String, number: Boolean = false, onChange: (String) -> Unit) {
    OutlinedTextField(value, { t -> onChange(if (number) t.filter { it in '0'..'9' }.take(7) else t) },
        Modifier.fillMaxWidth(), label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Number else KeyboardType.Text))
}

@Composable
fun Key(vm: OrderViewModel, key: String, label: String, number: Boolean = false) =
    Input(label, vm.form[key] ?: "", number) { if (it.isEmpty()) vm.form.remove(key) else vm.form[key] = it }

@Composable
fun Check(vm: OrderViewModel, key: String, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(vm.form[key] == "1", { if (it) vm.form[key] = "1" else vm.form.remove(key) })
        Text(label)
    }
}

@Composable
fun Section(name: String, total: Long, content: @Composable () -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Row(Modifier.fillMaxWidth().clickable { open = !open }.padding(vertical = 8.dp)) {
                Text(name, Modifier.weight(1f), fontWeight = FontWeight.Bold)
                Text(if (total > 0) "Rs $total" else if (open) "−" else "+")
            }
            if (open) content()
        }
    }
}

@Composable
fun DateField(vm: OrderViewModel) {
    var show by remember { mutableStateOf(false) }
    OutlinedButton({ show = true }, Modifier.fillMaxWidth().height(56.dp)) {
        val d = date(vm.form.num("delivery"))
        Text(if (d.isEmpty()) "📅 Select Delivery Date" else "📅 Delivery Date: $d")
    }
    if (show) {
        val state = rememberDatePickerState(vm.form["delivery"]?.toLongOrNull())
        DatePickerDialog({ show = false }, confirmButton = {
            TextButton({
                state.selectedDateMillis?.let { vm.form["delivery"] = it.toString() }
                show = false
            }) { Text("OK") }
        }, dismissButton = { TextButton({ show = false }) { Text("Cancel") } }) { DatePicker(state) }
    }
}

@Composable
fun Form(vm: OrderViewModel) {
    val f = vm.form
    Title(if (f["id"] == null) "New Order" else "Edit Order")
    Key(vm, "name", "Customer Name")
    Key(vm, "school", "School Name")
    Key(vm, "contact", "Contact")
    Key(vm, "address", "Address")
    DateField(vm)
    Text("Shields Categories", style = MaterialTheme.typography.titleLarge)
    shields.forEachIndexed { i, n ->
        Section(n, f.shieldTotal(i)) {
            Key(vm, "s$i.d", "Detail")
            if (i == UV) {
                sizes.forEachIndexed { k, size ->
                    Text(size, fontWeight = FontWeight.Bold)
                    Key(vm, "s$i.q$k", "$size Quantity", true)
                    Key(vm, "s$i.p$k", "$size Price (per piece)", true)
                    Text("$size Amount: Rs ${f.num("s$i.q$k") * f.num("s$i.p$k")}")
                }
            } else {
                Key(vm, "s$i.q", "Quantity", true)
                Key(vm, "s$i.p", "Price (per piece)", true)
            }
            if (i == BOX) {
                Check(vm, "s$i.box", "Box")
                if (f["s$i.box"] == "1") Key(vm, "s$i.bp", "Box Price (per box)", true)
            }
        }
    }
    Text("Medals Categories", style = MaterialTheme.typography.titleLarge)
    medals.forEachIndexed { i, n ->
        Section(n, f.medalTotal(i)) {
            Key(vm, "m$i.d", "Detail")
            colors.forEachIndexed { j, color ->
                val k = "m$i.c$j"
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(f.containsKey(k), { if (it) f[k] = "" else f.remove(k) })
                    Text(color, Modifier.weight(1f))
                    if (f.containsKey(k)) Box(Modifier.width(140.dp)) {
                        Input("Quantity", f[k] ?: "", true) { f[k] = it }
                    }
                }
            }
            Text("Total Quantity: ${f.medalQty(i)}")
            Key(vm, "m$i.p", "Price (per piece)", true)
        }
    }
    Text("Extra Items", style = MaterialTheme.typography.titleLarge)
    f.extras().forEach { n ->
        key(n) {
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Key(vm, "x$n.t", "Title")
                    Key(vm, "x$n.d", "Description")
                    Key(vm, "x$n.p", "Price", true)
                    Key(vm, "x$n.q", "Quantity", true)
                    Text("Amount: Rs ${f.extraTotal(n)}", fontWeight = FontWeight.Bold)
                    TextButton({ f.keys.filter { it.startsWith("x$n.") }.forEach { f.remove(it) } }) {
                        Text("Delete Item", color = Color.Red)
                    }
                }
            }
        }
    }
    OutlinedButton({ f["x${(f.extras().maxOrNull() ?: 0) + 1}.on"] = "1" }, Modifier.fillMaxWidth()) {
        Text("+ Add Another Item")
    }
    Text("Payment", style = MaterialTheme.typography.titleLarge)
    Title("Total: Rs ${f.total()}")
    Key(vm, "advance", "Advance Payment", true)
    Text("Remaining: Rs ${f.total() - f.num("advance")}")
    Check(vm, "paid", "Payment complete (Paid)")
    Key(vm, "notes", "Special Instructions")
    Btn("Save Order") { vm.save() }
}

@Composable
fun SlipScreen(vm: OrderViewModel) {
    val context = LocalContext.current
    val o = vm.current
    val bmp = remember(o) { makeSlip(vm, o) }
    val saver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/jpeg")) { uri ->
        if (uri != null) {
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)!!.use { bmp.compress(Bitmap.CompressFormat.JPEG, 95, it) }
            }.getOrDefault(false)
            Toast.makeText(context, if (ok) "Slip saved" else "Save failed", Toast.LENGTH_SHORT).show()
        }
    }
    Title("Agreement Slip")
    Btn("Save Image") { saver.launch("${o.number()}.jpg") }
    Btn("Share Slip") {
        val file = File(context.cacheDir, "${o.number()}.jpg")
        file.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 95, it) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val send = Intent(Intent.ACTION_SEND).setType("image/jpeg").putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(Intent.createChooser(send, "Share Slip"))
    }
    OutlinedButton({ vm.edit(o) }, Modifier.fillMaxWidth()) { Text("Edit Order") }
    var confirm by remember { mutableStateOf(false) }
    OutlinedButton({ confirm = true }, Modifier.fillMaxWidth()) { Text("Delete Order", color = Color.Red) }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("Delete ${o.number()}?") },
        text = { Text("Ye order hamesha ke liye delete ho jayega.") },
        confirmButton = { TextButton({ confirm = false; vm.delete(o) }) { Text("Delete", color = Color.Red) } },
        dismissButton = { TextButton({ confirm = false }) { Text("Cancel") } }
    )
    Image(bmp.asImageBitmap(), "Agreement Slip", Modifier.fillMaxWidth(), contentScale = ContentScale.FillWidth)
}

@Composable
fun Settings(vm: OrderViewModel) {
    Title("Settings")
    listOf(Triple("business", "Business Name", "MUGHAL ARTS"), Triple("phone", "Phone", "03455267175"),
        Triple("address", "Address", "Kiyani Road Rawalpindi"),
        Triple("footer", "Slip Footer", "Thank you for your order!")).forEach { (k, label, def) ->
        var v by remember { mutableStateOf(vm.setting(k, def)) }
        Input(label, v) { v = it; vm.setSetting(k, it) }
    }
}
