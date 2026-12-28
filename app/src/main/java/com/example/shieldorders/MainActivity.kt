package com.example.shieldorders

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { OrderScreen() } }
    }
}

@Composable
fun OrderScreen(vm: OrderViewModel = viewModel()) {
    Scaffold(bottomBar = {
        Surface(tonalElevation = 4.dp) {
            Text("Grand Total: Rs ${vm.grandTotal}",
                Modifier.fillMaxWidth().padding(16.dp),
                style = MaterialTheme.typography.titleLarge)
        }
    }) { inner ->
        Column(
            Modifier.padding(inner).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Heading("New Order")
            customerFields.forEach { name ->
                Field(name, vm.customer[name] ?: "") { vm.customer[name] = it }
            }
            Heading("Shields Categories")
            shields.forEach { Category(it, vm.shieldItems.getValue(it), false) }
            Heading("Medals Categories")
            medals.forEach { Category(it, vm.medalItems.getValue(it), true) }
        }
    }
}

@Composable
fun Heading(text: String) =
    Text(text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

@Composable
fun Field(label: String, value: String, number: Boolean = false, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { text ->
            onChange(if (number) text.filter { it in '0'..'9' }.take(7) else text)
        },
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(
            keyboardType = if (number) KeyboardType.Number else KeyboardType.Text),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
fun Category(name: String, item: Item, isMedal: Boolean) {
    var open by rememberSaveable { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Row(Modifier.fillMaxWidth().clickable { open = !open }.padding(vertical = 8.dp)) {
                Text(name, Modifier.weight(1f), fontWeight = FontWeight.Bold)
                Text(if (item.total(isMedal) > 0) "Rs ${item.total(isMedal)}" else if (open) "−" else "+")
            }
            if (open) {
                Field("Detail", item.detail) { item.detail = it }
                if (isMedal) {
                    colors.forEach { color ->
                        val qty = item.colorQty[color]
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = qty != null, onCheckedChange = { on ->
                                if (on) item.colorQty[color] = "" else item.colorQty.remove(color)
                            })
                            Text(color, Modifier.weight(1f))
                            if (qty != null) Box(Modifier.width(140.dp)) {
                                Field("Quantity", qty, true) { item.colorQty[color] = it }
                            }
                        }
                    }
                    Text("Total Quantity: ${item.count(true)}")
                } else {
                    Field("Quantity", item.quantity, true) { item.quantity = it }
                }
                Field("Price (per piece)", item.price, true) { item.price = it }
                if (name == BOX_CATEGORY) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = item.box, onCheckedChange = { item.box = it })
                        Text("Box")
                    }
                    if (item.box) Field("Box Price (per box)", item.boxPrice, true) { item.boxPrice = it }
                }
            }
        }
    }
}
