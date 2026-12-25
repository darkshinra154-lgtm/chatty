package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.UiStrings
import com.example.data.local.StickerEntity
import com.example.data.local.UserPrefs
import com.example.ui.components.EmptyStatePanel

@Composable
fun ExpressionStudioScreen(
    strings: UiStrings,
    prefs: UserPrefs,
    stickers: List<StickerEntity>,
    onBack: () -> Unit,
    onAddCustomSticker: (packName: String, emoji: String, caption: String, bgColorHex: String) -> Unit,
    onToggleFavorite: (StickerEntity) -> Unit,
    onDeleteSticker: (String) -> Unit,
    onSaveAvatar: (style: String, bgHex: String) -> Unit,
    onShowToast: (String) -> Unit,
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0=Stickers, 1=Creator, 2=Avatar, 3=GIFs
    var selectedPack by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }

    var newEmoji by remember { mutableStateOf("😎") }
    var newCaption by remember { mutableStateOf("") }
    var newPack by remember { mutableStateOf("Custom") }
    var newBgHex by remember { mutableStateOf("#00B8A9") }

    var avatarStyle by remember(prefs.avatarStyle) { mutableStateOf(prefs.avatarStyle) }
    var avatarBgHex by remember(prefs.avatarBgHex) { mutableStateOf(prefs.avatarBgHex) }

    var gifQuery by remember { mutableStateOf("") }
    val gifTemplates = remember {
        listOf(
            Triple("Celebrate", "🎉 Confetti Burst", "Reactions"),
            Triple("Ship It", "🚀 Rocket Launch", "Work"),
            Triple("Mind Blown", "🤯 Galaxy Spark", "Reactions"),
            Triple("Approve", "👍 Neon Thumbs Up", "Essentials"),
            Triple("Coffee", "☕ Morning Brew", "Work"),
            Triple("Wave", "👋 Warm Welcome", "Greetings"),
        )
    }

    val palette = listOf("#00B8A9", "#2563EB", "#7C3AED", "#E11D48", "#D97706", "#059669")
    val packNames = remember(stickers) {
        listOf("ALL", "FAVORITES") + stickers.map { it.packName }.distinct().sorted()
    }

    val visibleStickers = remember(stickers, selectedPack, searchQuery) {
        stickers.filter { s ->
            val matchPack = when (selectedPack) {
                "ALL" -> true
                "FAVORITES" -> s.isFavorite
                else -> s.packName == selectedPack
            }
            val matchQuery = searchQuery.isBlank() ||
                s.caption.contains(searchQuery, ignoreCase = true) ||
                s.emoji.contains(searchQuery) ||
                s.packName.contains(searchQuery, ignoreCase = true)
            matchPack && matchQuery
        }
    }

    SubScreenScaffold(strings.expressionStudio, onBack) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("Stickers", "Creator", "Avatar", "GIFs").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = activeTab == idx,
                        onClick = { activeTab = idx },
                        label = { Text(label) },
                        modifier = Modifier.testTag("expr_tab_$idx"),
                    )
                }
            }

            when (activeTab) {
                0 -> {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search stickers or packs...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        packNames.forEach { pack ->
                            FilterChip(
                                selected = selectedPack == pack,
                                onClick = { selectedPack = pack },
                                label = { Text(pack, style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }
                    if (visibleStickers.isEmpty()) {
                        EmptyStatePanel(
                            icon = Icons.Rounded.EmojiEmotions,
                            title = "No stickers matched",
                            subtitle = "Switch to Creator to design your own custom sticker.",
                            actionLabel = "Create Sticker",
                            onAction = { activeTab = 1 },
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(visibleStickers, key = { it.id }) { s ->
                                val tint = parseHexSafe(s.bgColorHex, MaterialTheme.colorScheme.primary)
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(52.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(tint.copy(alpha = 0.22f)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(s.emoji, style = MaterialTheme.typography.headlineMedium)
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(s.caption.ifBlank { s.emoji }, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                "${s.packName}${if (s.isCustom) " · Custom" else ""} · Used ${s.usageCount}x",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        IconButton(onClick = { onToggleFavorite(s) }) {
                                            Icon(
                                                if (s.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                                contentDescription = "Favorite sticker",
                                                tint = if (s.isFavorite) Color(0xFFE11D48) else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        if (s.isCustom) {
                                            IconButton(onClick = { onDeleteSticker(s.id) }) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete sticker")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                val previewTint = parseHexSafe(newBgHex, MaterialTheme.colorScheme.primary)
                                Box(
                                    modifier = Modifier
                                        .size(96.dp)
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(previewTint.copy(alpha = 0.25f))
                                        .border(2.dp, previewTint, RoundedCornerShape(24.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(newEmoji.ifBlank { "⭐" }, style = MaterialTheme.typography.displayMedium)
                                }
                                Text(newCaption.ifBlank { "Sticker Preview" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    item {
                        Text("Quick Emoji", style = MaterialTheme.typography.labelLarge)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf("😎", "🚀", "🔥", "🎉", "💡", "🤝", "❤️", "✨", "🛡️", "⚡").forEach { e ->
                                FilterChip(selected = newEmoji == e, onClick = { newEmoji = e }, label = { Text(e) })
                            }
                        }
                        OutlinedTextField(value = newEmoji, onValueChange = { newEmoji = it.take(4) }, label = { Text("Custom Emoji") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = newCaption, onValueChange = { newCaption = it.take(24) }, label = { Text("Caption Label (e.g. Let's go!)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = newPack, onValueChange = { newPack = it.take(20) }, label = { Text("Pack Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Text("Sticker Tint", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            palette.forEach { hex ->
                                val c = parseHexSafe(hex, MaterialTheme.colorScheme.primary)
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(c)
                                        .border(
                                            width = if (newBgHex == hex) 3.dp else 0.dp,
                                            color = if (newBgHex == hex) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                            shape = CircleShape,
                                        )
                                        .clickable { newBgHex = hex },
                                )
                            }
                        }
                        Button(
                            onClick = {
                                onAddCustomSticker(newPack.trim(), newEmoji.trim(), newCaption.trim(), newBgHex)
                                newCaption = ""
                                activeTab = 0
                            },
                            enabled = newEmoji.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().testTag("save_custom_sticker_btn"),
                        ) {
                            Icon(Icons.Rounded.AddCircleOutline, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Save Custom Sticker to Library")
                        }
                    }
                }

                2 -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    item {
                        val previewBg = parseHexSafe(avatarBgHex, MaterialTheme.colorScheme.primary)
                        val initials = prefs.userName.ifBlank { "DC" }.split(" ")
                            .mapNotNull { it.firstOrNull()?.uppercase() }
                            .take(2).joinToString("").ifBlank { "DC" }
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(104.dp)
                                        .clip(if (avatarStyle == "MONO") RoundedCornerShape(26.dp) else CircleShape)
                                        .background(previewBg)
                                        .then(
                                            if (avatarStyle == "RING") Modifier.border(4.dp, MaterialTheme.colorScheme.onPrimaryContainer, CircleShape)
                                            else Modifier,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        initials,
                                        style = MaterialTheme.typography.headlineLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                    )
                                }
                                if (avatarStyle == "BADGE") {
                                    AssistChip(onClick = {}, label = { Text("Verified Local ID") }, leadingIcon = {
                                        Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                                    })
                                }
                                Text(prefs.userName.ifBlank { "Digital User" }, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                    item {
                        Text("Avatar Style", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            listOf("INITIALS", "RING", "BADGE", "MONO").forEach { st ->
                                FilterChip(selected = avatarStyle == st, onClick = { avatarStyle = st }, label = { Text(st) })
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Avatar Background", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            palette.forEach { hex ->
                                val c = parseHexSafe(hex, MaterialTheme.colorScheme.primary)
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(c)
                                        .border(
                                            width = if (avatarBgHex == hex) 3.dp else 0.dp,
                                            color = if (avatarBgHex == hex) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                            shape = CircleShape,
                                        )
                                        .clickable { avatarBgHex = hex },
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { onSaveAvatar(avatarStyle, avatarBgHex) },
                            modifier = Modifier.fillMaxWidth().testTag("save_avatar_style_btn"),
                        ) { Text("Save Avatar Style") }
                    }
                }

                3 -> {
                    val filteredGifs = remember(gifQuery) {
                        gifTemplates.filter {
                            gifQuery.isBlank() ||
                                it.first.contains(gifQuery, ignoreCase = true) ||
                                it.second.contains(gifQuery, ignoreCase = true) ||
                                it.third.contains(gifQuery, ignoreCase = true)
                        }
                    }
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        item {
                            OutlinedTextField(
                                value = gifQuery,
                                onValueChange = { gifQuery = it },
                                placeholder = { Text("Search local GIF templates...") },
                                leadingIcon = { Icon(Icons.Rounded.Gif, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text(
                                "Offline template catalog. Configure a self-hosted GIF endpoint in server/.env to search live animated GIFs.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                        items(filteredGifs) { (title, preview, category) ->
                            Surface(
                                onClick = { onShowToast("GIF template '$title' copied to quick expressions") },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(preview.take(2), style = MaterialTheme.typography.headlineMedium)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(title, style = MaterialTheme.typography.titleSmall)
                                        Text("$preview · $category", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text("GIF", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun parseHexSafe(hex: String, fallback: Color): Color = runCatching {
    Color(android.graphics.Color.parseColor(hex))
}.getOrDefault(fallback)
