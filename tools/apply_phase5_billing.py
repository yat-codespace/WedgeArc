from pathlib import Path

ROOT = Path(".")

# 1. Add billing-ktx to gradle/libs.versions.toml
toml_path = ROOT / "gradle/libs.versions.toml"
toml = toml_path.read_text()
if 'billing =' not in toml:
    toml = toml.replace('glance = "1.1.1"\n', 'glance = "1.1.1"\nbilling = "7.1.1"\n')
if 'androidx-billing-ktx' not in toml:
    toml = toml.replace(
        'androidx-glance-material3 = { group = "androidx.glance", name = "glance-material3", version.ref = "glance" }\n',
        'androidx-glance-material3 = { group = "androidx.glance", name = "glance-material3", version.ref = "glance" }\n'
        'androidx-billing-ktx = { group = "com.android.billingclient", name = "billing-ktx", version.ref = "billing" }\n'
    )
toml_path.write_text(toml)

# 2. Add billing dependency to app/build.gradle.kts
gradle_path = ROOT / "app/build.gradle.kts"
gradle = gradle_path.read_text()
if 'androidx.billing.ktx' not in gradle:
    gradle = gradle.replace(
        '    implementation(libs.androidx.media3.exoplayer)\n',
        '    implementation(libs.androidx.billing.ktx)\n'
        '    implementation(libs.androidx.media3.exoplayer)\n'
    )
gradle_path.write_text(gradle)

# 3. Create billing package (ProEntitlementManager + WedgeArcBillingManager)
billing_dir = ROOT / "app/src/main/java/com/kookyphantom/wedgearc/billing"
billing_dir.mkdir(parents=True, exist_ok=True)

(billing_dir / "ProEntitlementManager.kt").write_text("""package com.kookyphantom.wedgearc.billing

import android.content.Context
import android.content.pm.ApplicationInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Offline-first Pro entitlement store backed by SharedPreferences so verified
 * purchases remain active without network connectivity.
 */
class ProEntitlementManager private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _isPro = MutableStateFlow(readPersistedProState())
    val isPro: StateFlow<Boolean> = _isPro.asStateFlow()

    val isDebuggable: Boolean
        get() = (appContext.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    private fun readPersistedProState(): Boolean {
        val verifiedPurchase = prefs.getBoolean(KEY_VERIFIED_PRO, false)
        val debugOverride = isDebuggable && prefs.getBoolean(KEY_DEBUG_PRO, false)
        return verifiedPurchase || debugOverride
    }

    fun setVerifiedPro(active: Boolean) {
        prefs.edit().putBoolean(KEY_VERIFIED_PRO, active).apply()
        _isPro.value = readPersistedProState()
    }

    fun setDebugProOverride(enabled: Boolean) {
        if (!isDebuggable) return
        prefs.edit().putBoolean(KEY_DEBUG_PRO, enabled).apply()
        _isPro.value = readPersistedProState()
    }

    companion object {
        private const val PREFS_NAME = "wedgearc_pro_prefs"
        private const val KEY_VERIFIED_PRO = "verified_pro_entitlement"
        private const val KEY_DEBUG_PRO = "debug_pro_override"

        @Volatile
        private var instance: ProEntitlementManager? = null

        fun getInstance(context: Context): ProEntitlementManager {
            return instance ?: synchronized(this) {
                instance ?: ProEntitlementManager(context.applicationContext).also {
                    instance = it
                }
            }
        }
    }
}
""")

(billing_dir / "WedgeArcBillingManager.kt").write_text("""package com.kookyphantom.wedgearc.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ProPlan(
    val productId: String,
    val productType: String,
    val title: String,
    val subtitle: String,
    val fallbackPrice: String,
    val badge: String? = null,
) {
    YEARLY(
        productId = "wedgearc_pro_yearly",
        productType = BillingClient.ProductType.SUBS,
        title = "Yearly Pro",
        subtitle = "7-day free trial, then billed annually",
        fallbackPrice = "$24.99 / yr",
        badge = "Best Value",
    ),
    MONTHLY(
        productId = "wedgearc_pro_monthly",
        productType = BillingClient.ProductType.SUBS,
        title = "Monthly Pro",
        subtitle = "Flexible month-to-month focus",
        fallbackPrice = "$3.99 / mo",
    ),
    LIFETIME(
        productId = "wedgearc_pro_lifetime",
        productType = BillingClient.ProductType.INAPP,
        title = "Lifetime Unlock",
        subtitle = "Pay once, own WedgeArc Pro forever",
        fallbackPrice = "$49.99 once",
    ),
}

class WedgeArcBillingManager private constructor(context: Context) : PurchasesUpdatedListener {

    private val appContext = context.applicationContext
    private val entitlementManager = ProEntitlementManager.getInstance(appContext)

    private val _productDetailsMap = MutableStateFlow>(emptyMap())
    val productDetailsMap: StateFlow> = _productDetailsMap.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .enablePrepaidPlans()
                .build(),
        )
        .build()

    init {
        connectAndSync()
    }

    fun connectAndSync(onConnected: (() -> Unit)? = null) {
        if (billingClient.isReady) {
            queryAllProducts()
            queryActivePurchases(notifyUser = false)
            onConnected?.invoke()
            return
        }

        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    queryAllProducts()
                    queryActivePurchases(notifyUser = false)
                    onConnected?.invoke()
                }
            }

            override fun onBillingServiceDisconnected() {
                // Will reconnect lazily on next user action.
            }
        })
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun formattedPriceFor(plan: ProPlan): String {
        val details = _productDetailsMap.value[plan.productId] ?: return plan.fallbackPrice
        return if (plan.productType == BillingClient.ProductType.SUBS) {
            details.subscriptionOfferDetails
                ?.firstOrNull()
                ?.pricingPhases
                ?.pricingPhaseList
                ?.lastOrNull()
                ?.formattedPrice ?: plan.fallbackPrice
        } else {
            details.oneTimePurchaseOfferDetails?.formattedPrice ?: plan.fallbackPrice
        }
    }

    fun launchPurchase(activity: Activity, plan: ProPlan) {
        if (!billingClient.isReady) {
            _statusMessage.value = "Connecting to Google Play..."
            connectAndSync {
                launchPurchaseInternal(activity, plan)
            }
            return
        }
        launchPurchaseInternal(activity, plan)
    }

    private fun launchPurchaseInternal(activity: Activity, plan: ProPlan) {
        val details = _productDetailsMap.value[plan.productId]
        if (details == null) {
            _statusMessage.value = "Play Store catalog not configured yet. Use Debug Pro Preview below to test."
            return
        }

        val productParamsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)

        if (plan.productType == BillingClient.ProductType.SUBS) {
            val offerToken = details.subscriptionOfferDetails?.firstOrNull()?.offerToken
            if (offerToken != null) {
                productParamsBuilder.setOfferToken(offerToken)
            }
        }

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParamsBuilder.build()))
            .build()

        billingClient.launchBillingFlow(activity, flowParams)
    }

    fun restorePurchases() {
        if (!billingClient.isReady) {
            _statusMessage.value = "Checking Google Play purchases..."
            connectAndSync {
                queryActivePurchases(notifyUser = true)
            }
            return
        }
        queryActivePurchases(notifyUser = true)
    }

    private fun queryAllProducts() {
        queryProductsByType(
            productIds = listOf(ProPlan.YEARLY.productId, ProPlan.MONTHLY.productId),
            productType = BillingClient.ProductType.SUBS,
        )
        queryProductsByType(
            productIds = listOf(ProPlan.LIFETIME.productId),
            productType = BillingClient.ProductType.INAPP,
        )
    }

    private fun queryProductsByType(productIds: List<String>, productType: String) {
        val products = productIds.map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(productType)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(products)
            .build()

        billingClient.queryProductDetailsAsync(params) { result, detailsList ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK && detailsList.isNotEmpty()) {
                val updated = _productDetailsMap.value.toMutableMap()
                detailsList.forEach { updated[it.productId] = it }
                _productDetailsMap.value = updated
            }
        }
    }

    private fun queryActivePurchases(notifyUser: Boolean) {
        val subsParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        val inappParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()

        billingClient.queryPurchasesAsync(subsParams) { subResult, subPurchases ->
            billingClient.queryPurchasesAsync(inappParams) { inappResult, inappPurchases ->
                if (subResult.responseCode == BillingClient.BillingResponseCode.OK ||
                    inappResult.responseCode == BillingClient.BillingResponseCode.OK
                ) {
                    val allPurchases = subPurchases + inappPurchases
                    val hasActivePro = allPurchases.any {
                        it.purchaseState == Purchase.PurchaseState.PURCHASED
                    }
                    allPurchases.filter {
                        it.purchaseState == Purchase.PurchaseState.PURCHASED && !it.isAcknowledged
                    }.forEach(::acknowledge)

                    entitlementManager.setVerifiedPro(hasActivePro)
                    if (notifyUser) {
                        _statusMessage.value = if (hasActivePro) {
                            "WedgeArc Pro restored!"
                        } else {
                            "No previous Pro purchases found on this account."
                        }
                    }
                }
            }
        }
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchases?.forEach { purchase ->
                    if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
                        if (!purchase.isAcknowledged) {
                            acknowledge(purchase)
                        }
                        entitlementManager.setVerifiedPro(true)
                        _statusMessage.value = "Welcome to WedgeArc Pro!"
                    }
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _statusMessage.value = null
            }
            else -> {
                _statusMessage.value = "Purchase could not be completed (${result.debugMessage})."
            }
        }
    }

    private fun acknowledge(purchase: Purchase) {
        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()
        billingClient.acknowledgePurchase(params) { _ -> }
    }

    companion object {
        @Volatile
        private var instance: WedgeArcBillingManager? = null

        fun getInstance(context: Context): WedgeArcBillingManager {
            return instance ?: synchronized(this) {
                instance ?: WedgeArcBillingManager(context.applicationContext).also {
                    instance = it
                }
            }
        }
    }
}
""")

# 4. Create ui/billing/WedgeArcPaywallSheet.kt
ui_billing_dir = ROOT / "app/src/main/java/com/kookyphantom/wedgearc/ui/billing"
ui_billing_dir.mkdir(parents=True, exist_ok=True)

(ui_billing_dir / "WedgeArcPaywallSheet.kt").write_text("""package com.kookyphantom.wedgearc.ui.billing

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kookyphantom.wedgearc.billing.ProEntitlementManager
import com.kookyphantom.wedgearc.billing.ProPlan
import com.kookyphantom.wedgearc.billing.WedgeArcBillingManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WedgeArcPaywallSheet(
    featureHighlight: String? = null,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val entitlementManager = remember { ProEntitlementManager.getInstance(context) }
    val billingManager = remember { WedgeArcBillingManager.getInstance(context) }

    val isPro by entitlementManager.isPro.collectAsStateWithLifecycle()
    val statusMessage by billingManager.statusMessage.collectAsStateWithLifecycle()
    var selectedPlan by rememberSaveable { mutableStateOf(ProPlan.YEARLY) }

    DisposableEffect(Unit) {
        onDispose { billingManager.clearStatusMessage() }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = if (isPro) "WedgeArc Pro Active" else "Upgrade to WedgeArc Pro",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Text(
                text = featureHighlight
                    ?: "Core 25m focus wedges stay free forever. Unlock deeper customization at your own pace.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ProBenefitRow(
                    icon = Icons.Rounded.GraphicEq,
                    title = "Multi-Soundscape Layering",
                    subtitle = "Blend Ocean Swell, Chimes & Lo-Fi Pads together",
                )
                ProBenefitRow(
                    icon = Icons.Rounded.AllInclusive,
                    title = "Unlimited Custom Routines",
                    subtitle = "Build as many micro-step stacks as you need",
                )
                ProBenefitRow(
                    icon = Icons.Rounded.Timer,
                    title = "Extended Focus Wedges",
                    subtitle = "Unlock 45m+ deep work blocks",
                )
            }

            if (!isPro) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ProPlan.entries.forEach { plan ->
                        val isSelected = selectedPlan == plan
                        OutlinedCard(
                            onClick = { selectedPlan = plan },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                            ),
                            colors = CardDefaults.outlinedCardColors(
                                containerColor = if (isSelected) {
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                            ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = plan.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        plan.badge?.let { badge ->
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.primary,
                                            ) {
                                                Text(
                                                    text = badge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = plan.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Text(
                                    text = billingManager.formattedPriceFor(plan),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        if (activity != null) {
                            billingManager.launchPurchase(activity, selectedPlan)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text(
                        text = "Continue with ${selectedPlan.title}",
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                }
            }

            statusMessage?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = { billingManager.restorePurchases() }) {
                    Text("Restore Purchases")
                }
                TextButton(onClick = onDismiss) {
                    Text(if (isPro) "Done" else "Maybe Later")
                }
            }

            if (entitlementManager.isDebuggable) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Preview Pro Entitlement (Debug)",
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Text(
                            text = "Toggle Pro features locally without Play Console",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = isPro,
                        onCheckedChange = { entitlementManager.setDebugProOverride(it) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ProBenefitRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
            modifier = Modifier.size(18.dp),
        )
    }
}
""")

# 5. Wire Pro gates into TimerScreen.kt
timer_path = ROOT / "app/src/main/java/com/kookyphantom/wedgearc/ui/timer/TimerScreen.kt"
timer = timer_path.read_text()
if 'WedgeArcPaywallSheet' not in timer:
    timer = timer.replace(
        'import androidx.compose.material.icons.rounded.Edit\n',
        'import androidx.compose.material.icons.rounded.Edit\nimport androidx.compose.material.icons.rounded.Lock\n'
    )
    timer = timer.replace(
        'import androidx.compose.runtime.saveable.rememberSaveable\n',
        'import androidx.compose.runtime.remember\nimport androidx.compose.runtime.saveable.rememberSaveable\n'
    )
    timer = timer.replace(
        'import com.kookyphantom.wedgearc.ui.theme.WedgeArcTheme\n',
        'import com.kookyphantom.wedgearc.billing.ProEntitlementManager\nimport com.kookyphantom.wedgearc.ui.billing.WedgeArcPaywallSheet\nimport com.kookyphantom.wedgearc.ui.theme.WedgeArcTheme\n'
    )
    timer = timer.replace(
        '    var showSoundscapeSheet by rememberSaveable { mutableStateOf(false) }\n',
        '    val entitlementManager = remember { ProEntitlementManager.getInstance(context) }\n'
        '    val isPro by entitlementManager.isPro.collectAsStateWithLifecycle()\n'
        '    var showSoundscapeSheet by rememberSaveable { mutableStateOf(false) }\n'
        '    var paywallHighlight by rememberSaveable { mutableStateOf<String?>(null) }\n'
    )
    timer = timer.replace(
        """    TimerScreenContent(
        uiState = uiState,
        activeAmbientCount = ambientTracks.values.count { it.isEnabled },
        onTaskNameChange = viewModel::updateTaskName,
        onSelectPreset = { minutes ->
            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            viewModel.selectPreset(minutes)
        },""",
        """    TimerScreenContent(
        uiState = uiState,
        isPro = isPro,
        activeAmbientCount = ambientTracks.values.count { it.isEnabled },
        onTaskNameChange = viewModel::updateTaskName,
        onSelectPreset = { minutes ->
            if (minutes >= 45 && !isPro) {
                paywallHighlight = "Extended 45m+ focus wedges are included in WedgeArc Pro."
            } else {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                viewModel.selectPreset(minutes)
            }
        },"""
    )
    timer = timer.replace(
        """            SoundscapeSheetContent(
                tracks = ambientTracks,
                isMixPlaying = isAmbientMixPlaying,
                onToggleSound = viewModel::setAmbientSoundEnabled,
                onVolumeChange = viewModel::setAmbientVolume,
                onToggleMixPlayback = viewModel::toggleAmbientMixPlayback,
            )""",
        """            SoundscapeSheetContent(
                tracks = ambientTracks,
                isPro = isPro,
                isMixPlaying = isAmbientMixPlaying,
                onToggleSound = { sound, enabled ->
                    val currentlyEnabledCount = ambientTracks.values.count { it.isEnabled }
                    if (enabled && !isPro && currentlyEnabledCount >= 1) {
                        paywallHighlight = "Layering multiple ambient sounds simultaneously is a WedgeArc Pro feature."
                    } else {
                        viewModel.setAmbientSoundEnabled(sound, enabled)
                    }
                },
                onVolumeChange = viewModel::setAmbientVolume,
                onToggleMixPlayback = viewModel::toggleAmbientMixPlayback,
            )"""
    )
    timer = timer.replace(
        """    if (showSoundscapeSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSoundscapeSheet = false },
            sheetState = sheetState,
        ) {
            SoundscapeSheetContent(""",
        """    paywallHighlight?.let { highlight ->
        WedgeArcPaywallSheet(
            featureHighlight = highlight,
            onDismiss = { paywallHighlight = null },
        )
    }

    if (showSoundscapeSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSoundscapeSheet = false },
            sheetState = sheetState,
        ) {
            SoundscapeSheetContent("""
    )
    timer = timer.replace(
        """@Composable
fun TimerScreenContent(
    uiState: TimerUiState,
    activeAmbientCount: Int,""",
        """@Composable
fun TimerScreenContent(
    uiState: TimerUiState,
    isPro: Boolean = true,
    activeAmbientCount: Int,"""
    )
    timer = timer.replace(
        """                TimerUiState.QUICK_SELECT_MINUTES.forEach { minutes ->
                    val isSelected = uiState.selectedPresetMinutes == minutes
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectPreset(minutes) },
                        label = {
                            Text(
                                text = "${minutes}m",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        },
                    )
                }""",
        """                TimerUiState.QUICK_SELECT_MINUTES.forEach { minutes ->
                    val isSelected = uiState.selectedPresetMinutes == minutes
                    val isLocked = minutes >= 45 && !isPro
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectPreset(minutes) },
                        label = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "${minutes}m",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                                if (isLocked) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = "Pro preset",
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                            }
                        },
                    )
                }"""
    )
    timer = timer.replace(
        """@Composable
private fun SoundscapeSheetContent(
    tracks: Map<AmbientSound, AmbientTrackState>,
    isMixPlaying: Boolean,""",
        """@Composable
private fun SoundscapeSheetContent(
    tracks: Map<AmbientSound, AmbientTrackState>,
    isPro: Boolean = true,
    isMixPlaying: Boolean,"""
    )
    timer_path.write_text(timer)

# 6. Wire Pro routine gate + Pro badge into RoutinesScreen.kt
routines_path = ROOT / "app/src/main/java/com/kookyphantom/wedgearc/ui/routines/RoutinesScreen.kt"
routines = routines_path.read_text()
if 'WedgeArcPaywallSheet' not in routines:
    routines = routines.replace(
        'import androidx.compose.material.icons.rounded.Add\n',
        'import androidx.compose.material.icons.rounded.Add\nimport androidx.compose.material.icons.rounded.AutoAwesome\n'
    )
    routines = routines.replace(
        'import androidx.compose.ui.semantics.contentDescription\n',
        'import androidx.compose.ui.platform.LocalContext\nimport androidx.compose.ui.semantics.contentDescription\n'
    )
    routines = routines.replace(
        'import com.kookyphantom.wedgearc.ui.theme.WedgeArcTheme\n',
        'import com.kookyphantom.wedgearc.billing.ProEntitlementManager\nimport com.kookyphantom.wedgearc.ui.billing.WedgeArcPaywallSheet\nimport com.kookyphantom.wedgearc.ui.theme.WedgeArcTheme\n'
    )
    routines = routines.replace(
        """    val routines by viewModel.routines.collectAsStateWithLifecycle()

    RoutinesScreenContent(
        routines = routines,
        onStartRoutine = onStartRoutine,
        onCreateRoutine = viewModel::createRoutine,
        onDeleteRoutine = viewModel::deleteRoutine,
        modifier = modifier,
    )""",
        """    val context = LocalContext.current
    val entitlementManager = remember { ProEntitlementManager.getInstance(context) }
    val isPro by entitlementManager.isPro.collectAsStateWithLifecycle()
    val routines by viewModel.routines.collectAsStateWithLifecycle()

    RoutinesScreenContent(
        routines = routines,
        isPro = isPro,
        onStartRoutine = onStartRoutine,
        onCreateRoutine = viewModel::createRoutine,
        onDeleteRoutine = viewModel::deleteRoutine,
        modifier = modifier,
    )"""
    )
    routines = routines.replace(
        """@Composable
fun RoutinesScreenContent(
    routines: List<RoutineWithSteps>,
    onStartRoutine: (RoutineWithSteps) -> Unit,""",
        """@Composable
fun RoutinesScreenContent(
    routines: List<RoutineWithSteps>,
    isPro: Boolean = true,
    onStartRoutine: (RoutineWithSteps) -> Unit,"""
    )
    routines = routines.replace(
        '    var showCreateSheet by rememberSaveable { mutableStateOf(false) }\n',
        '    var showCreateSheet by rememberSaveable { mutableStateOf(false) }\n'
        '    var paywallHighlight by rememberSaveable { mutableStateOf<String?>(null) }\n'
        '    val customRoutineCount = routines.count { !it.routine.isTemplate }\n'
    )
    routines = routines.replace(
        """            FilledTonalButton(
                onClick = { showCreateSheet = true },
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = "New")
            }""",
        """            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    onClick = { paywallHighlight = "Unlock unlimited custom routines, multi-soundscape layering, and 45m+ focus blocks." },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = if (isPro) "Pro" else "Go Pro")
                }

                FilledTonalButton(
                    onClick = {
                        if (!isPro && customRoutineCount >= 1) {
                            paywallHighlight = "Free accounts include 1 custom routine alongside the built-in templates. Upgrade to WedgeArc Pro for unlimited routines."
                        } else {
                            showCreateSheet = true
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "New")
                }
            }"""
    )
    routines = routines.replace(
        """    if (showCreateSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)""",
        """    paywallHighlight?.let { highlight ->
        WedgeArcPaywallSheet(
            featureHighlight = highlight,
            onDismiss = { paywallHighlight = null },
        )
    }

    if (showCreateSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)"""
    )
    routines_path.write_text(routines)

print("Phase 5 Google Play Billing & Pro Paywall applied successfully.")
