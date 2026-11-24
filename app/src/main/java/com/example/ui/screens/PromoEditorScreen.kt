package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Skateboarding
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PromoCode
import com.example.data.PromoCodeDraft
import com.example.data.PromoCodeValidator
import com.example.ui.theme.AmethystAccent
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.DeepNavySurface
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedNavyCard
import com.example.ui.theme.EmeraldActive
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PromoEditorScreen(
    editingCode: PromoCode?,
    isSaving: Boolean,
    onBack: () -> Unit,
    onSave: (editingCodeId: String?, draft: PromoCodeDraft, onError: (String) -> Unit) -> Unit,
) {
    BackHandler(enabled = !isSaving, onBack = onBack)

    val isEditMode = editingCode != null
    val initialDraft = remember(editingCode) {
        editingCode?.let { PromoCodeDraft.fromPromoCode(it) } ?: PromoCodeDraft()
    }

    var code by remember(editingCode) { mutableStateOf(initialDraft.code) }
    var titleAr by remember(editingCode) { mutableStateOf(initialDraft.titleAr) }
    var titleEn by remember(editingCode) { mutableStateOf(initialDraft.titleEn) }
    var active by remember(editingCode) { mutableStateOf(initialDraft.active) }

    var coinsText by remember(editingCode) { mutableStateOf(initialDraft.coins.toString()) }
    var keysText by remember(editingCode) { mutableStateOf(initialDraft.keys.toString()) }
    var mysteryBoxesText by remember(editingCode) { mutableStateOf(initialDraft.mysteryBoxes.toString()) }
    var goldenBoxesText by remember(editingCode) { mutableStateOf(initialDraft.goldenBoxes.toString()) }
    var diamondBoxesText by remember(editingCode) { mutableStateOf(initialDraft.diamondBoxes.toString()) }
    var hoverboardsText by remember(editingCode) { mutableStateOf(initialDraft.hoverboards.toString()) }
    var scoreBoostersText by remember(editingCode) { mutableStateOf(initialDraft.scoreBoosters.toString()) }
    var headstartsText by remember(editingCode) { mutableStateOf(initialDraft.headstarts.toString()) }

    var maxUsesText by remember(editingCode) { mutableStateOf(initialDraft.maxUses.toString()) }
    var hasExpiry by remember(editingCode) { mutableStateOf(initialDraft.expiresAtMillis != null) }
    var expiresAtMillis by remember(editingCode) {
        mutableStateOf(
            initialDraft.expiresAtMillis ?: (System.currentTimeMillis() + 7L * 24 * 60 * 60 * 1000)
        )
    }

    var showDatePicker by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val dateFormatter = remember { SimpleDateFormat("yyyy/MM/dd - HH:mm", Locale.US) }

    Scaffold(
        containerColor = ObsidianBg,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(
                            if (isEditMode) R.string.editor_edit_title else R.string.editor_create_title
                        ),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        enabled = !isSaving,
                        modifier = Modifier.testTag("editor_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DeepNavySurface,
                    titleContentColor = TextPrimary,
                    navigationIconContentColor = ElectricCyan,
                ),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                AnimatedVisibility(visible = validationError != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = CoralContainer,
                        border = BorderStroke(1.dp, CoralDanger.copy(alpha = 0.5f)),
                    ) {
                        Text(
                            text = validationError.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = CoralDanger,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }

                // Section 1: Identity
                EditorSectionCard(title = stringResource(R.string.editor_section_identity)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            OutlinedTextField(
                                value = code,
                                onValueChange = { input ->
                                    if (!isEditMode) {
                                        code = PromoCodeValidator.normalizeCode(input)
                                        validationError = null
                                    }
                                },
                                enabled = !isEditMode && !isSaving,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("promo_code_input"),
                                label = {
                                    Text(
                                        text = stringResource(R.string.field_code_label),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                                placeholder = {
                                    Text(
                                        text = "BLITZ2026",
                                        fontFamily = JetBrainsMonoFamily,
                                        color = TextMuted,
                                    )
                                },
                                textStyle = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isEditMode) TextSecondary else ElectricCyan,
                                ),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Characters,
                                    autoCorrectEnabled = false,
                                ),
                                shape = RoundedCornerShape(14.dp),
                                colors = editorFieldColors(),
                            )
                        }

                        if (!isEditMode) {
                            FilledTonalButton(
                                onClick = {
                                    code = PromoCodeValidator.generateRandomCode()
                                    validationError = null
                                },
                                enabled = !isSaving,
                                modifier = Modifier
                                    .height(54.dp)
                                    .testTag("generate_random_code_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = CyanContainer,
                                    contentColor = ElectricCyan,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Casino,
                                    contentDescription = stringResource(R.string.action_generate_random),
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.action_generate_random),
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = titleAr,
                        onValueChange = {
                            titleAr = it.take(PromoCodeValidator.MAX_TITLE_LENGTH)
                            validationError = null
                        },
                        enabled = !isSaving,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("title_ar_input"),
                        label = { Text(stringResource(R.string.field_title_ar_label)) },
                        placeholder = { Text("مثال: هدية الموسم الذهبي", color = TextMuted) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = editorFieldColors(),
                    )

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = titleEn,
                            onValueChange = {
                                titleEn = it.take(PromoCodeValidator.MAX_TITLE_LENGTH)
                                validationError = null
                            },
                            enabled = !isSaving,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("title_en_input"),
                            label = { Text(stringResource(R.string.field_title_en_label)) },
                            placeholder = { Text("e.g. Golden Season Gift", color = TextMuted) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = editorFieldColors(),
                        )
                    }

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = DeepNavySurface,
                        border = BorderStroke(1.dp, SubtleBorder),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.field_active_label),
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                            )
                            Switch(
                                checked = active,
                                onCheckedChange = { active = it },
                                enabled = !isSaving,
                                modifier = Modifier.testTag("editor_active_switch"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = ObsidianBg,
                                    checkedTrackColor = EmeraldActive,
                                ),
                            )
                        }
                    }
                }

                // Section 2: 8 Rewards Grid
                EditorSectionCard(title = stringResource(R.string.editor_section_rewards)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        RewardNumberField(
                            label = stringResource(R.string.reward_coins),
                            value = coinsText,
                            onValueChange = { coinsText = filterDigits(it) },
                            icon = Icons.Rounded.MonetizationOn,
                            tint = ArcadeGold,
                            enabled = !isSaving,
                            tag = "reward_coins_input",
                            modifier = Modifier.weight(1f),
                        )
                        RewardNumberField(
                            label = stringResource(R.string.reward_keys),
                            value = keysText,
                            onValueChange = { keysText = filterDigits(it) },
                            icon = Icons.Rounded.Key,
                            tint = ElectricCyan,
                            enabled = !isSaving,
                            tag = "reward_keys_input",
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        RewardNumberField(
                            label = stringResource(R.string.reward_mystery_boxes),
                            value = mysteryBoxesText,
                            onValueChange = { mysteryBoxesText = filterDigits(it) },
                            icon = Icons.Rounded.CardGiftcard,
                            tint = AmethystAccent,
                            enabled = !isSaving,
                            tag = "reward_mystery_boxes_input",
                            modifier = Modifier.weight(1f),
                        )
                        RewardNumberField(
                            label = stringResource(R.string.reward_golden_boxes),
                            value = goldenBoxesText,
                            onValueChange = { goldenBoxesText = filterDigits(it) },
                            icon = Icons.Rounded.Inventory2,
                            tint = ArcadeGold,
                            enabled = !isSaving,
                            tag = "reward_golden_boxes_input",
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        RewardNumberField(
                            label = stringResource(R.string.reward_diamond_boxes),
                            value = diamondBoxesText,
                            onValueChange = { diamondBoxesText = filterDigits(it) },
                            icon = Icons.Rounded.Diamond,
                            tint = SkyDiamond,
                            enabled = !isSaving,
                            tag = "reward_diamond_boxes_input",
                            modifier = Modifier.weight(1f),
                        )
                        RewardNumberField(
                            label = stringResource(R.string.reward_hoverboards),
                            value = hoverboardsText,
                            onValueChange = { hoverboardsText = filterDigits(it) },
                            icon = Icons.Rounded.Skateboarding,
                            tint = LimeHoverboard,
                            enabled = !isSaving,
                            tag = "reward_hoverboards_input",
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        RewardNumberField(
                            label = stringResource(R.string.reward_score_boosters),
                            value = scoreBoostersText,
                            onValueChange = { scoreBoostersText = filterDigits(it) },
                            icon = Icons.Rounded.Stars,
                            tint = RoseBooster,
                            enabled = !isSaving,
                            tag = "reward_score_boosters_input",
                            modifier = Modifier.weight(1f),
                        )
                        RewardNumberField(
                            label = stringResource(R.string.reward_headstarts),
                            value = headstartsText,
                            onValueChange = { headstartsText = filterDigits(it) },
                            icon = Icons.Rounded.RocketLaunch,
                            tint = OrangeHeadstart,
                            enabled = !isSaving,
                            tag = "reward_headstarts_input",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Section 3: Max Uses & Optional Expiration
                EditorSectionCard(title = stringResource(R.string.editor_section_limits)) {
                    OutlinedTextField(
                        value = maxUsesText,
                        onValueChange = { maxUsesText = filterDigits(it) },
                        enabled = !isSaving,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("max_uses_input"),
                        label = { Text(stringResource(R.string.label_max_uses)) },
                        supportingText = {
                            Text(
                                text = stringResource(R.string.field_max_uses_hint),
                                color = TextSecondary,
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        colors = editorFieldColors(),
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(
                            "0" to stringResource(R.string.label_unlimited),
                            "25" to "25",
                            "100" to "100",
                            "500" to "500",
                            "1000" to "1000",
                        ).forEach { (preset, label) ->
                            SuggestionChip(
                                onClick = { maxUsesText = preset },
                                label = { Text(label) },
                                colors = SuggestionChipDefaults.suggestionChipColors(
                                    containerColor = DeepNavySurface,
                                    labelColor = ElectricCyan,
                                ),
                                border = BorderStroke(1.dp, SubtleBorder),
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = DeepNavySurface,
                        border = BorderStroke(1.dp, SubtleBorder),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = stringResource(R.string.field_expiry_toggle),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                )
                                Switch(
                                    checked = hasExpiry,
                                    onCheckedChange = { hasExpiry = it },
                                    enabled = !isSaving,
                                    modifier = Modifier.testTag("expiry_toggle_switch"),
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = ObsidianBg,
                                        checkedTrackColor = ArcadeGold,
                                    ),
                                )
                            }

                            AnimatedVisibility(visible = hasExpiry) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedButton(
                                        onClick = { showDatePicker = true },
                                        enabled = !isSaving,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("pick_expiry_date_button"),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, ArcadeGold.copy(alpha = 0.5f)),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CalendarMonth,
                                            contentDescription = null,
                                            tint = ArcadeGold,
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "${stringResource(R.string.field_pick_date)}: ${dateFormatter.format(Date(expiresAtMillis))}",
                                            color = ArcadeGold,
                                            style = MaterialTheme.typography.labelLarge,
                                        )
                                    }

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        val dayMs = 24L * 60 * 60 * 1000
                                        listOf(
                                            "+24 ساعة" to dayMs,
                                            "+3 أيام" to 3 * dayMs,
                                            "+7 أيام" to 7 * dayMs,
                                            "+30 يوماً" to 30 * dayMs,
                                        ).forEach { (label, offset) ->
                                            SuggestionChip(
                                                onClick = { expiresAtMillis = System.currentTimeMillis() + offset },
                                                label = { Text(label) },
                                                colors = SuggestionChipDefaults.suggestionChipColors(
                                                    containerColor = ElevatedNavyCard,
                                                    labelColor = ArcadeGold,
                                                ),
                                                border = BorderStroke(1.dp, ArcadeGold.copy(alpha = 0.35f)),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Save Button
                Button(
                    onClick = {
                        val draft = PromoCodeDraft(
                            code = editingCode?.effectiveCode ?: PromoCodeValidator.normalizeCode(code),
                            titleAr = titleAr.trim(),
                            titleEn = titleEn.trim(),
                            active = active,
                            coins = coinsText.toLongOrNull() ?: 0L,
                            keys = keysText.toLongOrNull() ?: 0L,
                            mysteryBoxes = mysteryBoxesText.toLongOrNull() ?: 0L,
                            goldenBoxes = goldenBoxesText.toLongOrNull() ?: 0L,
                            diamondBoxes = diamondBoxesText.toLongOrNull() ?: 0L,
                            hoverboards = hoverboardsText.toLongOrNull() ?: 0L,
                            scoreBoosters = scoreBoostersText.toLongOrNull() ?: 0L,
                            headstarts = headstartsText.toLongOrNull() ?: 0L,
                            maxUses = maxUsesText.toLongOrNull() ?: 0L,
                            expiresAtMillis = if (hasExpiry) expiresAtMillis else null,
                        )
                        val localError = PromoCodeValidator.validateDraft(draft)
                        if (localError != null) {
                            validationError = localError
                        } else {
                            validationError = null
                            onSave(editingCode?.effectiveCode, draft) { err ->
                                validationError = err
                            }
                        }
                    },
                    enabled = !isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("save_promo_code_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricCyan,
                        contentColor = ObsidianBg,
                    ),
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = ObsidianBg,
                            strokeWidth = 2.5.dp,
                        )
                    } else {
                        Icon(
                            imageVector = if (isEditMode) Icons.Rounded.Check else Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(
                                if (isEditMode) R.string.action_save else R.string.action_create
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = expiresAtMillis,
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { selectedUtcMidnight ->
                            // Set expiry to end of selected day (23:59)
                            expiresAtMillis = selectedUtcMidnight + (23L * 60 + 59) * 60 * 1000
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(stringResource(R.string.action_save), color = ElectricCyan)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel), color = TextSecondary)
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun EditorSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = ElevatedNavyCard,
        border = BorderStroke(1.dp, SubtleBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = ElectricCyan,
                fontWeight = FontWeight.Bold,
            )
            content()
        }
    }
}

@Composable
private fun RewardNumberField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    icon: ImageVector,
    tint: Color,
    enabled: Boolean,
    tag: String,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        modifier = modifier.testTag(tag),
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
            )
        },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp),
            )
        },
        textStyle = MaterialTheme.typography.bodyLarge.copy(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
        ),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        shape = RoundedCornerShape(14.dp),
        colors = editorFieldColors(focusedBorder = tint),
    )
}

@Composable
private fun editorFieldColors(focusedBorder: Color = ElectricCyan) =
    OutlinedTextFieldDefaults.colors(
        focusedContainerColor = DeepNavySurface,
        unfocusedContainerColor = DeepNavySurface,
        disabledContainerColor = DeepNavySurface.copy(alpha = 0.65f),
        focusedBorderColor = focusedBorder,
        unfocusedBorderColor = SubtleBorder,
        disabledBorderColor = SubtleBorder.copy(alpha = 0.5f),
        focusedLabelColor = focusedBorder,
        unfocusedLabelColor = TextSecondary,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
    )

private fun filterDigits(raw: String): String {
    val digits = raw.filter { it.isDigit() }.take(9)
    return if (digits.isEmpty()) "0" else digits.trimStart('0').ifEmpty { "0" }
}
