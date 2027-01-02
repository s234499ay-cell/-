package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Foundation
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.localization.LocalAppLanguage
import com.example.localization.LocalAppStrings
import com.example.model.PrayerRuling
import com.example.model.PrayerRulingCategory
import com.example.model.SunnahFilter
import com.example.ui.components.YaqeenDropdown
import com.example.ui.components.YaqeenSectionCard
import com.example.ui.theme.LocalYaqeenColors

@Composable
fun PrayerRulingsScreen(
    rulings: List<PrayerRuling>,
    isOwner: Boolean,
    onNavigateHome: () -> Unit,
    onSaveRuling: (PrayerRuling) -> Unit,
    onDeleteRuling: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val yaqeenColors = LocalYaqeenColors.current

    var selectedCategory by remember { mutableStateOf<PrayerRulingCategory?>(null) }
    var sunnahFilter by remember { mutableStateOf(SunnahFilter.ALL) }
    var editingRuling by remember { mutableStateOf<PrayerRuling?>(null) }
    var creatingRuling by remember { mutableStateOf(false) }

    if (selectedCategory != null) {
        BackHandler { selectedCategory = null }
    }

    fun categoryLabel(cat: PrayerRulingCategory): String = when (cat) {
        PrayerRulingCategory.CONDITIONS -> strings.prayerConditions
        PrayerRulingCategory.PILLARS -> strings.prayerPillars
        PrayerRulingCategory.OBLIGATIONS -> strings.prayerObligations
        PrayerRulingCategory.SUNNAH -> strings.prayerSunnah
    }

    fun categoryIcon(cat: PrayerRulingCategory): ImageVector = when (cat) {
        PrayerRulingCategory.CONDITIONS -> Icons.Rounded.CheckCircleOutline
        PrayerRulingCategory.PILLARS -> Icons.Rounded.Foundation
        PrayerRulingCategory.OBLIGATIONS -> Icons.Rounded.TaskAlt
        PrayerRulingCategory.SUNNAH -> Icons.AutoMirrored.Rounded.MenuBook
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val activeCategory = selectedCategory

        if (activeCategory == null) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(PrayerRulingCategory.entries, key = { it.key }) { cat ->
                    val count = when (cat) {
                        PrayerRulingCategory.SUNNAH -> rulings.count {
                            it.category == "sunnah_sayings" || it.category == "sunnah_actions"
                        }
                        else -> rulings.count { it.category == cat.key }
                    }

                    YaqeenSectionCard(
                        onClick = { selectedCategory = cat },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("prayer_cat_${cat.key}")
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = categoryIcon(cat),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            Spacer(Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = categoryLabel(cat),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "$count",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = yaqeenColors.secondaryText
                                )
                            }
                        }
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = yaqeenColors.goldContainer.copy(alpha = 0.6f),
                        border = BorderStroke(
                            1.dp,
                            yaqeenColors.gold.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = yaqeenColors.gold,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = strings.prayerNullifiersPending,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        } else {
            val categoryRulings = remember(
                rulings,
                activeCategory,
                sunnahFilter,
                isOwner
            ) {
                val visibleList = rulings.filter { it.visible || isOwner }

                when (activeCategory) {
                    PrayerRulingCategory.SUNNAH -> when (sunnahFilter) {
                        SunnahFilter.SAYINGS ->
                            visibleList.filter { it.category == "sunnah_sayings" }

                        SunnahFilter.ACTIONS ->
                            visibleList.filter { it.category == "sunnah_actions" }

                        SunnahFilter.ALL ->
                            visibleList.filter {
                                it.category == "sunnah_sayings" ||
                                    it.category == "sunnah_actions"
                            }
                    }

                    else -> visibleList.filter {
                        it.category == activeCategory.key
                    }
                }.sortedBy { it.sortOrder }
            }

            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (activeCategory == PrayerRulingCategory.SUNNAH) {
                    item {
                        YaqeenDropdown(
                            selectedItem = sunnahFilter,
                            items = listOf(
                                SunnahFilter.SAYINGS,
                                SunnahFilter.ACTIONS,
                                SunnahFilter.ALL
                            ),
                            itemLabel = { filter ->
                                when (filter) {
                                    SunnahFilter.SAYINGS -> strings.sunnahSayings
                                    SunnahFilter.ACTIONS -> strings.sunnahActions
                                    SunnahFilter.ALL -> strings.sunnahAll
                                }
                            },
                            onItemSelected = { sunnahFilter = it },
                            testTag = "sunnah_filter_dropdown"
                        )
                    }
                }

                if (isOwner) {
                    item {
                        Button(
                            onClick = { creatingRuling = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("owner_add_prayer_ruling")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(strings.addRuling)
                        }
                    }
                }

                items(categoryRulings, key = { it.id }) { ruling ->
                    YaqeenSectionCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = ruling.localizedTitle(lang),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )

                                if (isOwner) {
                                    Row {
                                        IconButton(
                                            onClick = {
                                                onSaveRuling(
                                                    ruling.copy(
                                                        sortOrder = (ruling.sortOrder - 1).coerceAtLeast(0L)
                                                    )
                                                )
                                            }
                                        ) {
                                            Icon(
                                                Icons.Rounded.ArrowUpward,
                                                contentDescription = strings.moveUp,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }

                                        IconButton(
                                            onClick = {
                                                onSaveRuling(
                                                    ruling.copy(sortOrder = ruling.sortOrder + 1)
                                                )
                                            }
                                        ) {
                                            Icon(
                                                Icons.Rounded.ArrowDownward,
                                                contentDescription = strings.moveDown,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }

                                        IconButton(onClick = { editingRuling = ruling }) {
                                            Icon(
                                                Icons.Rounded.Edit,
                                                contentDescription = strings.editAction,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }

                                        IconButton(onClick = { onDeleteRuling(ruling.id) }) {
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

                            Spacer(Modifier.height(6.dp))

                            Text(
                                text = ruling.localizedBody(lang),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            if (ruling.evidence.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = ruling.evidence,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = yaqeenColors.gold,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val dialogTarget = editingRuling ?: if (creatingRuling && selectedCategory != null) {
        val defaultCatKey = when (selectedCategory!!) {
            PrayerRulingCategory.SUNNAH ->
                if (sunnahFilter == SunnahFilter.ACTIONS) "sunnah_actions" else "sunnah_sayings"
            else -> selectedCategory!!.key
        }

        PrayerRuling(
            category = defaultCatKey,
            sortOrder = (rulings.size + 1).toLong()
        )
    } else {
        null
    }

    if (dialogTarget != null) {
        var titleAr by remember(dialogTarget) { mutableStateOf(dialogTarget.titleAr) }
        var titleEn by remember(dialogTarget) { mutableStateOf(dialogTarget.titleEn) }
        var bodyAr by remember(dialogTarget) { mutableStateOf(dialogTarget.bodyAr) }
        var bodyEn by remember(dialogTarget) { mutableStateOf(dialogTarget.bodyEn) }
        var evidence by remember(dialogTarget) { mutableStateOf(dialogTarget.evidence) }
        var sunnahSubType by remember(dialogTarget) { mutableStateOf(dialogTarget.category) }

        AlertDialog(
            onDismissRequest = {
                editingRuling = null
                creatingRuling = false
            },
            title = { Text(strings.addRuling) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (selectedCategory == PrayerRulingCategory.SUNNAH) {
                        YaqeenDropdown(
                            selectedItem = sunnahSubType,
                            items = listOf("sunnah_sayings", "sunnah_actions"),
                            itemLabel = {
                                if (it == "sunnah_sayings") strings.sunnahSayings
                                else strings.sunnahActions
                            },
                            onItemSelected = { sunnahSubType = it }
                        )
                    }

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
                    OutlinedTextField(
                        value = bodyAr,
                        onValueChange = { bodyAr = it },
                        label = { Text(strings.bodyArLabel) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bodyEn,
                        onValueChange = { bodyEn = it },
                        label = { Text(strings.bodyEnLabel) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = evidence,
                        onValueChange = { evidence = it },
                        label = { Text(com.example.localization.tr("الدليل / Evidence")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = titleAr.isNotBlank() && bodyAr.isNotBlank(),
                    onClick = {
                        onSaveRuling(
                            dialogTarget.copy(
                                category = if (selectedCategory == PrayerRulingCategory.SUNNAH) {
                                    sunnahSubType
                                } else {
                                    dialogTarget.category
                                },
                                titleAr = titleAr,
                                titleEn = titleEn,
                                bodyAr = bodyAr,
                                bodyEn = bodyEn,
                                evidence = evidence
                            )
                        )
                        editingRuling = null
                        creatingRuling = false
                    }
                ) {
                    Text(strings.saveChanges)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        editingRuling = null
                        creatingRuling = false
                    }
                ) {
                    Text(strings.cancelAction)
                }
            }
        )
    }
}
