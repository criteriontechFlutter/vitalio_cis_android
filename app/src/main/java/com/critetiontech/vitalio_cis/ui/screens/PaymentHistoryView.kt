package com.critetiontech.ctvitalio.ui.screens

import androidx.compose.foundation.lazy.itemsIndexed
import com.critetiontech.ctvitalio.ui.components.uniqueKeys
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.critetiontech.ctvitalio.R
import com.critetiontech.ctvitalio.ui.components.CommonAppBar
import com.critetiontech.ctvitalio.ui.feedback.HapticButton
import com.critetiontech.ctvitalio.ui.theme.LocalMyColorScheme
import com.critetiontech.ctvitalio.ui.theme.isAppDark
import com.critetiontech.ctvitalio.viewmodel.PatientBill
import com.critetiontech.ctvitalio.viewmodel.PaymentHistoryViewModel
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

// ─── Design tokens (Payment History mockup) ───────────────────────────────────
private val PhBlue = Color(0xFF1D6AE5)
private val PhInvoiceBg = Color(0xFFE8F0FE)
private val PhGreen = Color(0xFF16A34A)
private val PhGreenBg = Color(0xFFDCFCE7)
private val PhAmber = Color(0xFFB45309)
private val PhAmberBg = Color(0xFFFEF3C7)
private val PhRed = Color(0xFFDC2626)

private val PhTextDark: Color @Composable get() = LocalMyColorScheme.current.textDarkColor
private val PhTextMid: Color @Composable get() = LocalMyColorScheme.current.textGreyColor
private val PhCard: Color @Composable get() = LocalMyColorScheme.current.dashboardContainerColor
private val PhLine: Color
    @Composable get() = if (isAppDark) LocalMyColorScheme.current.borderGreyLightColor else Color(0xFFE5E7EB)

private val headerDate = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH)
private val rowDate = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)
private val fullDate = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a", Locale.ENGLISH)

private fun money(amount: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("en-IN")).apply {
        maximumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
    }
    return "₹" + nf.format(amount)
}

@Composable
fun PaymentHistoryScreen(vm: PaymentHistoryViewModel = viewModel()) {
    val state by vm.state.collectAsState()
    var invoice by remember { mutableStateOf<PatientBill?>(null) }

    CommonAppBar(title = stringResource(R.string.ph_title)) {
        Box(Modifier.fillMaxSize().background(LocalMyColorScheme.current.dashboardBackgroundColor)) {
            when {
                state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PhBlue, strokeWidth = 3.dp)
                }
                state.error -> PhMessage(Icons.Default.ErrorOutline, PhRed, stringResource(R.string.ph_load_failed), vm::load)
                state.bills.isEmpty() -> PhMessage(Icons.AutoMirrored.Rounded.ReceiptLong, PhBlue, stringResource(R.string.ph_empty), vm::load)
                else -> com.critetiontech.ctvitalio.ui.feedback.StretchPullRefreshBox(
                    isRefreshing = state.refreshing,
                    onRefresh = vm::refresh,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    // Bills grouped under a date header, as in the design.
                    val groups = state.bills.groupBy { it.dateTime?.toLocalDate() }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        groups.forEach { (date, bills) ->
                            item(key = "h-$date") { DateHeader(date) }
                            val keys = bills.uniqueKeys { "$date-${it.billMasterId}" }
                            itemsIndexed(bills, key = { i, _ -> keys[i] }) { _, bill -> BillCard(bill) { invoice = bill } }
                        }
                        item { Spacer(Modifier.height(8.dp)) }
                    }
                }
            }
        }
    }

    invoice?.let { InvoiceDialog(it) { invoice = null } }
}

@Composable
private fun DateHeader(date: LocalDate?) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        HorizontalDivider(Modifier.weight(1f), thickness = 1.dp, color = PhLine)
        Text(
            date?.format(headerDate) ?: "—",
            modifier = Modifier.padding(horizontal = 12.dp),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = PhTextMid,
        )
        HorizontalDivider(Modifier.weight(1f), thickness = 1.dp, color = PhLine)
    }
}

@Composable
private fun BillCard(bill: PatientBill, onInvoice: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(PhCard)
            .padding(14.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            Modifier.size(36.dp).background(PhBlue, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Rounded.CreditCard, null, tint = Color.White, modifier = Modifier.size(20.dp)) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                bill.itemName ?: stringResource(R.string.ph_subscription_payment),
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = PhTextDark,
            )
            Text(
                listOfNotNull(bill.dateTime?.format(rowDate), bill.paymentMethods).joinToString(" · "),
                fontSize = 12.sp,
                color = PhTextMid,
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(money(bill.amount), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = PhTextDark)
                Spacer(Modifier.width(8.dp))
                StatusPill(bill)
            }
        }
        Spacer(Modifier.width(8.dp))
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(if (isAppDark) PhBlue.copy(alpha = 0.2f) else PhInvoiceBg)
                .clickable(onClick = onInvoice)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.AutoMirrored.Rounded.ReceiptLong, null, tint = PhBlue, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.ph_invoice), fontSize = 12.sp, color = PhBlue)
        }
    }
}

@Composable
private fun StatusPill(bill: PatientBill) {
    val (text, fg, bg) = if (bill.isPaid) Triple(stringResource(R.string.ph_paid), PhGreen, PhGreenBg)
    else Triple(stringResource(R.string.ph_due, money(bill.balance)), PhAmber, PhAmberBg)
    Text(
        text,
        modifier = Modifier
            .background(if (isAppDark) fg.copy(alpha = 0.2f) else bg, RoundedCornerShape(20.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp),
        fontSize = 11.sp,
        color = fg,
    )
}

/** The bill's details: number, date, items, payments and totals. */
@Composable
private fun InvoiceDialog(bill: PatientBill, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(PhCard)
                .padding(18.dp),
        ) {
            Text(stringResource(R.string.ph_invoice_title), fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = PhTextDark)
            Spacer(Modifier.height(10.dp))
            InvoiceRow(stringResource(R.string.ph_bill_no), bill.billNumber.orEmpty())
            bill.dateTime?.let { InvoiceRow(stringResource(R.string.ph_date), it.format(fullDate)) }
            HorizontalDivider(Modifier.padding(vertical = 10.dp), thickness = 1.dp, color = PhLine)
            bill.billItems.orEmpty().forEach { item ->
                InvoiceRow(
                    item.itemName?.takeIf(String::isNotBlank) ?: stringResource(R.string.ph_subscription_payment),
                    money(item.totalAmount ?: item.itemCharge ?: 0.0),
                )
            }
            HorizontalDivider(Modifier.padding(vertical = 10.dp), thickness = 1.dp, color = PhLine)
            InvoiceRow(stringResource(R.string.up_subtotal), money(bill.totalAmount ?: bill.amount))
            if ((bill.totalDiscount ?: 0.0) > 0) InvoiceRow(stringResource(R.string.up_discount), "− " + money(bill.totalDiscount ?: 0.0))
            InvoiceRow(stringResource(R.string.up_total_payable), money(bill.amount), bold = true)
            bill.paymentDetails.orEmpty().forEach { p ->
                InvoiceRow(
                    p.paymentMethodName?.takeIf(String::isNotBlank) ?: stringResource(R.string.ph_paid),
                    money(p.paymentAmount ?: 0.0),
                )
            }
            if (!bill.isPaid) InvoiceRow(stringResource(R.string.ph_balance), money(bill.balance))
            Spacer(Modifier.height(14.dp))
            HapticButton(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = PhBlue),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.up_done_action), fontWeight = FontWeight.SemiBold) }
        }
    }
}

@Composable
private fun InvoiceRow(label: String, value: String, bold: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            modifier = Modifier.weight(1f),
            fontSize = 14.sp,
            color = if (bold) PhTextDark else PhTextMid,
            fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            value,
            fontSize = 14.sp,
            color = PhTextDark,
            fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
            textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun PhMessage(icon: ImageVector, tint: Color, title: String, onRetry: () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
            Box(Modifier.size(80.dp).background(tint.copy(alpha = 0.12f), CircleShape), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = tint, modifier = Modifier.size(38.dp))
            }
            Spacer(Modifier.height(16.dp))
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = PhTextDark, textAlign = TextAlign.Center)
            Spacer(Modifier.height(18.dp))
            HapticButton(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = PhBlue),
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(Icons.Default.Refresh, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.sub_retry), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
