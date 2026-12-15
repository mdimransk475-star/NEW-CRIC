package com.example.ui.store

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CartItem
import com.example.data.CricSquadConstants
import com.example.data.Product
import com.example.data.UserProfile
import com.example.ui.components.Base64PhotoBox
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HairlineDivider
import com.example.ui.components.LuxuryCard
import com.example.ui.components.LuxuryTopHeader
import com.example.ui.components.SingleSelectChipGroup
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.components.luxuryTextFieldColors
import com.example.ui.theme.CricSquadMetrics

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoreScreen(
    userProfile: UserProfile?,
    products: List<Product>,
    cartItems: List<CartItem>,
    externalSelectedProduct: Product?,
    onClearExternalSelectedProduct: () -> Unit,
    isBusy: Boolean,
    onAddToCart: (Product) -> Unit,
    onUpdateCartQty: (productId: String, delta: Int) -> Unit,
    onPlaceOrder: (
        customerName: String,
        customerPhone: String,
        district: String,
        townVillage: String,
        pinCode: String,
        addressLine: String,
        paymentMethod: String,
        upiTransactionId: String,
        onSuccess: () -> Unit
    ) -> Unit,
    onOpenOrders: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var inStockOnly by remember { mutableStateOf(false) }
    var sortOption by remember { mutableStateOf("Featured") }

    var detailProduct by remember(externalSelectedProduct) { mutableStateOf(externalSelectedProduct) }
    var showCartSheet by remember { mutableStateOf(false) }
    var showCheckoutDialog by remember { mutableStateOf(false) }

    val sortOptions = listOf("Featured", "Price: Low-High", "Price: High-Low", "Top Discount")
    val totalCartCount = cartItems.sumOf { it.quantity }

    val filteredProducts = remember(products, searchQuery, selectedCategory, inStockOnly, sortOption) {
        val base = products.filter { p ->
            val matchQuery = searchQuery.isBlank() ||
                p.name.contains(searchQuery.trim(), ignoreCase = true) ||
                p.description.contains(searchQuery.trim(), ignoreCase = true)
            val matchCat = selectedCategory == null || p.category == selectedCategory
            val matchStock = !inStockOnly || p.stock > 0
            matchQuery && matchCat && matchStock
        }
        when (sortOption) {
            "Price: Low-High" -> base.sortedBy { it.discountedPrice }
            "Price: High-Low" -> base.sortedByDescending { it.discountedPrice }
            "Top Discount" -> base.sortedByDescending { it.discountPercent }
            else -> base
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LuxuryTopHeader(
            title = "Equipment Store",
            subtitle = "${filteredProducts.size} match-ready item${if (filteredProducts.size == 1) "" else "s"}",
            actions = {
                IconButton(
                    onClick = onOpenOrders,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("store_orders_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ReceiptLong,
                        contentDescription = "My Orders",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(21.dp)
                    )
                }
                IconButton(
                    onClick = { showCartSheet = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("store_cart_button")
                ) {
                    BadgedBox(
                        badge = {
                            if (totalCartCount > 0) {
                                Badge(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ) {
                                    Text(totalCartCount.toString())
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ShoppingCart,
                            contentDescription = "Shopping Cart",
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search bats, balls, pads, kits...") },
                leadingIcon = { Icon(Icons.Outlined.Search, null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                colors = luxuryTextFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("store_search_input")
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    StoreFilterChip("All", selectedCategory == null) { selectedCategory = null }
                }
                items(CricSquadConstants.STORE_CATEGORIES) { cat ->
                    StoreFilterChip(cat, selectedCategory == cat) {
                        selectedCategory = if (selectedCategory == cat) null else cat
                    }
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    StoreFilterChip("In Stock Only", inStockOnly) { inStockOnly = !inStockOnly }
                }
                items(sortOptions) { opt ->
                    StoreFilterChip(opt, sortOption == opt) { sortOption = opt }
                }
            }
        }

        HairlineDivider()

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filteredProducts.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.Storefront,
                        title = if (products.isEmpty()) "No Equipment Listed Yet" else "No Products Match Filters",
                        message = if (products.isEmpty()) {
                            "Admins can add bats, balls, pads, helmets, and cricket kits from the Admin Store panel."
                        } else {
                            "Try switching category or clearing your search query."
                        },
                        actionLabel = if (products.isNotEmpty()) "Reset Store Filters" else null,
                        onAction = {
                            searchQuery = ""
                            selectedCategory = null
                            inStockOnly = false
                            sortOption = "Featured"
                        }
                    )
                }
            } else {
                items(filteredProducts, key = { it.id }) { product ->
                    ProductListCard(
                        product = product,
                        onClick = { detailProduct = product },
                        onAddToCart = { onAddToCart(product) }
                    )
                }
            }
        }
    }

    detailProduct?.let { product ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                detailProduct = null
                onClearExternalSelectedProduct()
            },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        ) {
            ProductDetailSheet(
                product = product,
                onAddToCart = {
                    onAddToCart(product)
                    detailProduct = null
                    onClearExternalSelectedProduct()
                }
            )
        }
    }

    if (showCartSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showCartSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        ) {
            CartSheetContent(
                cartItems = cartItems,
                onUpdateQty = onUpdateCartQty,
                onProceedCheckout = {
                    showCartSheet = false
                    showCheckoutDialog = true
                }
            )
        }
    }

    if (showCheckoutDialog) {
        CheckoutDialog(
            userProfile = userProfile,
            cartItems = cartItems,
            isBusy = isBusy,
            onDismiss = { showCheckoutDialog = false },
            onPlaceOrder = { name, phone, district, town, pin, addr, method, upiTx ->
                onPlaceOrder(name, phone, district, town, pin, addr, method, upiTx) {
                    showCheckoutDialog = false
                    onOpenOrders()
                }
            }
        )
    }
}

@Composable
private fun StoreFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            )
        },
        shape = RoundedCornerShape(CricSquadMetrics.RadiusChip),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = MaterialTheme.colorScheme.outlineVariant,
            selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
            borderWidth = 0.5.dp,
            selectedBorderWidth = 1.dp
        )
    )
}

@Composable
private fun ProductListCard(
    product: Product,
    onClick: () -> Unit,
    onAddToCart: () -> Unit
) {
    LuxuryCard(
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag("product_card_${product.id}")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                Base64PhotoBox(
                    base64 = product.photosBase64.firstOrNull(),
                    contentDescription = product.name,
                    fallbackIcon = Icons.Outlined.Storefront,
                    modifier = Modifier.size(88.dp)
                )
                if (product.discountPercent > 0) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(bottomEnd = 8.dp, topStart = 10.dp),
                        modifier = Modifier.align(Alignment.TopStart)
                    ) {
                        Text(
                            text = "${product.discountPercent}% OFF",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = product.category.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = formatInr(product.discountedPrice),
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (product.discountPercent > 0) {
                        Text(
                            text = formatInr(product.regularPrice),
                            style = MaterialTheme.typography.labelMedium.copy(textDecoration = TextDecoration.LineThrough),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (product.stock > 0) "${product.stock} in stock" else "Out of stock",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (product.stock > 0) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
                    )
                    Button(
                        onClick = onAddToCart,
                        enabled = product.stock > 0,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        shape = RoundedCornerShape(CricSquadMetrics.RadiusChip),
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("add_to_cart_${product.id}")
                    ) {
                        Icon(Icons.Outlined.AddShoppingCart, null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductDetailSheet(
    product: Product,
    onAddToCart: () -> Unit
) {
    var selectedPhotoIdx by remember(product.id) { mutableIntStateOf(0) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Base64PhotoBox(
            base64 = product.photosBase64.getOrNull(selectedPhotoIdx),
            contentDescription = product.name,
            fallbackIcon = Icons.Outlined.Storefront,
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
        )

        if (product.photosBase64.size > 1) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(product.photosBase64) { idx, b64 ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(
                            width = if (idx == selectedPhotoIdx) 1.5.dp else 0.5.dp,
                            color = if (idx == selectedPhotoIdx) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .size(54.dp)
                            .clickable { selectedPhotoIdx = idx }
                    ) {
                        Base64PhotoBox(base64 = b64, contentDescription = "Photo ${idx + 1}")
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusPill(label = product.category, color = MaterialTheme.colorScheme.primary)
            StatusPill(
                label = if (product.stock > 0) "${product.stock} in stock" else "Out of Stock",
                color = if (product.stock > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            )
        }

        Text(product.name, style = MaterialTheme.typography.headlineSmall)

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = formatInr(product.discountedPrice),
                style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.primary
            )
            if (product.discountPercent > 0) {
                Text(
                    text = formatInr(product.regularPrice),
                    style = MaterialTheme.typography.bodyMedium.copy(textDecoration = TextDecoration.LineThrough),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                StatusPill(label = "${product.discountPercent}% OFF", color = MaterialTheme.colorScheme.primary)
            }
        }

        if (product.description.isNotBlank()) {
            Text("Description", style = MaterialTheme.typography.titleSmall)
            Text(
                text = product.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (product.specifications.isNotBlank()) {
            LuxuryCard(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Specifications", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = product.specifications,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Button(
            onClick = onAddToCart,
            enabled = product.stock > 0,
            shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
            modifier = Modifier
                .fillMaxWidth()
                .height(CricSquadMetrics.ButtonHeight)
                .testTag("product_detail_add_cart_button")
        ) {
            Icon(Icons.Outlined.AddShoppingCart, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (product.stock > 0) "Add to Cart" else "Currently Out of Stock",
                style = MaterialTheme.typography.titleSmall
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
private fun CartSheetContent(
    cartItems: List<CartItem>,
    onUpdateQty: (String, Int) -> Unit,
    onProceedCheckout: () -> Unit
) {
    val subtotal = cartItems.sumOf { it.regularPrice * it.quantity }
    val total = cartItems.sumOf { it.discountedPrice * it.quantity }
    val savings = (subtotal - total).coerceAtLeast(0)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Shopping Cart (${cartItems.sumOf { it.quantity }})", style = MaterialTheme.typography.headlineSmall)

        if (cartItems.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Outlined.ShoppingCart,
                title = "Your Cart is Empty",
                message = "Browse cricket bats, balls, pads, and kits to add items to your cart."
            )
        } else {
            cartItems.forEach { item ->
                LuxuryCard(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Base64PhotoBox(
                            base64 = item.photoBase64,
                            contentDescription = item.productName,
                            fallbackIcon = Icons.Outlined.Storefront,
                            modifier = Modifier.size(50.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.productName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = "${formatInr(item.discountedPrice)} each • Max ${item.stock}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onUpdateQty(item.productId, -1) }) {
                                Icon(Icons.Outlined.Remove, contentDescription = "Decrease quantity", modifier = Modifier.size(18.dp))
                            }
                            Text(
                                text = item.quantity.toString(),
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum")
                            )
                            IconButton(onClick = { onUpdateQty(item.productId, +1) }) {
                                Icon(Icons.Outlined.Add, contentDescription = "Increase quantity", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            HairlineDivider()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Subtotal", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(formatInr(subtotal), style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Savings", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                Text("-${formatInr(savings)}", style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"), color = MaterialTheme.colorScheme.primary)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Payable Total", style = MaterialTheme.typography.titleMedium)
                Text(formatInr(total), style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"), color = MaterialTheme.colorScheme.onSurface)
            }

            Button(
                onClick = onProceedCheckout,
                shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(CricSquadMetrics.ButtonHeight)
                    .testTag("cart_proceed_checkout_button")
            ) {
                Text("Proceed to Checkout", style = MaterialTheme.typography.titleSmall)
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
private fun CheckoutDialog(
    userProfile: UserProfile?,
    cartItems: List<CartItem>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onPlaceOrder: (
        customerName: String,
        customerPhone: String,
        district: String,
        townVillage: String,
        pinCode: String,
        addressLine: String,
        paymentMethod: String,
        upiTransactionId: String
    ) -> Unit
) {
    val totalAmount = cartItems.sumOf { it.discountedPrice * it.quantity }
    var name by remember { mutableStateOf(userProfile?.fullName.orEmpty()) }
    var phone by remember { mutableStateOf(userProfile?.phone.orEmpty()) }
    var district by remember { mutableStateOf(userProfile?.district.orEmpty()) }
    var town by remember { mutableStateOf(userProfile?.townVillage.orEmpty()) }
    var pinCode by remember { mutableStateOf("") }
    var addressLine by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf("Cash on Delivery") }
    var upiTxId by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(CricSquadMetrics.RadiusSheet),
        title = { Text("Checkout • ${formatInr(totalAmount)}", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                OutlinedTextField(value = name, onValueChange = { name = it; error = null }, label = { Text("Recipient Name *") }, singleLine = true, shape = RoundedCornerShape(CricSquadMetrics.RadiusControl), colors = luxuryTextFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter { ch -> ch.isDigit() }.take(12); error = null },
                    label = { Text("Phone Number *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                    colors = luxuryTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = district, onValueChange = { district = it; error = null }, label = { Text("District *") }, singleLine = true, shape = RoundedCornerShape(CricSquadMetrics.RadiusControl), colors = luxuryTextFieldColors(), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = town, onValueChange = { town = it; error = null }, label = { Text("Town/Village *") }, singleLine = true, shape = RoundedCornerShape(CricSquadMetrics.RadiusControl), colors = luxuryTextFieldColors(), modifier = Modifier.weight(1f))
                }
                OutlinedTextField(
                    value = pinCode,
                    onValueChange = { pinCode = it.filter { ch -> ch.isDigit() }.take(6); error = null },
                    label = { Text("PIN Code *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                    colors = luxuryTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = addressLine, onValueChange = { addressLine = it; error = null }, label = { Text("Full Street / Landmark Address *") }, minLines = 2, shape = RoundedCornerShape(CricSquadMetrics.RadiusControl), colors = luxuryTextFieldColors(), modifier = Modifier.fillMaxWidth())

                Text("Payment Method", style = MaterialTheme.typography.labelLarge)
                SingleSelectChipGroup(
                    options = listOf("Cash on Delivery", "UPI Payment"),
                    selected = paymentMethod,
                    onSelect = { paymentMethod = it; error = null }
                )

                if (paymentMethod == "UPI Payment") {
                    OutlinedTextField(
                        value = upiTxId,
                        onValueChange = { upiTxId = it.take(80); error = null },
                        label = { Text("UPI Transaction ID / UTR *") },
                        singleLine = true,
                        shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                        colors = luxuryTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("checkout_upi_tx_input")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        name.trim().length < 2 || phone.length < 7 -> error = "Enter valid name and phone."
                        district.trim().length < 2 || town.trim().length < 2 || pinCode.length < 4 || addressLine.trim().length < 4 ->
                            error = "Complete your full delivery address & PIN code."
                        paymentMethod == "UPI Payment" && upiTxId.trim().length < 4 ->
                            error = "Enter your UPI Transaction ID."
                        else -> onPlaceOrder(name, phone, district, town, pinCode, addressLine, paymentMethod, upiTxId)
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                modifier = Modifier.testTag("checkout_place_order_button")
            ) { Text("Place Order") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
