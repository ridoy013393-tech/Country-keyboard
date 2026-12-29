package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ClipboardItem
import com.example.data.TextShortcut
import com.example.data.UserWord
import com.example.engine.StylishTextEngine

@Composable
fun ToolsScreen(
    clipboardItems: List<ClipboardItem>,
    shortcuts: List<TextShortcut>,
    userWords: List<UserWord>,
    onAddClip: (String) -> Unit,
    onTogglePinClip: (ClipboardItem) -> Unit,
    onDeleteClip: (Long) -> Unit,
    onClearUnpinnedClips: () -> Unit,
    onAddShortcut: (String, String) -> Unit,
    onDeleteShortcut: (Long) -> Unit,
    onAddUserWord: (String, String) -> Unit,
    onDeleteUserWord: (Long) -> Unit,
    onClearUserWords: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedSection by remember { mutableIntStateOf(0) }
    val sections = listOf("ক্লিপবোর্ড", "ফন্ট স্টাইল", "শর্টকাট", "অভিধান")

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(sections.indices.toList()) { idx ->
                    FilterChip(
                        selected = selectedSection == idx,
                        onClick = { selectedSection = idx },
                        label = { Text(sections[idx], maxLines = 1) },
                        modifier = Modifier.testTag("tools_tab_$idx")
                    )
                }
            }
        }

        when (selectedSection) {
            0 -> {
                item {
                    var clipDraft by remember { mutableStateOf("") }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = clipDraft,
                            onValueChange = { clipDraft = it },
                            placeholder = { Text("নতুন ক্লিপ…") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("clip_input")
                        )
                        Button(
                            onClick = {
                                if (clipDraft.isNotBlank()) {
                                    onAddClip(clipDraft)
                                    clipDraft = ""
                                }
                            },
                            modifier = Modifier.height(52.dp).testTag("add_clip_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add clip")
                        }
                    }
                }
                if (clipboardItems.isNotEmpty()) {
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            OutlinedButton(onClick = onClearUnpinnedClips, modifier = Modifier.height(40.dp)) {
                                Text("আনপিন মুছুন", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
                items(clipboardItems, key = { it.id }) { item ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (item.isPinned) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                            else MaterialTheme.colorScheme.outline
                        )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(item.content, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onTogglePinClip(item) }) {
                                Icon(
                                    Icons.Rounded.PushPin,
                                    contentDescription = "Pin",
                                    tint = if (item.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDeleteClip(item.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete")
                            }
                        }
                    }
                }
            }

            1 -> {
                item {
                    var draft by remember { mutableStateOf("") }
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text("যেকোনো নাম বা টেক্সট লিখুন…") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("stylish_input")
                    )
                    val results = remember(draft) { StylishTextEngine.generate(draft) }
                    Column(
                        modifier = Modifier.padding(top = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        results.forEach { r ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(r.name, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        Text(r.text, style = MaterialTheme.typography.titleMedium)
                                    }
                                    IconButton(onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("Styled Text", r.text))
                                        onShowMessage("কপি হয়েছে!")
                                    }) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                item {
                    var trigger by remember { mutableStateOf("") }
                    var expansion by remember { mutableStateOf("") }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = trigger,
                                onValueChange = { trigger = it },
                                placeholder = { Text("শর্টকাট (যেমন: salam)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("shortcut_trigger_input")
                            )
                            OutlinedTextField(
                                value = expansion,
                                onValueChange = { expansion = it },
                                placeholder = { Text("পূর্ণ লেখা") },
                                modifier = Modifier.fillMaxWidth().testTag("shortcut_expansion_input"),
                                maxLines = 2
                            )
                            Button(
                                onClick = {
                                    if (trigger.isNotBlank() && expansion.isNotBlank()) {
                                        onAddShortcut(trigger, expansion)
                                        trigger = ""
                                        expansion = ""
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_shortcut_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("সংরক্ষণ করুন")
                            }
                        }
                    }
                }
                items(shortcuts, key = { it.id }) { s ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(s.trigger, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                                Text(s.expansion, style = MaterialTheme.typography.bodyMedium)
                            }
                            IconButton(onClick = { onDeleteShortcut(s.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete")
                            }
                        }
                    }
                }
            }

            3 -> {
                item {
                    var wordInput by remember { mutableStateOf("") }
                    var isBn by remember { mutableStateOf(true) }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = wordInput,
                                onValueChange = { wordInput = it },
                                placeholder = { Text("নতুন শব্দ…") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("user_word_input")
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                FilterChip(selected = isBn, onClick = { isBn = true }, label = { Text("বাংলা") })
                                FilterChip(selected = !isBn, onClick = { isBn = false }, label = { Text("EN") })
                                Button(
                                    onClick = {
                                        if (wordInput.isNotBlank()) {
                                            onAddUserWord(wordInput, if (isBn) "bn" else "en")
                                            wordInput = ""
                                        }
                                    },
                                    modifier = Modifier.weight(1f).height(44.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) { Text("যোগ করুন") }
                            }
                        }
                    }
                }
                if (userWords.isNotEmpty()) {
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            OutlinedButton(onClick = onClearUserWords, modifier = Modifier.height(40.dp)) {
                                Text("সব মুছুন", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
                items(userWords, key = { it.id }) { uw ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(uw.word, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Text(
                                "${uw.frequency}×",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            IconButton(onClick = { onDeleteUserWord(uw.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete")
                            }
                        }
                    }
                }
            }
        }
    }
}
