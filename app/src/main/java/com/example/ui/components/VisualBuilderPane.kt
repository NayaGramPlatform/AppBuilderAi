package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatAlignLeft
import androidx.compose.material.icons.rounded.FormatAlignRight
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.builder.VisualBlock
import com.example.data.builder.VisualBlockType
import com.example.data.builder.VisualBuilderEngine
import com.example.data.model.AppProject
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.PurpleAccent
import java.util.UUID

private val QUICK_SWATCHES = listOf(
    "#FFFFFF", "#F4F7FC", "#DBEAFE", "#0F287A",
    "#1D4ED8", "#0891B2", "#059669", "#7C3AED", "#0F172A"
)

@Composable
fun VisualBuilderPane(
    project: AppProject,
    onBlocksChange: (List<VisualBlock>) -> Unit,
    onSyncToCode: (List<VisualBlock>) -> Unit
) {
    val blocks = remember(project.visualBlocksJson) {
        VisualBuilderEngine.fromJson(project.visualBlocksJson)
    }
    var selectedBlockId by remember(blocks.size) {
        mutableStateOf(blocks.firstOrNull()?.id)
    }
    val selectedBlock = blocks.firstOrNull { it.id == selectedBlockId }

    fun updateBlock(updated: VisualBlock) {
        onBlocksChange(blocks.map { if (it.id == updated.id) updated else it })
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header + Sync CTA
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Visual App Builder", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Build screens with reusable blocks & sync straight to HTML/CSS.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { onSyncToCode(blocks) },
                            enabled = blocks.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = PurpleAccent),
                            modifier = Modifier.height(48.dp).testTag("visual_sync_to_code_button")
                        ) {
                            Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sync Code")
                        }
                    }

                    // Component Palette
                    Text("Tap to Add Component", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(VisualBlockType.entries) { type ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        val added = VisualBuilderEngine.createDefaultBlock(
                                            type = type,
                                            primaryHex = project.themeColorHex,
                                            secondaryHex = project.secondaryColorHex
                                        )
                                        onBlocksChange(blocks + added)
                                        selectedBlockId = added.id
                                    }
                                    .testTag("visual_add_${type.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.Add,
                                        contentDescription = "Add ${type.label}",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        type.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Empty canvas prompt
        if (blocks.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.AutoFixHigh,
                            contentDescription = null,
                            tint = PurpleAccent,
                            modifier = Modifier.size(40.dp)
                        )
                        Text("Your Visual Canvas is empty", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Tap any component above (Navigation, Text, Button, Card, Input, Image, Container) to start assembling your screen.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            // Reorderable Live Preview Blocks
            itemsIndexed(blocks, key = { _, b -> b.id }) { index, block ->
                val isSelected = block.id == selectedBlockId
                val bg = parseHexColor(block.bgColorHex, Color.White)
                val fg = parseHexColor(block.textColorHex, Color(0xFF0F172A))
                val borderCol = parseHexColor(block.borderColorHex, Color(0xFFCBD5E1))
                val align = when (block.alignment) {
                    "center" -> TextAlign.Center
                    "right" -> TextAlign.End
                    else -> TextAlign.Start
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) PurpleAccent else MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(16.dp)
                        )
                        .background(MaterialTheme.colorScheme.surface)
                        .clickable { selectedBlockId = block.id }
                        .padding(10.dp)
                ) {
                    // Block Toolbar (Reorder, Duplicate, Delete)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (isSelected) PurpleAccent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                "${index + 1}. ${block.type.badge}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) PurpleAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        IconButton(
                            onClick = { onBlocksChange(VisualBuilderEngine.moveBlock(blocks, index, index - 1)) },
                            enabled = index > 0
                        ) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move block up", modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = { onBlocksChange(VisualBuilderEngine.moveBlock(blocks, index, index + 1)) },
                            enabled = index < blocks.lastIndex
                        ) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move block down", modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = {
                                val copy = block.copy(id = UUID.randomUUID().toString().take(8))
                                val next = blocks.toMutableList().apply { add(index + 1, copy) }
                                onBlocksChange(next)
                                selectedBlockId = copy.id
                            }
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate block", modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = {
                                val next = blocks.filterNot { it.id == block.id }
                                onBlocksChange(next)
                                if (selectedBlockId == block.id) selectedBlockId = next.firstOrNull()?.id
                            }
                        ) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = "Delete block",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Live Styled Preview
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(block.elevationPx.coerceAtMost(12).dp, RoundedCornerShape(block.radiusPx.dp))
                            .clip(RoundedCornerShape(block.radiusPx.dp))
                            .background(bg)
                            .then(
                                if (block.borderWidthPx > 0) {
                                    Modifier.border(block.borderWidthPx.dp, borderCol, RoundedCornerShape(block.radiusPx.dp))
                                } else Modifier
                            )
                            .padding(block.paddingPx.coerceIn(6, 28).dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = block.text.ifBlank { block.type.label },
                                color = fg,
                                fontSize = block.fontSizeSp.coerceIn(11, 28).sp,
                                fontWeight = if (block.type in setOf(VisualBlockType.NAVBAR, VisualBlockType.BUTTON, VisualBlockType.CARD)) FontWeight.Bold else FontWeight.Medium,
                                textAlign = align,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (block.subText.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = block.subText,
                                    color = fg.copy(alpha = 0.78f),
                                    fontSize = 12.sp,
                                    textAlign = align,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }

        // Properties Panel for Selected Block
        if (selectedBlock != null) {
            item {
                BlockPropertiesPanel(
                    block = selectedBlock,
                    onChange = ::updateBlock
                )
            }
        }
    }
}

@Composable
private fun BlockPropertiesPanel(
    block: VisualBlock,
    onChange: (VisualBlock) -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Properties: ${block.type.label}",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                Surface(shape = RoundedCornerShape(999.dp), color = EmeraldBright.copy(alpha = 0.16f)) {
                    Text(
                        "Live",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldBright,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            OutlinedTextField(
                value = block.text,
                onValueChange = { onChange(block.copy(text = it.take(120))) },
                label = { Text(if (block.type == VisualBlockType.INPUT) "Placeholder" else "Primary Text") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("visual_prop_text")
            )
            if (block.type != VisualBlockType.BUTTON) {
                OutlinedTextField(
                    value = block.subText,
                    onValueChange = { onChange(block.copy(subText = it.take(240))) },
                    label = { Text(if (block.type == VisualBlockType.NAVBAR) "Links text" else "Subtitle / Description") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (block.type == VisualBlockType.IMAGE) {
                OutlinedTextField(
                    value = block.imageUrl,
                    onValueChange = { onChange(block.copy(imageUrl = it.take(300))) },
                    label = { Text("Image Path (assets/... or https://...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Text("Background Color", style = MaterialTheme.typography.labelMedium)
            ColorSwatchRow(selected = block.bgColorHex, onPick = { onChange(block.copy(bgColorHex = it)) })

            Text("Text Color", style = MaterialTheme.typography.labelMedium)
            ColorSwatchRow(selected = block.textColorHex, onPick = { onChange(block.copy(textColorHex = it)) })

            Text("Alignment", style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = block.alignment == "left",
                    onClick = { onChange(block.copy(alignment = "left")) },
                    leadingIcon = { Icon(Icons.Rounded.FormatAlignLeft, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Left") }
                )
                FilterChip(
                    selected = block.alignment == "center",
                    onClick = { onChange(block.copy(alignment = "center")) },
                    leadingIcon = { Icon(Icons.Rounded.FormatAlignCenter, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Center") }
                )
                FilterChip(
                    selected = block.alignment == "right",
                    onClick = { onChange(block.copy(alignment = "right")) },
                    leadingIcon = { Icon(Icons.Rounded.FormatAlignRight, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Right") }
                )
            }

            LabeledSlider("Font Size", "${block.fontSizeSp}px", block.fontSizeSp.toFloat(), 10f..40f) {
                onChange(block.copy(fontSizeSp = it.toInt()))
            }
            LabeledSlider("Corner Radius", "${block.radiusPx}px", block.radiusPx.toFloat(), 0f..36f) {
                onChange(block.copy(radiusPx = it.toInt()))
            }
            LabeledSlider("Padding", "${block.paddingPx}px", block.paddingPx.toFloat(), 0f..36f) {
                onChange(block.copy(paddingPx = it.toInt()))
            }
            LabeledSlider("Border Width", "${block.borderWidthPx}px", block.borderWidthPx.toFloat(), 0f..6f) {
                onChange(block.copy(borderWidthPx = it.toInt()))
            }
            LabeledSlider("Shadow Elevation", "${block.elevationPx}px", block.elevationPx.toFloat(), 0f..20f) {
                onChange(block.copy(elevationPx = it.toInt()))
            }
        }
    }
}

@Composable
private fun ColorSwatchRow(selected: String, onPick: (String) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(QUICK_SWATCHES) { hex ->
            val isSel = hex.equals(selected, ignoreCase = true)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .border(
                        width = if (isSel) 3.dp else 1.dp,
                        color = if (isSel) PurpleAccent else MaterialTheme.colorScheme.outline,
                        shape = CircleShape
                    )
                    .padding(4.dp)
                    .clip(CircleShape)
                    .background(parseHexColor(hex))
                    .clickable { onPick(hex) }
            )
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(valueText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        }
        Slider(value = value, onValueChange = onValueChange, valueRange = range)
    }
}
