package com.example.ui.wallet

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.CricSquadConstants
import com.example.data.Referral
import com.example.data.UserProfile
import com.example.data.Wallet
import com.example.data.WalletTransaction
import com.example.data.WithdrawalRequest
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HairlineDivider
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.LuxuryCard
import com.example.ui.components.LuxuryTopHeader
import com.example.ui.components.SingleSelectChipGroup
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.components.formatTimestamp
import com.example.ui.components.luxuryTextFieldColors
import com.example.ui.theme.CricSquadMetrics
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusAvailable
import com.example.ui.theme.StatusBusy
import com.example.ui.theme.StatusUnavailable

@Composable
fun ReferralWalletScreen(
    userProfile: UserProfile?,
    wallet: Wallet?,
    referrals: List<Referral>,
    transactions: List<WalletTransaction>,
    withdrawals: List<WithdrawalRequest>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onCopiedMessage: (String) -> Unit,
    onSubmitWithdrawal: (
        amount: Int,
        method: String,
        upiId: String,
        bankAccountName: String,
        bankAccountNumber: String,
        bankIfsc: String,
        onSuccess: () -> Unit
    ) -> Unit
) {
    BackHandler(onBack = onBack)

    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var txSearch by remember { mutableStateOf("") }
    var showWithdrawDialog by remember { mutableStateOf(false) }

    val availableBalance = wallet?.balance ?: 0
    val pendingWithdrawal = wallet?.pendingWithdrawal ?: 0
    val pendingRewards = referrals.count { it.status == "Registered" || it.status == "Pending Verification" } * CricSquadConstants.REFERRAL_REWARD_INR
    val approvedRewards = referrals.count { it.status == "Approved" && it.rewardCredited } * CricSquadConstants.REFERRAL_REWARD_INR
    val referralCode = userProfile?.referralCode.orEmpty().ifBlank { "CSQ-PENDING" }
    val inviteLink = "https://cricsquad.app/?ref=$referralCode"

    val filteredTx = remember(transactions, txSearch) {
        if (txSearch.isBlank()) transactions
        else transactions.filter {
            it.type.contains(txSearch, ignoreCase = true) ||
                it.description.contains(txSearch, ignoreCase = true) ||
                it.referenceId.contains(txSearch, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LuxuryTopHeader(
            title = "Wallet & Referrals",
            subtitle = "Earn ₹100 per verified player invite",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Fintech-grade Balance & Invite Card
            item {
                LuxuryCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "AVAILABLE BALANCE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = formatInr(availableBalance),
                                    style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (pendingWithdrawal > 0) {
                                    Text(
                                        text = "In payout queue: ${formatInr(pendingWithdrawal)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Button(
                                onClick = { showWithdrawDialog = true },
                                enabled = availableBalance >= CricSquadConstants.MIN_WITHDRAWAL_INR && !isBusy,
                                shape = RoundedCornerShape(CricSquadMetrics.RadiusChip),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .height(40.dp)
                                    .testTag("wallet_withdraw_button")
                            ) {
                                Text("Withdraw", style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                            shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "YOUR INVITE CODE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = referralCode,
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Row {
                                    IconButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(inviteLink))
                                            onCopiedMessage("Copied referral link!")
                                        }
                                    ) {
                                        Icon(Icons.Outlined.ContentCopy, "Copy link", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = {
                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(
                                                    Intent.EXTRA_TEXT,
                                                    "Join CricSquad & register as a Cricket Player using my code $referralCode: $inviteLink"
                                                )
                                            }
                                            context.startActivity(Intent.createChooser(sendIntent, "Share CricSquad Invite"))
                                        }
                                    ) {
                                        Icon(Icons.Outlined.Share, "Share invite", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }

                        Text(
                            text = "₹100 is credited automatically once your invited user registers with unique phone/WhatsApp and gets verified as a Cricket Player.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 2x2 KPI Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiMetricCard("Total Referrals", referrals.size.toString(), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                        KpiMetricCard("Pending Rewards", formatInr(pendingRewards), StatusBusy, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiMetricCard("Approved Rewards", formatInr(approvedRewards), StatusAvailable, Modifier.weight(1f))
                        KpiMetricCard("Total Withdrawn", formatInr(wallet?.totalWithdrawn ?: 0), MaterialTheme.colorScheme.onSurfaceVariant, Modifier.weight(1f))
                    }
                }
            }

            // Restrained TabRow
            item {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.onBackground,
                    indicator = { tabPositions ->
                        if (selectedTab < tabPositions.size) {
                            TabRowDefaults.SecondaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                                height = 1.5.dp,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    },
                    divider = { HairlineDivider() }
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Referrals (${referrals.size})", style = MaterialTheme.typography.labelMedium) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Ledger (${transactions.size})", style = MaterialTheme.typography.labelMedium) }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("Payouts (${withdrawals.size})", style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }

            when (selectedTab) {
                0 -> {
                    if (referrals.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.CardGiftcard,
                                title = "No Referrals Tracked Yet",
                                message = "Share your code $referralCode with local cricketers to earn ₹100 for every verified player."
                            )
                        }
                    } else {
                        items(referrals, key = { it.id }) { ref ->
                            LuxuryCard {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(ref.referredUserName, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "Code ${ref.referralCode} • ${formatTimestamp(ref.createdAt)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        StatusPill(label = ref.status)
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = if (ref.rewardCredited) "+₹100 Credited" else "₹100 Eligible",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            color = if (ref.rewardCredited) StatusAvailable else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        OutlinedTextField(
                            value = txSearch,
                            onValueChange = { txSearch = it },
                            placeholder = { Text("Search transactions...") },
                            leadingIcon = { Icon(Icons.Outlined.Search, null, Modifier.size(18.dp)) },
                            singleLine = true,
                            shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                            colors = luxuryTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (filteredTx.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.AccountBalanceWallet,
                                title = "No Wallet Transactions Yet",
                                message = "Every ₹100 referral bonus, withdrawal, and refund is recorded here."
                            )
                        }
                    } else {
                        items(filteredTx, key = { it.id }) { tx ->
                            val isCredit = tx.direction == "credit"
                            LuxuryCard {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tx.type, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = tx.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = formatTimestamp(tx.createdAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "${if (isCredit) "+" else "-"}${formatInr(tx.amount)}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                        color = if (isCredit) StatusAvailable else StatusUnavailable
                                    )
                                }
                            }
                        }
                    }
                }

                2 -> {
                    if (withdrawals.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.AccountBalanceWallet,
                                title = "No Withdrawal Requests",
                                message = "Once you have at least ₹100 available, withdraw directly to your UPI ID or Bank Account."
                            )
                        }
                    } else {
                        items(withdrawals, key = { it.id }) { w ->
                            LuxuryCard {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${formatInr(w.amount)} via ${w.method}",
                                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum")
                                        )
                                        StatusPill(label = w.status)
                                    }
                                    Text(
                                        text = if (w.method == "UPI") "UPI: ${w.upiId.orEmpty()}"
                                        else "Bank: ${w.bankAccountName.orEmpty()} • ${w.bankAccountNumber.orEmpty()} (${w.bankIfsc.orEmpty()})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (!w.payoutReferenceId.isNullOrBlank()) {
                                        Text(
                                            text = "Payout Ref: ${w.payoutReferenceId}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = StatusAvailable
                                        )
                                    }
                                    if (!w.adminNote.isNullOrBlank()) {
                                        Text(
                                            text = "Note: ${w.adminNote}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showWithdrawDialog) {
        WithdrawalDialog(
            availableBalance = availableBalance,
            isBusy = isBusy,
            onDismiss = { showWithdrawDialog = false },
            onSubmit = { amount, method, upi, accName, accNum, ifsc ->
                onSubmitWithdrawal(amount, method, upi, accName, accNum, ifsc) {
                    showWithdrawDialog = false
                }
            }
        )
    }
}

@Composable
private fun WithdrawalDialog(
    availableBalance: Int,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        amount: Int,
        method: String,
        upiId: String,
        bankAccountName: String,
        bankAccountNumber: String,
        bankIfsc: String
    ) -> Unit
) {
    var amountText by remember { mutableStateOf(availableBalance.coerceAtLeast(100).toString()) }
    var method by remember { mutableStateOf("UPI") }
    var upiId by remember { mutableStateOf("") }
    var bankName by remember { mutableStateOf("") }
    var bankAccount by remember { mutableStateOf("") }
    var bankIfsc by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(CricSquadMetrics.RadiusSheet),
        title = { Text("Request Payout", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Available Balance: ${formatInr(availableBalance)} (Min ₹${CricSquadConstants.MIN_WITHDRAWAL_INR})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() }.take(6); error = null },
                    label = { Text("Amount (₹) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                    colors = luxuryTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("withdraw_amount_input")
                )
                SingleSelectChipGroup(listOf("UPI", "Bank Transfer"), method) { method = it; error = null }
                if (method == "UPI") {
                    OutlinedTextField(
                        value = upiId,
                        onValueChange = { upiId = it; error = null },
                        label = { Text("UPI ID (e.g. name@upi) *") },
                        singleLine = true,
                        shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                        colors = luxuryTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("withdraw_upi_input")
                    )
                } else {
                    OutlinedTextField(value = bankName, onValueChange = { bankName = it; error = null }, label = { Text("Account Holder Name *") }, singleLine = true, shape = RoundedCornerShape(CricSquadMetrics.RadiusControl), colors = luxuryTextFieldColors(), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = bankAccount, onValueChange = { bankAccount = it.filter { ch -> ch.isDigit() }; error = null }, label = { Text("Account Number *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, shape = RoundedCornerShape(CricSquadMetrics.RadiusControl), colors = luxuryTextFieldColors(), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = bankIfsc, onValueChange = { bankIfsc = it.uppercase().take(15); error = null }, label = { Text("IFSC Code *") }, singleLine = true, shape = RoundedCornerShape(CricSquadMetrics.RadiusControl), colors = luxuryTextFieldColors(), modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toIntOrNull() ?: 0
                    when {
                        amt < CricSquadConstants.MIN_WITHDRAWAL_INR -> error = "Minimum withdrawal is ₹${CricSquadConstants.MIN_WITHDRAWAL_INR}."
                        amt > availableBalance -> error = "Amount exceeds available balance."
                        method == "UPI" && upiId.trim().length < 4 -> error = "Enter a valid UPI ID."
                        method == "Bank Transfer" && (bankName.trim().length < 2 || bankAccount.length < 6 || bankIfsc.length < 6) ->
                            error = "Complete all bank account fields."
                        else -> onSubmit(amt, method, upiId, bankName, bankAccount, bankIfsc)
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                modifier = Modifier.testTag("withdraw_confirm_button")
            ) { Text("Submit Request") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
