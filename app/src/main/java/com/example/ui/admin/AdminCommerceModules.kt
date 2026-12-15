package com.example.ui.admin

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Announcement
import com.example.data.CricSquadConstants
import com.example.data.ImageCompressionUtil
import com.example.data.Order
import com.example.data.Product
import com.example.data.SupportReport
import com.example.ui.components.Base64PhotoBox
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LuxuryCard
import com.example.ui.components.SingleSelectChipGroup
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.components.formatTimestamp
import com.example.ui.components.luxuryTextFieldColors
import com.example.ui.theme.CricSquadMetrics
import kotlinx.coroutines.launch

@Composable
fun AdminStoreInventoryModule(
    products: List<Product>,
    isBusy: Boolean,
    onSaveProduct: (
        existingId: String?,
        name: String,
        category: String,
        description: String,
        specs: String,
        regularPrice: Int,
        discountedPrice: Int,
        stock: Int,
        photosBase64: List<String>,
        active: Boolean,
        onSuccess: () -> Unit
    ) -> Unit,
    onDeleteProduct: (String) -> Unit
) {
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Button(
                onClick = { showCreateDialog = true },
                shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(CricSquadMetrics.ButtonHeight)
                    .testTag("admin_add_product_button")
            ) {
                Icon(Icons.Outlined.Add, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add New Cricket Product", style = MaterialTheme.typography.labelLarge)
            }
        }
        if (products.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Storefront,
                    title = "No Store Products Yet",
                    message = "Add cricket bats, balls, pads, gloves, helmets, and kits to stock the marketplace."
                )
            }
        } else {
            items(products, key = { it.id }) { prod ->
                LuxuryCard {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Base64PhotoBox(
                            base64 = prod.photosBase64.firstOrNull(),
                            contentDescription = prod.name,
                            fallbackIcon = Icons.Outlined.Storefront,
                            modifier = Modifier.size(60.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = prod.name,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${prod.category} • Stock: ${prod.stock}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${formatInr(prod.discountedPrice)} (MRP ${formatInr(prod.regularPrice)})",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = { editingProduct = prod },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "Edit product",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = { onDeleteProduct(prod.id) },
                            enabled = !isBusy,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = "Delete product",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog || editingProduct != null) {
        ProductEditorDialog(
            initial = editingProduct,
            isBusy = isBusy,
            onDismiss = {
                showCreateDialog = false
                editingProduct = null
            },
            onSave = { name, cat, desc, specs, reg, disc, stock, photos, active ->
                onSaveProduct(editingProduct?.id, name, cat, desc, specs, reg, disc, stock, photos, active) {
                    showCreateDialog = false
                    editingProduct = null
                }
            }
        )
    }
}

@Composable
private fun ProductEditorDialog(
    initial: Product?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        category: String,
        description: String,
        specs: String,
        regularPrice: Int,
        discountedPrice: Int,
        stock: Int,
        photos: List<String>,
        active: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var category by remember { mutableStateOf(initial?.category ?: CricSquadConstants.STORE_CATEGORIES.first()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var specs by remember { mutableStateOf(initial?.specifications.orEmpty()) }
    var regularPrice by remember { mutableStateOf(initial?.regularPrice?.toString().orEmpty()) }
    var discountedPrice by remember { mutableStateOf(initial?.discountedPrice?.toString().orEmpty()) }
    var stock by remember { mutableStateOf((initial?.stock ?: 10).toString()) }
    var photos by remember { mutableStateOf(initial?.photosBase64 ?: emptyList()) }
    var active by remember { mutableStateOf(initial?.active ?: true) }
    var error by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && photos.size < 4) {
            scope.launch {
                val b64 = ImageCompressionUtil.compressUriToBase64(context, uri, maxDimensionPx = 420, maxBytes = 42_000)
                if (b64 != null) photos = photos + b64
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(CricSquadMetrics.RadiusSheet),
        title = { Text(if (initial == null) "Add Cricket Product" else "Edit Product", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Product Name *") },
                    singleLine = true,
                    shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                    colors = luxuryTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Category", style = MaterialTheme.typography.labelLarge)
                SingleSelectChipGroup(CricSquadConstants.STORE_CATEGORIES, category) { category = it }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = regularPrice,
                        onValueChange = { regularPrice = it.filter { c -> c.isDigit() } },
                        label = { Text("MRP (₹) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                        colors = luxuryTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = discountedPrice,
                        onValueChange = { discountedPrice = it.filter { c -> c.isDigit() } },
                        label = { Text("Sale Price (₹) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                        colors = luxuryTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = stock,
                    onValueChange = { stock = it.filter { c -> c.isDigit() } },
                    label = { Text("Stock Count *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                    colors = luxuryTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    minLines = 2,
                    shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                    colors = luxuryTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = specs,
                    onValueChange = { specs = it },
                    label = { Text("Specifications (Weight, Size, Material)") },
                    minLines = 2,
                    shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                    colors = luxuryTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Photos (${photos.size}/4)", style = MaterialTheme.typography.labelLarge)
                    OutlinedButton(
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        enabled = photos.size < 4,
                        shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Icon(Icons.Outlined.AddPhotoAlternate, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Photo")
                    }
                }
                if (photos.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(photos) { b64 ->
                            Base64PhotoBox(base64 = b64, contentDescription = "Product photo", modifier = Modifier.size(54.dp))
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Visible in Store", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val reg = regularPrice.toIntOrNull() ?: 0
                    val disc = discountedPrice.toIntOrNull() ?: 0
                    val stk = stock.toIntOrNull() ?: 0
                    when {
                        name.trim().length < 2 -> error = "Enter product name."
                        reg < 1 || disc < 1 || disc > reg -> error = "Sale price must be between ₹1 and MRP."
                        else -> onSave(name, category, description, specs, reg, disc, stk, photos, active)
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(CricSquadMetrics.RadiusControl)
            ) { Text("Save Product") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AdminOrdersDeliveryModule(
    orders: List<Order>,
    isBusy: Boolean,
    onUpdateOrderStatus: (Order, String, String) -> Unit
) {
    var trackingTarget by remember { mutableStateOf<Order?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (orders.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.LocalShipping,
                    title = "No Store Orders Yet",
                    message = "Customer equipment orders and 7-stage delivery updates appear here."
                )
            }
        } else {
            items(orders, key = { it.id }) { order ->
                LuxuryCard {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Order #${order.id.take(8).uppercase()}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum")
                                )
                                Text(
                                    text = "${order.customerName} (${order.customerPhone})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(label = order.status)
                        }
                        Text(
                            text = "${order.paymentMethod} • ${formatInr(order.totalAmount)} • ${order.townVillage}, ${order.district} ${order.pinCode}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = { trackingTarget = order },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(CricSquadMetrics.CompactButtonHeight)
                        ) { Text("Update Stage & Tracking Note") }
                    }
                }
            }
        }
    }

    trackingTarget?.let { order ->
        var nextStatus by remember { mutableStateOf(order.status) }
        var note by remember { mutableStateOf(order.trackingNote.orEmpty()) }
        AlertDialog(
            onDismissRequest = { trackingTarget = null },
            shape = RoundedCornerShape(CricSquadMetrics.RadiusSheet),
            title = { Text("Manage Order #${order.id.take(6).uppercase()}", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Select Order Stage (7 Stages)", style = MaterialTheme.typography.labelLarge)
                    SingleSelectChipGroup(CricSquadConstants.ALL_ORDER_STATUSES, nextStatus) { nextStatus = it }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Courier / Tracking Note") },
                        singleLine = true,
                        shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                        colors = luxuryTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateOrderStatus(order, nextStatus, note)
                        trackingTarget = null
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(CricSquadMetrics.RadiusControl)
                ) { Text("Update Order") }
            },
            dismissButton = {
                TextButton(onClick = { trackingTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun AdminAnnouncementsModule(
    announcements: List<Announcement>,
    isBusy: Boolean,
    onPublish: (String, String, String, () -> Unit) -> Unit,
    onDelete: (String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf("Important") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LuxuryCard {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Publish Platform Announcement", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Announcement Title *") },
                        singleLine = true,
                        shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                        colors = luxuryTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("Message Body *") },
                        minLines = 3,
                        shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                        colors = luxuryTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    SingleSelectChipGroup(CricSquadConstants.ANNOUNCEMENT_PRIORITIES, priority) { priority = it }
                    Button(
                        onClick = {
                            onPublish(title, body, priority) {
                                title = ""
                                body = ""
                            }
                        },
                        enabled = !isBusy && title.trim().length >= 2 && body.trim().length >= 2,
                        shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(CricSquadMetrics.ButtonHeight)
                            .testTag("admin_publish_announcement_button")
                    ) { Text("Publish to All Users", style = MaterialTheme.typography.labelLarge) }
                }
            }
        }
        if (announcements.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Campaign,
                    title = "No Announcements Published",
                    message = "Publish tournament schedules or platform updates above."
                )
            }
        } else {
            items(announcements, key = { it.id }) { ann ->
                LuxuryCard {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            StatusPill(label = ann.priority)
                            Text(ann.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = ann.body,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatTimestamp(ann.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { onDelete(ann.id) },
                            enabled = !isBusy,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = "Delete announcement",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminReportsModule(
    reports: List<SupportReport>,
    isBusy: Boolean,
    onResolve: (SupportReport, String, String) -> Unit
) {
    var activeReport by remember { mutableStateOf<SupportReport?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (reports.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Flag,
                    title = "No Open Reports or Tickets",
                    message = "User-submitted support requests and listing reports appear here."
                )
            }
        } else {
            items(reports, key = { it.id }) { rep ->
                LuxuryCard {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${rep.targetType}: ${rep.subject}",
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.width(8.dp))
                            StatusPill(label = rep.status)
                        }
                        Text(
                            text = "By ${rep.reporterName} • ${formatTimestamp(rep.createdAt)}" +
                                (rep.targetId?.takeIf { it.isNotBlank() }?.let { " • ID: ${it.take(10)}" } ?: ""),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = rep.details,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (rep.status == "Open") {
                            OutlinedButton(
                                onClick = { activeReport = rep },
                                shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.height(CricSquadMetrics.CompactButtonHeight)
                            ) {
                                Text("Review & Respond")
                            }
                        }
                    }
                }
            }
        }
    }

    activeReport?.let { rep ->
        var status by remember { mutableStateOf("Resolved") }
        var reply by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { activeReport = null },
            shape = RoundedCornerShape(CricSquadMetrics.RadiusSheet),
            title = { Text("Moderate Report", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SingleSelectChipGroup(listOf("Resolved", "Dismissed"), status) { status = it }
                    OutlinedTextField(
                        value = reply,
                        onValueChange = { reply = it },
                        label = { Text("Admin Response") },
                        minLines = 2,
                        shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                        colors = luxuryTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResolve(rep, status, reply)
                        activeReport = null
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(CricSquadMetrics.RadiusControl)
                ) { Text("Save Resolution") }
            },
            dismissButton = {
                TextButton(onClick = { activeReport = null }) { Text("Cancel") }
            }
        )
    }
}
