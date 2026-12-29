package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.EmojiMixItem
import com.example.engine.EmojiCatalog
import com.example.engine.EmojiMixEngine
import com.example.engine.EmojiMixStyle

@Composable
fun EmojiMixScreen(
    savedMixes: List<EmojiMixItem>,
    onSaveMix: (String, String, String) -> Unit,
    onDeleteMix: (Long) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val accentInt = MaterialTheme.colorScheme.primary.toArgb()

    var emojiA by remember { mutableStateOf("😍") }
    var emojiB by remember { mutableStateOf("🔥") }
    var style by remember { mutableStateOf(EmojiMixStyle.HALF_SPLIT) }
    var activeSlot by remember { mutableIntStateOf(0) }
    var selectedCategoryIdx by remember { mutableIntStateOf(0) }

    val mixBitmap = remember(emojiA, emojiB, style, accentInt) {
        EmojiMixEngine.renderMixBitmap(emojiA, emojiB, style, accentInt, 384).asImageBitmap()
    }

    val emojiCategories = remember {
        EmojiCatalog.categories.filter { it.id != "kaomoji" }
    }
    val currentEmojis = emojiCategories.getOrElse(selectedCategoryIdx) { emojiCategories.first() }.items

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Live Fusion Studio Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header row: Emoji A + Emoji B -> Fused Preview
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        SlotPill(emoji = emojiA, selected = activeSlot == 0, onClick = { activeSlot = 0 })
                        Text(
                            text = "+",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        SlotPill(emoji = emojiB, selected = activeSlot == 1, onClick = { activeSlot = 1 })
                        Text(
                            text = "=",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), RoundedCornerShape(22.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = mixBitmap,
                                contentDescription = "Fused emoji",
                                modifier = Modifier.size(84.dp)
                            )
                        }
                    }

                    // Fusion Styles
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(EmojiMixStyle.entries) { s ->
                            FilterChip(
                                selected = style == s,
                                onClick = { style = s },
                                label = { Text(s.label, maxLines = 1) },
                                modifier = Modifier.testTag("mix_style_${s.id}")
                            )
                        }
                    }

                    // Clean Action Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = {
                                val pool = EmojiCatalog.mixerPool
                                emojiA = pool.random()
                                emojiB = pool.random()
                                style = EmojiMixStyle.entries.random()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .testTag("mix_random_button")
                        ) {
                            Icon(Icons.Rounded.Casino, contentDescription = "Random", tint = MaterialTheme.colorScheme.primary)
                        }

                        IconButton(
                            onClick = {
                                val pair = EmojiMixEngine.toPairText(emojiA, emojiB)
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("Emoji Mix", pair))
                                onShowMessage("কপি হয়েছে: $pair")
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .testTag("mix_copy_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = MaterialTheme.colorScheme.onSurface)
                        }

                        OutlinedButton(
                            onClick = { onSaveMix(emojiA, emojiB, style.id) },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("mix_save_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("সেভ", maxLines = 1)
                        }

                        Button(
                            onClick = {
                                val ok = EmojiMixEngine.shareMixSticker(context, emojiA, emojiB, style, accentInt)
                                if (!ok) onShowMessage("শেয়ার করা যায়নি, আবার চেষ্টা করুন")
                            },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("mix_share_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("শেয়ার", maxLines = 1)
                        }
                    }
                }
            }
        }

        // Saved Mixes horizontal shelf
        if (savedMixes.isNotEmpty()) {
            item {
                Text(
                    text = "আমার মিক্স (${savedMixes.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(savedMixes, key = { it.id }) { mix ->
                        val mixStyle = EmojiMixStyle.fromId(mix.styleId)
                        val thumb = remember(mix.id, accentInt) {
                            EmojiMixEngine.renderMixBitmap(mix.emojiA, mix.emojiB, mixStyle, accentInt, 160).asImageBitmap()
                        }
                        Box(
                            modifier = Modifier
                                .size(74.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                                .clickable {
                                    emojiA = mix.emojiA
                                    emojiB = mix.emojiB
                                    style = mixStyle
                                }
                        ) {
                            Image(
                                bitmap = thumb,
                                contentDescription = "${mix.emojiA}${mix.emojiB}",
                                modifier = Modifier.size(62.dp).align(Alignment.Center)
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(3.dp)
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xBB000000))
                                    .clickable { onDeleteMix(mix.id) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Delete mix",
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Category pills
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(emojiCategories.indices.toList()) { idx ->
                    val cat = emojiCategories[idx]
                    FilterChip(
                        selected = selectedCategoryIdx == idx,
                        onClick = { selectedCategoryIdx = idx },
                        label = { Text("${cat.icon} ${cat.label}", maxLines = 1) }
                    )
                }
            }
        }

        // Dense crisp Emoji grid (7 per row)
        val rows = currentEmojis.chunked(7)
        items(rows) { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                row.forEach { emoji ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                if (activeSlot == 0) {
                                    emojiA = emoji
                                    activeSlot = 1
                                } else {
                                    emojiB = emoji
                                    activeSlot = 0
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = emoji, fontSize = 26.sp)
                    }
                }
                repeat(7 - row.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SlotPill(emoji: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceContainerHigh
            )
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(text = emoji, fontSize = 28.sp, fontWeight = FontWeight.Normal)
    }
}
