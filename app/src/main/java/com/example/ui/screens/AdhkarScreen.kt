package com.example.ui.screens

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.localization.LocalAppLanguage
import com.example.localization.LocalAppStrings
import com.example.model.AppLanguage
import com.example.model.DhikrCategory
import com.example.model.DhikrItem
import com.example.model.DhikrSubcategory
import com.example.ui.components.YaqeenSectionCard
import com.example.ui.components.YaqeenSwitchRow
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalYaqeenColors

@Composable
fun AdhkarScreen(
    categories: List<DhikrCategory>,
    subcategories: List<DhikrSubcategory>,
    items: List<DhikrItem>,
    counts: Map<String, Int>,
    isOwner: Boolean,
    onNavigateHome: () -> Unit,
    onIncrementCount: (DhikrItem) -> Unit,
    onResetCount: (DhikrItem) -> Unit,
    onSaveCategory: (DhikrCategory) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onSaveSubcategory: (DhikrSubcategory) -> Unit,
    onDeleteSubcategory: (String) -> Unit,
    onSaveDhikr: (DhikrItem) -> Unit,
    onDeleteDhikr: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val yaqeenColors = LocalYaqeenColors.current
    val view = LocalView.current

    var selectedCategoryId by remember { mutableStateOf<String?>(null) }
    var selectedSubcategoryId by remember { mutableStateOf<String?>(null) }

    var showCategoryDialog by remember { mutableStateOf<DhikrCategory?>(null) }
    var creatingCategory by remember { mutableStateOf(false) }

    var showSubcategoryDialog by remember { mutableStateOf<DhikrSubcategory?>(null) }
    var creatingSubcategory by remember { mutableStateOf(false) }

    var showDhikrDialog by remember { mutableStateOf<DhikrItem?>(null) }
    var creatingDhikr by remember { mutableStateOf(false) }

    val selectedCategory = categories.firstOrNull { it.id == selectedCategoryId }
    val selectedSubcategory = subcategories.firstOrNull { it.id == selectedSubcategoryId }

    if (selectedSubcategory != null) {
        BackHandler { selectedSubcategoryId = null }
    } else if (selectedCategory != null) {
        BackHandler { selectedCategoryId = null }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when {
            selectedCategory == null -> {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxSize()
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isOwner) {
                        item {
                            Button(
                                onClick = { creatingCategory = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("owner_add_dhikr_category")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(strings.addCategory)
                            }
                        }
                    }

                    items(categories.filter { it.visible || isOwner }, key = { it.id }) { cat ->
                        YaqeenSectionCard(
                            onClick = { selectedCategoryId = cat.id },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dhikr_cat_${cat.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(42.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_tasbih),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }

                                Spacer(Modifier.width(12.dp))

                                Text(
                                    text = cat.localizedTitle(lang),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )

                                if (isOwner) {
                                    IconButton(onClick = { showCategoryDialog = cat }) {
                                        Icon(
                                            Icons.Rounded.Edit,
                                            contentDescription = strings.editAction,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(onClick = { onDeleteCategory(cat.id) }) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = strings.deleteAction,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            selectedSubcategory == null -> {
                val subList = subcategories.filter {
                    it.categoryId == selectedCategory.id && (it.visible || isOwner)
                }

                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxSize()
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isOwner) {
                        item {
                            Button(
                                onClick = { creatingSubcategory = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("owner_add_dhikr_subcategory")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(strings.addSubcategory)
                            }
                        }
                    }

                    if (subList.isEmpty()) {
                        item {
                            Text(
                                text = strings.noSubcategoriesYet,
                                style = MaterialTheme.typography.bodyMedium,
                                color = yaqeenColors.secondaryText,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }

                    items(subList, key = { it.id }) { sub ->
                        YaqeenSectionCard(
                            onClick = { selectedSubcategoryId = sub.id },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dhikr_sub_${sub.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = sub.localizedTitle(lang),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )

                                if (isOwner) {
                                    IconButton(onClick = { showSubcategoryDialog = sub }) {
                                        Icon(
                                            Icons.Rounded.Edit,
                                            contentDescription = strings.editAction,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(onClick = { onDeleteSubcategory(sub.id) }) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = strings.deleteAction,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                val dhikrList = items.filter { it.subcategoryId == selectedSubcategory.id }

                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxSize()
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (isOwner) {
                        item {
                            Button(
                                onClick = { creatingDhikr = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("owner_add_dhikr_item")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(strings.addDhikr)
                            }
                        }
                    }

                    if (dhikrList.isEmpty()) {
                        item {
                            Text(
                                text = strings.noDhikrYet,
                                style = MaterialTheme.typography.bodyMedium,
                                color = yaqeenColors.secondaryText,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }

                    items(dhikrList, key = { it.id }) { dhikr ->
                        val currentCount = counts[dhikr.id] ?: 0
                        val target = dhikr.targetCount.toInt().coerceAtLeast(1)
                        val isDone = dhikr.hasCounter && currentCount >= target

                        YaqeenSectionCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dhikr_card_${dhikr.id}")
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = dhikr.arabicText,
                                        fontFamily = AmiriFontFamily,
                                        fontSize = 20.sp,
                                        lineHeight = 34.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )

                                    if (isOwner) {
                                        Row {
                                            IconButton(onClick = { showDhikrDialog = dhikr }) {
                                                Icon(
                                                    Icons.Rounded.Edit,
                                                    contentDescription = strings.editAction,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            IconButton(onClick = { onDeleteDhikr(dhikr.id) }) {
                                                Icon(
                                                    Icons.Rounded.Delete,
                                                    contentDescription = strings.deleteAction,
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                val trans = dhikr.localizedTranslation(lang)
                                if (lang != AppLanguage.AR && trans.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = trans,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = yaqeenColors.secondaryText
                                    )
                                }

                                if (dhikr.reference.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = dhikr.reference,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = yaqeenColors.gold,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                if (dhikr.hasCounter) {
                                    HorizontalDivider(
                                        color = yaqeenColors.border,
                                        modifier = Modifier.padding(vertical = 12.dp)
                                    )

                                    LinearProgressIndicator(
                                        progress = {
                                            (currentCount.toFloat() / target.toFloat()).coerceIn(0f, 1f)
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp),
                                        color = if (isDone) yaqeenColors.gold else MaterialTheme.colorScheme.primary,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                                    )

                                    Spacer(Modifier.height(10.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                                onIncrementCount(dhikr)
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (isDone) {
                                                    yaqeenColors.gold
                                                } else {
                                                    MaterialTheme.colorScheme.primary
                                                }
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("dhikr_count_btn_${dhikr.id}")
                                        ) {
                                            if (isDone) {
                                                Icon(
                                                    Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text("${strings.completedLabel} ($currentCount / $target)")
                                            } else {
                                                Text("${strings.tapToCount}  •  $currentCount / $target")
                                            }
                                        }

                                        OutlinedButton(
                                            onClick = { onResetCount(dhikr) },
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, yaqeenColors.border),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("dhikr_reset_btn_${dhikr.id}")
                                        ) {
                                            Icon(
                                                Icons.Rounded.Refresh,
                                                contentDescription = strings.resetCounter,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(strings.resetCounter)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Category Dialog (Owner)
    val catTarget = showCategoryDialog ?: if (creatingCategory) DhikrCategory() else null

    if (catTarget != null) {
        var titleAr by remember(catTarget) { mutableStateOf(catTarget.titleAr) }
        var titleEn by remember(catTarget) { mutableStateOf(catTarget.titleEn) }

        AlertDialog(
            onDismissRequest = {
                showCategoryDialog = null
                creatingCategory = false
            },
            title = { Text(strings.addCategory) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = titleAr,
                        onValueChange = { titleAr = it },
                        label = { Text(strings.titleArLabel) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = titleEn,
                        onValueChange = { titleEn = it },
                        label = { Text(strings.titleEnLabel) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = titleAr.isNotBlank(),
                    onClick = {
                        onSaveCategory(
                            catTarget.copy(
                                titleAr = titleAr,
                                titleEn = titleEn,
                                sortOrder = if (catTarget.id.isBlank()) {
                                    (categories.size + 1).toLong()
                                } else {
                                    catTarget.sortOrder
                                }
                            )
                        )
                        showCategoryDialog = null
                        creatingCategory = false
                    }
                ) {
                    Text(strings.saveChanges)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showCategoryDialog = null
                        creatingCategory = false
                    }
                ) {
                    Text(strings.cancelAction)
                }
            }
        )
    }

    // Subcategory Dialog (Owner)
    val subTarget = showSubcategoryDialog ?: if (
        creatingSubcategory && selectedCategory != null
    ) {
        DhikrSubcategory(categoryId = selectedCategory.id)
    } else {
        null
    }

    if (subTarget != null) {
        var titleAr by remember(subTarget) { mutableStateOf(subTarget.titleAr) }
        var titleEn by remember(subTarget) { mutableStateOf(subTarget.titleEn) }

        AlertDialog(
            onDismissRequest = {
                showSubcategoryDialog = null
                creatingSubcategory = false
            },
            title = { Text(strings.addSubcategory) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = titleAr,
                        onValueChange = { titleAr = it },
                        label = { Text(strings.titleArLabel) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = titleEn,
                        onValueChange = { titleEn = it },
                        label = { Text(strings.titleEnLabel) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = titleAr.isNotBlank(),
                    onClick = {
                        onSaveSubcategory(
                            subTarget.copy(
                                titleAr = titleAr,
                                titleEn = titleEn,
                                sortOrder = if (subTarget.id.isBlank()) {
                                    (subcategories.size + 1).toLong()
                                } else {
                                    subTarget.sortOrder
                                }
                            )
                        )
                        showSubcategoryDialog = null
                        creatingSubcategory = false
                    }
                ) {
                    Text(strings.saveChanges)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showSubcategoryDialog = null
                        creatingSubcategory = false
                    }
                ) {
                    Text(strings.cancelAction)
                }
            }
        )
    }

    // Add / Edit Dhikr Dialog
    val dhikrTarget = showDhikrDialog ?: if (
        creatingDhikr && selectedCategory != null && selectedSubcategory != null
    ) {
        DhikrItem(
            categoryId = selectedCategory.id,
            subcategoryId = selectedSubcategory.id,
            hasCounter = false,
            targetCount = 33L
        )
    } else {
        null
    }

    if (dhikrTarget != null) {
        var arabicText by remember(dhikrTarget) { mutableStateOf(dhikrTarget.arabicText) }
        var translationEn by remember(dhikrTarget) { mutableStateOf(dhikrTarget.translationEn) }
        var reference by remember(dhikrTarget) { mutableStateOf(dhikrTarget.reference) }
        var hasCounter by remember(dhikrTarget) { mutableStateOf(dhikrTarget.hasCounter) }

        var targetCountText by remember(dhikrTarget) {
            mutableStateOf(
                if (dhikrTarget.targetCount > 0) {
                    dhikrTarget.targetCount.toString()
                } else {
                    "33"
                }
            )
        }

        AlertDialog(
            onDismissRequest = {
                showDhikrDialog = null
                creatingDhikr = false
            },
            title = { Text(strings.addDhikr) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = arabicText,
                        onValueChange = { arabicText = it },
                        label = { Text(strings.dhikrTextLabel) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dhikr_form_text")
                    )

                    OutlinedTextField(
                        value = translationEn,
                        onValueChange = { translationEn = it },
                        label = { Text(strings.titleEnLabel) },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = reference,
                        onValueChange = { reference = it },
                        label = { Text(strings.bodyArLabel) },
                        modifier = Modifier.fillMaxWidth()
                    )

                    YaqeenSwitchRow(
                        title = strings.enableCounterLabel,
                        checked = hasCounter,
                        onCheckedChange = { hasCounter = it },
                        testTag = "dhikr_form_counter_switch"
                    )

                    AnimatedVisibility(visible = hasCounter) {
                        OutlinedTextField(
                            value = targetCountText,
                            onValueChange = { value ->
                                targetCountText = value.filter { it.isDigit() }
                            },
                            label = { Text(strings.repeatCountLabel) },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number
                            ),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dhikr_form_repeat_count")
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = arabicText.isNotBlank(),
                    onClick = {
                        val parsedCount = if (hasCounter) {
                            (targetCountText.toLongOrNull() ?: 1L).coerceIn(1L, 10000L)
                        } else {
                            0L
                        }

                        onSaveDhikr(
                            dhikrTarget.copy(
                                arabicText = arabicText,
                                translationEn = translationEn,
                                reference = reference,
                                hasCounter = hasCounter,
                                targetCount = parsedCount,
                                sortOrder = if (dhikrTarget.id.isBlank()) {
                                    (items.size + 1).toLong()
                                } else {
                                    dhikrTarget.sortOrder
                                }
                            )
                        )

                        showDhikrDialog = null
                        creatingDhikr = false
                    }
                ) {
                    Text(strings.saveChanges)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDhikrDialog = null
                        creatingDhikr = false
                    }
                ) {
                    Text(strings.cancelAction)
                }
            }
        )
    }
}
