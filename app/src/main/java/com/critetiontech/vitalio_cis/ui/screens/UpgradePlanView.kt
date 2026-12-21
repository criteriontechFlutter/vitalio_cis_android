package com.critetiontech.ctvitalio.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.critetiontech.ctvitalio.R
import com.critetiontech.ctvitalio.ui.components.CommonAppBar
import com.critetiontech.ctvitalio.ui.feedback.HapticButton
import com.critetiontech.ctvitalio.ui.theme.LocalMyColorScheme
import com.critetiontech.ctvitalio.ui.theme.isAppDark
import com.critetiontech.ctvitalio.viewmodel.AddOnOption
import com.critetiontech.ctvitalio.viewmodel.PaymentKind
import com.critetiontech.ctvitalio.viewmodel.PaymentMode
import com.critetiontech.ctvitalio.viewmodel.PlanOption
import com.critetiontech.ctvitalio.viewmodel.UpgradePlanUiState
import com.critetiontech.ctvitalio.viewmodel.UpgradePlanViewModel
import com.critetiontech.ctvitalio.viewmodel.UpgradeStep
import com.critetiontech.myapplication.utils.LocalNavController
import java.text.NumberFormat
import java.util.Locale

// ─── Design tokens (Upgrade Plan / Confirm & Pay mockups) ─────────────────────
private val UpBlue = Color(0xFF1D6AE5)
private val UpBlueSelectedBg = Color(0xFFEAF2FE)
private val UpGreen = Color(0xFF16A34A)
private val UpGreenPill = Color(0xFF22C55E)
private val UpRed = Color(0xFFDC2626)

private val UpTextDark: Color @Composable get() = LocalMyColorScheme.current.textDarkColor
private val UpTextMid: Color @Composable get() = LocalMyColorScheme.current.textGreyColor
private val UpCard: Color @Composable get() = LocalMyColorScheme.current.dashboardContainerColor
private val UpBorder: Color
    @Composable get() = if (isAppDark) LocalMyColorScheme.current.borderGreyLightColor else Color(0xFFE5E7EB)
private val UpRowBg: Color
    @Composable get() = if (isAppDark) LocalMyColorScheme.current.dashboardBackgroundColor else Color(0xFFF5F7FA)

private fun rupees(amount: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("en-IN")).apply {
        maximumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
    }
    return "₹" + nf.format(amount)
}

@Composable
fun UpgradePlanScreen(vm: UpgradePlanViewModel = viewModel()) {
    val state by vm.state.collectAsState()
    val navController = LocalNavController.current

    val close: () -> Unit = { if (!vm.back()) navController.popBackStack() }
    val finish: () -> Unit = {
        navController.previousBackStackEntry?.savedStateHandle?.set(PLAN_UPGRADED_KEY, true)
        navController.popBackStack()
    }
    BackHandler(enabled = state.step != UpgradeStep.CHOOSE) {
        if (state.step == UpgradeStep.DONE) finish() else close()
    }

    val title = when (state.step) {
        UpgradeStep.CHOOSE -> stringResource(R.string.sub_upgrade_plan)
        UpgradeStep.CONFIRM -> stringResource(if (state.renew) R.string.up_renew_plan else R.string.up_confirm_pay)
        UpgradeStep.DONE -> stringResource(if (state.renew) R.string.up_renew_plan else R.string.sub_upgrade_plan)
    }
    CommonAppBar(title = title, onBack = { if (state.step == UpgradeStep.DONE) finish() else close() }) {
        Box(Modifier.fillMaxSize().background(LocalMyColorScheme.current.dashboardBackgroundColor)) {
            when {
                state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = UpBlue, strokeWidth = 3.dp)
                }
                state.loadError || state.plans.isEmpty() -> UpMessage(
                    icon = Icons.Default.ErrorOutline,
                    tint = UpRed,
                    title = stringResource(if (state.loadError) R.string.up_load_failed else R.string.up_no_plans),
                    action = stringResource(R.string.sub_retry),
                    onAction = vm::load,
                )
                state.step == UpgradeStep.CHOOSE -> ChoosePlan(state, vm)
                state.step == UpgradeStep.CONFIRM -> ConfirmPay(state, vm)
                else -> UpMessage(
                    icon = Icons.Default.CheckCircle,
                    tint = UpGreen,
                    title = stringResource(if (state.renew) R.string.up_renew_done_title else R.string.up_done_title),
                    body = stringResource(R.string.up_done_body, state.selectedPlan?.displayName.orEmpty()),
                    action = stringResource(R.string.up_done_action),
                    onAction = finish,
                )
            }
        }
    }
}

// ─── Step 1: Upgrade Plan ─────────────────────────────────────────────────────

@Composable
private fun ChoosePlan(state: UpgradePlanUiState, vm: UpgradePlanViewModel) {
    Column(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(stringResource(R.string.up_choose_plan), fontSize = 17.sp, fontWeight = FontWeight.Medium, color = UpTextDark)
            state.plans.forEach { plan ->
                PlanCard(
                    plan = plan,
                    isCurrent = plan.planId == state.currentPlanId,
                    selected = plan.planId == state.selectedPlanId,
                    selectedPricingId = state.selectedPricingId,
                    onSelect = { vm.selectPlan(plan.planId) },
                    onPricing = vm::selectPricing,
                )
            }
            if (state.addOns.isNotEmpty()) {
                Text(
                    stringResource(R.string.up_addons),
                    modifier = Modifier.padding(top = 6.dp),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    color = UpTextDark,
                )
                state.addOns.forEach { addOn ->
                    AddOnCard(addOn, checked = addOn.id in state.selectedAddOnIds) { vm.toggleAddOn(addOn.id) }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
        val plan = state.selectedPlan
        UpPrimaryButton(
            text = if (plan != null) stringResource(R.string.up_continue_with, plan.displayName)
            else stringResource(R.string.up_continue),
            enabled = state.canContinue,
            onClick = vm::toConfirm,
        )
    }
}

@Composable
private fun PlanCard(
    plan: PlanOption,
    isCurrent: Boolean,
    selected: Boolean,
    selectedPricingId: Int?,
    onSelect: () -> Unit,
    onPricing: (Int) -> Unit,
) {
    val accent = if (selected) UpBlue else UpTextMid
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected && !isAppDark) UpBlueSelectedBg else UpCard)
            .border(if (selected) 2.dp else 1.dp, if (selected) UpBlue else UpBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onSelect)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(plan.planTier?.uppercase().orEmpty(), fontSize = 16.sp, color = accent)
            if (isCurrent) {
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(R.string.sub_current_plan),
                    modifier = Modifier.background(UpGreenPill, RoundedCornerShape(20.dp)).padding(horizontal = 8.dp, vertical = 2.dp),
                    fontSize = 11.sp,
                    color = Color.White,
                )
            }
            Spacer(Modifier.weight(1f))
            SelectDot(selected)
        }
        Text(
            plan.planName?.uppercase().orEmpty(),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) UpBlue else UpTextDark,
        )
        plan.subHeading?.takeIf { it.isNotBlank() }?.let {
            Spacer(Modifier.height(10.dp))
            Text(it, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = if (selected) UpTextDark else UpTextMid)
        }
        plan.shortDescription?.takeIf { it.isNotBlank() }?.let {
            Spacer(Modifier.height(2.dp))
            Text(it, fontSize = 13.sp, color = UpTextMid)
        }

        val pricing = plan.enabledPricing
        val shown = pricing.firstOrNull { it.pricingId == selectedPricingId && selected } ?: pricing.first()
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(rupees(shown.payable), fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = UpTextDark)
            if (shown.listPrice > shown.payable) {
                Spacer(Modifier.width(6.dp))
                Text(rupees(shown.listPrice), fontSize = 13.sp, color = UpTextMid, textDecoration = TextDecoration.LineThrough)
            }
        }
        Text(
            stringResource(R.string.up_per_cycle, cycleUnit(shown.cycleName)),
            fontSize = 13.sp,
            color = UpTextMid,
        )
        plan.offers.orEmpty().mapNotNull { it.offerBenefit?.takeIf(String::isNotBlank) }.firstOrNull()?.let {
            Spacer(Modifier.height(6.dp))
            Text(
                it,
                modifier = Modifier.background(UpGreen.copy(alpha = 0.12f), RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 3.dp),
                fontSize = 12.sp,
                color = UpGreen,
                fontWeight = FontWeight.Medium,
            )
        }
        // Billing cycle choice, only for the selected plan and only when there is more than one.
        if (selected && pricing.size > 1) {
            Spacer(Modifier.height(10.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pricing.forEach { p ->
                    val on = p.pricingId == shown.pricingId
                    Text(
                        "${p.cycleName ?: ""} · ${rupees(p.payable)}",
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (on) UpBlue else UpCard)
                            .border(1.dp, if (on) UpBlue else UpBorder, RoundedCornerShape(20.dp))
                            .clickable { onPricing(p.pricingId) }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        fontSize = 12.sp,
                        color = if (on) Color.White else UpTextDark,
                    )
                }
            }
        }

        val features = plan.featureLines
        if (features.isNotEmpty()) {
            HorizontalDivider(Modifier.padding(vertical = 12.dp), thickness = 1.dp, color = UpBorder)
            Text(stringResource(R.string.up_included_features), fontSize = 16.sp, fontWeight = FontWeight.Medium, color = UpTextDark)
            Spacer(Modifier.height(4.dp))
            features.forEach { f ->
                Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Check, null, tint = UpGreen, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(f, fontSize = 13.sp, color = UpTextMid)
                }
            }
        }
    }
}

/** "Monthly" → "month", for "/ patient / month". */
@Composable
private fun cycleUnit(cycleName: String?): String {
    val n = cycleName.orEmpty().lowercase(Locale.ROOT)
    return when {
        n.startsWith("half") -> stringResource(R.string.up_cycle_half_year)
        n.startsWith("quarter") -> stringResource(R.string.up_cycle_quarter)
        n.startsWith("year") || n.startsWith("annual") -> stringResource(R.string.up_cycle_year)
        n.isBlank() || n.startsWith("month") -> stringResource(R.string.up_cycle_default)
        else -> n
    }
}

@Composable
private fun AddOnCard(addOn: AddOnOption, checked: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (checked && !isAppDark) UpBlueSelectedBg else UpCard)
            .border(if (checked) 2.dp else 1.dp, if (checked) UpBlue else UpBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onToggle)
            .padding(14.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(Modifier.weight(1f)) {
            Text(addOn.name.orEmpty(), fontSize = 15.sp, fontWeight = FontWeight.Medium, color = UpTextDark)
            addOn.description?.takeIf { it.isNotBlank() }?.let {
                Spacer(Modifier.height(2.dp))
                Text(it.replace(Regex("\\s+"), " ").trim(), fontSize = 12.sp, color = UpTextMid, maxLines = 3)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.up_addon_price, rupees(addOn.pricePerMonth ?: 0.0)),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = UpTextDark,
            )
        }
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (checked) UpBlue else Color.Transparent)
                .border(1.5.dp, if (checked) UpBlue else UpBorder, RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(15.dp))
        }
    }
}

// ─── Step 2: Confirm & Pay ────────────────────────────────────────────────────

@Composable
private fun ConfirmPay(state: UpgradePlanUiState, vm: UpgradePlanViewModel) {
    val plan = state.selectedPlan ?: return
    Column(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            UpWhiteCard {
                Text(stringResource(R.string.up_order_summary), fontSize = 18.sp, fontWeight = FontWeight.Medium, color = UpTextDark)
                Spacer(Modifier.height(6.dp))
                SummaryRow(stringResource(R.string.up_item), plan.displayName)
                if (state.renew) SummaryRow(stringResource(R.string.up_type), stringResource(R.string.up_type_renewal))
                SummaryRow(stringResource(R.string.up_billing_cycle), state.selectedPricing?.cycleName.orEmpty())
                state.selectedAddOns.forEach { a ->
                    SummaryRow(a.name.orEmpty(), rupees((a.pricePerMonth ?: 0.0) * state.months))
                }
                SummaryRow(stringResource(R.string.up_subtotal), rupees(state.subtotal))
                if (state.discount > 0) SummaryRow(stringResource(R.string.up_discount), "− " + rupees(state.discount), UpGreen)
                SummaryRow(stringResource(R.string.up_taxes), rupees(state.taxes))
                HorizontalDivider(Modifier.padding(vertical = 10.dp), thickness = 1.dp, color = UpBorder)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.up_total_payable), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = UpTextDark, modifier = Modifier.weight(1f))
                    Text(rupees(state.total), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = UpTextDark)
                }
            }

            UpWhiteCard {
                Text(stringResource(R.string.up_payment_method), fontSize = 18.sp, fontWeight = FontWeight.Medium, color = UpTextDark)
                HorizontalDivider(Modifier.padding(top = 10.dp, bottom = 12.dp), thickness = 1.dp, color = UpBorder)
                when {
                    state.paymentModesLoading && state.paymentModes.isEmpty() -> Box(
                        Modifier.fillMaxWidth().padding(vertical = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) { CircularProgressIndicator(color = UpBlue, strokeWidth = 2.dp, modifier = Modifier.size(24.dp)) }
                    state.paymentModes.isEmpty() -> Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(R.string.up_pay_modes_failed), fontSize = 13.sp, color = UpTextMid, textAlign = TextAlign.Center)
                        Text(
                            stringResource(R.string.sub_retry),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = vm::loadPaymentModes)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = UpBlue,
                        )
                    }
                    else -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        state.paymentModes.forEach { mode ->
                            PayModeRow(mode, state.maskedMobile, selected = mode.id == state.selectedPaymentModeId) {
                                vm.selectPaymentMode(mode.id)
                            }
                        }
                    }
                }
            }

            state.submitError?.let {
                Text(
                    it,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(UpRed.copy(alpha = 0.1f), RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    fontSize = 13.sp,
                    color = UpRed,
                )
            }
        }
        UpPrimaryButton(
            text = if (state.renew) stringResource(R.string.up_pay_amount, rupees(state.total)) else stringResource(R.string.up_continue_payment),
            enabled = !state.submitting && state.selectedPaymentMode != null,
            loading = state.submitting,
            onClick = vm::pay,
        )
    }
}

@Composable
private fun SummaryRow(label: String, value: String, valueColor: Color? = null) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 14.sp, color = UpTextMid, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(12.dp))
        Text(value, fontSize = 14.sp, color = valueColor ?: UpTextDark, textAlign = TextAlign.End)
    }
}

/** A PaymentModeMaster row: the server's name, with an icon and hint picked from what the name says. */
@Composable
private fun PayModeRow(mode: PaymentMode, maskedMobile: String?, selected: Boolean, onClick: () -> Unit) {
    val (icon, tint, subtitle) = when (mode.kind) {
        PaymentKind.UPI -> Triple(Icons.Rounded.PhoneAndroid, Color(0xFF7C3AED), maskedMobile ?: stringResource(R.string.up_pay_upi_sub))
        PaymentKind.CARD -> Triple(Icons.Rounded.CreditCard, Color(0xFF2563EB), stringResource(R.string.up_pay_card_sub))
        PaymentKind.ONLINE -> Triple(Icons.Rounded.AccountBalance, Color(0xFF1E40AF), stringResource(R.string.up_pay_netbanking_sub))
        PaymentKind.CHEQUE -> Triple(Icons.Rounded.Description, Color(0xFF0D9488), null)
        PaymentKind.CASH -> Triple(Icons.Rounded.Payments, Color(0xFFF59E0B), stringResource(R.string.up_pay_cash_sub))
        PaymentKind.OTHER -> Triple(Icons.Rounded.Payments, Color(0xFF64748B), null)
    }
    PayRow(icon, tint, mode.paymentMethodName.orEmpty().trim(), subtitle, selected, onClick)
}

@Composable
private fun PayRow(icon: ImageVector, tint: Color, title: String, subtitle: String?, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(UpRowBg)
            .border(1.dp, if (selected) UpBlue else Color.Transparent, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).background(tint.copy(alpha = 0.12f), RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = UpTextDark)
            subtitle?.let { Text(it, fontSize = 12.sp, color = UpTextMid) }
        }
        SelectDot(selected)
    }
}

// ─── Shared bits ──────────────────────────────────────────────────────────────

@Composable
private fun SelectDot(selected: Boolean) {
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(if (selected) UpBlue else Color.Transparent)
            .border(1.5.dp, if (selected) UpBlue else UpBorder, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(14.dp))
    }
}

@Composable
private fun UpWhiteCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(UpCard)
            .padding(16.dp),
    ) { content() }
}

@Composable
private fun UpPrimaryButton(text: String, enabled: Boolean, loading: Boolean = false, onClick: () -> Unit) {
    HapticButton(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(containerColor = UpBlue, disabledContainerColor = UpBlue.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .height(52.dp),
    ) {
        if (loading) {
            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
        } else {
            Text(text, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Color.White)
        }
    }
}

@Composable
private fun UpMessage(
    icon: ImageVector,
    tint: Color,
    title: String,
    body: String? = null,
    action: String,
    onAction: () -> Unit,
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
            Box(Modifier.size(80.dp).background(tint.copy(alpha = 0.12f), CircleShape), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = tint, modifier = Modifier.size(40.dp))
            }
            Spacer(Modifier.height(16.dp))
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = UpTextDark, textAlign = TextAlign.Center)
            body?.let {
                Spacer(Modifier.height(6.dp))
                Text(it, fontSize = 13.sp, color = UpTextMid, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(18.dp))
            HapticButton(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(containerColor = UpBlue),
                shape = RoundedCornerShape(12.dp),
            ) {
                if (icon == Icons.Default.ErrorOutline) {
                    Icon(Icons.Default.Refresh, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text(action, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
