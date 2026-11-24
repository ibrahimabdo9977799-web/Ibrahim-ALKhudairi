package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Skateboarding
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PromoCode
import com.example.ui.PromoFilter
import com.example.ui.UiState
import com.example.ui.theme.AmethystAccent
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.ArcadeGoldSoft
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.DeepNavySurface
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedNavyCard
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.HigherNavyContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LimeHoverboard
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OrangeHeadstart
import com.example.ui.theme.RoseBooster
import com.example.ui.theme.SkyDiamond
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun DashboardScreen(
    adminEmail: String,
    promoCodesState: UiState<List<PromoCode>>,
    redemptionCounts: Map<String, Int>,
    searchQuery: String,
    selectedFilter: PromoFilter,
    pendingToggleCodes: Set<String>,
    snackbarHostState: SnackbarHostState,
    onSearchQueryChange: (String) -> Unit,
    onFilterSelect: (PromoFilter) -> Unit,
    onCreateNewClick: () -> Unit,
    onEditClick: (PromoCode) -> Unit,
    onToggleActive: (PromoCode, Boolean) -> Unit,
    onDeleteConfirm: (PromoCode) -> Unit,
    onOpenRedemptions: (PromoCode) -> Unit,
    onCodeCopied: (String) -> Unit,
    onRetry: () -> Unit,
    onSignOutClick: () -> Unit,
) {
    val context = LocalContext.current
    var pendingDeleteCode by remember { mutableStateOf<PromoCode?>(null) }

    val allCodes = (promoCodesState as? UiState.Success)?.data.orEmpty()
    val nowMillis = System.currentTimeMillis()
    val activeCount = allCodes.count { it.active && !it.isExpired(nowMillis) }
    val inactiveOrExpiredCount = allCodes.size - activeCount

    val filteredCodes = remember(allCodes, searchQuery, selectedFilter) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        allCodes.filter { promo ->
            val expired = promo.isExpired()
            val matchesFilter = when (selectedFilter) {
                PromoFilter.ALL -> true
                PromoFilter.ACTIVE -> promo.active && !expired
                PromoFilter.INACTIVE -> !promo.active
                PromoFilter.EXPIRED -> expired
            }
            val matchesSearch = q.isEmpty() ||
                promo.effectiveCode.lowercase(Locale.ROOT).contains(q) ||
                promo.titleAr.lowercase(Locale.ROOT).contains(q) ||
                promo.titleEn.lowercase(Locale.ROOT).contains(q)
            matchesFilter && matchesSearch
        }
    }

    Scaffold(
        containerColor = ObsidianBg,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onCreateNewClick,
                modifier = Modifier.testTag("create_promo_fab"),
                containerColor = ElectricCyan,
                contentColor = ObsidianBg,
                shape = RoundedCornerShape(18.dp),
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.create_code_fab),
                    )
                },
                text = {
                    Text(
                        text = stringResource(R.string.create_code_fab),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = 96.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Header Bar
                item(key = "header") {
                    DashboardHeader(
                        adminEmail = adminEmail,
                        onSignOutClick = onSignOutClick,
                    )
                }

                // KPI Summary Strip
                item(key = "stats") {
                    StatsStrip(
                        total = allCodes.size,
                        active = activeCount,
                        inactiveOrExpired = inactiveOrExpiredCount,
                    )
                }

                // Search & Filters
                item(key = "search_filters") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("search_codes_input"),
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.search_codes_placeholder),
                                    color = TextMuted,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = ElectricCyan,
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { onSearchQueryChange("") },
                                        modifier = Modifier.testTag("clear_search_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Clear,
                                            contentDescription = stringResource(R.string.action_cancel),
                                            tint = TextSecondary,
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = DeepNavySurface,
                                unfocusedContainerColor = DeepNavySurface,
                                focusedBorderColor = ElectricCyan,
                                unfocusedBorderColor = SubtleBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                            ),
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val chips = listOf(
                                PromoFilter.ALL to stringResource(R.string.filter_all),
                                PromoFilter.ACTIVE to stringResource(R.string.filter_active),
                                PromoFilter.INACTIVE to stringResource(R.string.filter_inactive),
                                PromoFilter.EXPIRED to stringResource(R.string.filter_expired),
                            )
                            chips.forEach { (filter, label) ->
                                val selected = selectedFilter == filter
                                FilterChip(
                                    selected = selected,
                                    onClick = { onFilterSelect(filter) },
                                    modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}"),
                                    label = {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge,
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CyanContainer,
                                        selectedLabelColor = ElectricCyan,
                                        containerColor = DeepNavySurface,
                                        labelColor = TextSecondary,
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = SubtleBorder,
                                        selectedBorderColor = ElectricCyan.copy(alpha = 0.6f),
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                )
                            }
                        }
                    }
                }

                // Content States
                when (promoCodesState) {
                    is UiState.Loading -> {
                        item(key = "loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 64.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(color = ElectricCyan)
                            }
                        }
                    }

                    is UiState.Error -> {
                        item(key = "error") {
                            ErrorStateCard(
                                message = promoCodesState.message,
                                onRetry = onRetry,
                            )
                        }
                    }

                    is UiState.Success -> {
                        if (filteredCodes.isEmpty()) {
                            item(key = "empty") {
                                EmptyCodesCard(isFiltered = allCodes.isNotEmpty())
                            }
                        } else {
                            items(
                                items = filteredCodes,
                                key = { it.effectiveCode },
                            ) { promo ->
                                val codeId = promo.effectiveCode
                                val count = redemptionCounts[codeId] ?: 0
                                PromoCodeCard(
                                    promo = promo,
                                    redemptionCount = count,
                                    isToggling = codeId in pendingToggleCodes,
                                    onCopyClick = {
                                        copyToClipboard(context, codeId)
                                        onCodeCopied(codeId)
                                    },
                                    onToggleActive = { checked -> onToggleActive(promo, checked) },
                                    onRedemptionsClick = { onOpenRedemptions(promo) },
                                    onEditClick = { onEditClick(promo) },
                                    onDeleteClick = { pendingDeleteCode = promo },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDeleteCode?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteCode = null },
            containerColor = ElevatedNavyCard,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = {
                Text(
                    text = stringResource(R.string.delete_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.delete_dialog_message),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CoralContainer,
                        border = BorderStroke(1.dp, CoralDanger.copy(alpha = 0.4f)),
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = target.effectiveCode,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = CoralDanger,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val toDelete = target
                        pendingDeleteCode = null
                        onDeleteConfirm(toDelete)
                    },
                    modifier = Modifier.testTag("confirm_delete_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CoralDanger,
                        contentColor = ObsidianBg,
                    ),
                ) {
                    Text(
                        text = stringResource(R.string.delete_dialog_confirm),
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteCode = null },
                    modifier = Modifier.testTag("cancel_delete_button"),
                ) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = TextSecondary,
                    )
                }
            },
        )
    }
}

@Composable
private fun DashboardHeader(
    adminEmail: String,
    onSignOutClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = ElevatedNavyCard,
        border = BorderStroke(1.dp, SubtleBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(CyanContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ConfirmationNumber,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = adminEmail,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFamily
                            ),
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            IconButton(
                onClick = onSignOutClick,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("dashboard_sign_out_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = stringResource(R.string.sign_out_action),
                    tint = CoralDanger,
                )
            }
        }
    }
}

@Composable
private fun StatsStrip(
    total: Int,
    active: Int,
    inactiveOrExpired: Int,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        StatMetricCard(
            label = stringResource(R.string.stat_total_codes),
            value = total.toString(),
            accent = ElectricCyan,
            modifier = Modifier.weight(1f),
        )
        StatMetricCard(
            label = stringResource(R.string.stat_active_codes),
            value = active.toString(),
            accent = EmeraldActive,
            modifier = Modifier.weight(1f),
        )
        StatMetricCard(
            label = stringResource(R.string.stat_inactive_codes),
            value = inactiveOrExpired.toString(),
            accent = ArcadeGold,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun StatMetricCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = DeepNavySurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = accent,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PromoCodeCard(
    promo: PromoCode,
    redemptionCount: Int,
    isToggling: Boolean,
    onCopyClick: () -> Unit,
    onToggleActive: (Boolean) -> Unit,
    onRedemptionsClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    val codeId = promo.effectiveCode
    val expired = promo.isExpired()
    val formatter = remember { NumberFormat.getIntegerInstance(Locale.US) }
    val dateFormatter = remember { SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US) }

    val statusColor = when {
        expired -> CoralDanger
        promo.active -> EmeraldActive
        else -> TextMuted
    }
    val statusContainer = when {
        expired -> CoralContainer
        promo.active -> EmeraldContainer
        else -> HigherNavyContainer
    }
    val statusText = when {
        expired -> stringResource(R.string.status_expired)
        promo.active -> stringResource(R.string.status_active)
        else -> stringResource(R.string.status_inactive)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("promo_card_$codeId"),
        shape = RoundedCornerShape(20.dp),
        color = ElevatedNavyCard,
        border = BorderStroke(
            width = 1.dp,
            color = if (promo.active && !expired) ElectricCyan.copy(alpha = 0.35f) else SubtleBorder,
        ),
        tonalElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Top Row: Code Pill + Copy + Status Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        onClick = onCopyClick,
                        shape = RoundedCornerShape(12.dp),
                        color = DeepNavySurface,
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
                        modifier = Modifier.testTag("copy_code_pill_$codeId"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = codeId,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp,
                                    ),
                                    color = ElectricCyan,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = stringResource(R.string.action_copy_code),
                                tint = ElectricCyan,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = statusContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(statusColor)
                        )
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelMedium,
                            color = statusColor,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            // Titles (Arabic & English)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = promo.titleAr.ifBlank { codeId },
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
                if (promo.titleEn.isNotBlank()) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = promo.titleEn,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // Reward Chips FlowRow
            val rewardBadges = buildList {
                if (promo.coins > 0L) add(RewardBadge(Icons.Rounded.MonetizationOn, "${formatter.format(promo.coins)} ${stringResource(R.string.reward_coins)}", ArcadeGold))
                if (promo.keys > 0L) add(RewardBadge(Icons.Rounded.Key, "${formatter.format(promo.keys)} ${stringResource(R.string.reward_keys)}", ElectricCyan))
                if (promo.mysteryBoxes > 0L) add(RewardBadge(Icons.Rounded.CardGiftcard, "${formatter.format(promo.mysteryBoxes)} ${stringResource(R.string.reward_mystery_boxes)}", AmethystAccent))
                if (promo.goldenBoxes > 0L) add(RewardBadge(Icons.Rounded.Inventory2, "${formatter.format(promo.goldenBoxes)} ${stringResource(R.string.reward_golden_boxes)}", ArcadeGold))
                if (promo.diamondBoxes > 0L) add(RewardBadge(Icons.Rounded.Diamond, "${formatter.format(promo.diamondBoxes)} ${stringResource(R.string.reward_diamond_boxes)}", SkyDiamond))
                if (promo.hoverboards > 0L) add(RewardBadge(Icons.Rounded.Skateboarding, "${formatter.format(promo.hoverboards)} ${stringResource(R.string.reward_hoverboards)}", LimeHoverboard))
                if (promo.scoreBoosters > 0L) add(RewardBadge(Icons.Rounded.Stars, "${formatter.format(promo.scoreBoosters)} ${stringResource(R.string.reward_score_boosters)}", RoseBooster))
                if (promo.headstarts > 0L) add(RewardBadge(Icons.Rounded.RocketLaunch, "${formatter.format(promo.headstarts)} ${stringResource(R.string.reward_headstarts)}", OrangeHeadstart))
            }

            if (rewardBadges.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    rewardBadges.forEach { badge ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = badge.tint.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, badge.tint.copy(alpha = 0.30f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = badge.icon,
                                    contentDescription = null,
                                    tint = badge.tint,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = badge.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = badge.tint,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }

            // Limits & Expiration Info Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(DeepNavySurface)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Group,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(16.dp),
                    )
                    val limitLabel = if (promo.maxUses > 0L) {
                        "$redemptionCount / ${formatter.format(promo.maxUses)}"
                    } else {
                        "$redemptionCount / ${stringResource(R.string.label_unlimited)}"
                    }
                    Text(
                        text = "${stringResource(R.string.label_redemptions_count)}: $limitLabel",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = if (expired) CoralDanger else TextSecondary,
                        modifier = Modifier.size(15.dp),
                    )
                    val expiryText = promo.expiresAt?.let { dateFormatter.format(it.toDate()) }
                        ?: stringResource(R.string.label_no_expiry)
                    Text(
                        text = expiryText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (expired) CoralDanger else TextSecondary,
                    )
                }
            }

            HorizontalDivider(color = SubtleBorder.copy(alpha = 0.6f))

            // Action Row: Toggle Active + Redemptions + Edit + Delete
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Switch(
                        checked = promo.active,
                        onCheckedChange = { checked -> onToggleActive(checked) },
                        enabled = !isToggling,
                        modifier = Modifier.testTag("toggle_active_switch_$codeId"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianBg,
                            checkedTrackColor = EmeraldActive,
                            uncheckedThumbColor = TextSecondary,
                            uncheckedTrackColor = DeepNavySurface,
                        ),
                    )
                    Text(
                        text = if (promo.active) stringResource(R.string.status_active) else stringResource(R.string.status_inactive),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (promo.active) EmeraldActive else TextSecondary,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    OutlinedButton(
                        onClick = onRedemptionsClick,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("redemptions_button_$codeId"),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        border = BorderStroke(1.dp, ArcadeGold.copy(alpha = 0.45f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = ArcadeGoldSoft.copy(alpha = 0.45f),
                            contentColor = ArcadeGold,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Group,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${stringResource(R.string.action_redemptions)} ($redemptionCount)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    IconButton(
                        onClick = onEditClick,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("edit_code_button_$codeId"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.action_edit),
                            tint = ElectricCyan,
                        )
                    }

                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("delete_code_button_$codeId"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = CoralDanger,
                        )
                    }
                }
            }
        }
    }
}

private data class RewardBadge(
    val icon: ImageVector,
    val label: String,
    val tint: Color,
)

@Composable
private fun EmptyCodesCard(isFiltered: Boolean) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        shape = RoundedCornerShape(22.dp),
        color = ElevatedNavyCard,
        border = BorderStroke(1.dp, SubtleBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(CyanContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(34.dp),
                )
            }
            Text(
                text = stringResource(
                    if (isFiltered) R.string.empty_filter_title else R.string.empty_codes_title
                ),
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
            )
            Text(
                text = stringResource(
                    if (isFiltered) R.string.empty_filter_subtitle else R.string.empty_codes_subtitle
                ),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
    }
}

@Composable
private fun ErrorStateCard(
    message: String,
    onRetry: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        shape = RoundedCornerShape(20.dp),
        color = CoralContainer,
        border = BorderStroke(1.dp, CoralDanger.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = CoralDanger,
                modifier = Modifier.size(36.dp),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
            )
            Button(
                onClick = onRetry,
                modifier = Modifier.testTag("retry_load_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = ObsidianBg,
                ),
            ) {
                Text(
                    text = stringResource(R.string.action_retry),
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("PromoCode", text))
}
