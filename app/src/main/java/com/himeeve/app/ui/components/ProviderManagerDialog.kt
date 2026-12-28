package com.himeeve.app.ui.components

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.himeeve.app.providers.ParsedProviderInput
import com.himeeve.app.providers.ProviderConfig
import com.himeeve.app.providers.ProviderPasteParser
import com.himeeve.app.providers.ProviderRegistry
import com.himeeve.app.ui.components.AppText as Text
import com.himeeve.app.ui.theme.HimeEveAccent
import com.himeeve.app.ui.theme.HimeEveAccentSoft
import com.himeeve.app.ui.theme.HimeEveBackground
import com.himeeve.app.ui.theme.HimeEveInk
import com.himeeve.app.ui.theme.HimeEveLine
import com.himeeve.app.ui.theme.HimeEveMuted
import com.himeeve.app.ui.theme.HimeEveSurface
import kotlinx.coroutines.launch

/**
 * Pure Light "Kelola Provider" dialog enabling one-paste setup of:
 * - Remote `manifest.json` URLs (including GitHub blob links, auto-converted to raw)
 * - External `custom_json` catalog URLs
 * - Official YouTube channel URLs or bare `UC...` IDs (`youtube_rss`)
 * - Raw JSON provider object `{...}` or array `[...]`
 *
 * Strictly enforces HTTPS and excludes `archive.org`. Zero APK rebuild needed.
 */
@Composable
fun ProviderManagerDialog(
    onDismiss: () -> Unit,
    onProvidersChanged: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var providers by remember { mutableStateOf(ProviderRegistry.loadAll(context)) }
    var pasteInput by remember { mutableStateOf("") }
    var customName by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("anime") }
    var isWorking by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    fun refreshList() {
        providers = ProviderRegistry.loadAll(context)
        onProvidersChanged()
    }

    fun pasteFromClipboard() {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val clip = cm?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
        if (clip.isNotBlank()) {
            pasteInput = clip.trim()
            statusMessage = "Teks ditempel dari clipboard."
            isError = false
        } else {
            statusMessage = "Clipboard kosong."
            isError = true
        }
    }

    fun installFromPaste() {
        val parsed = ProviderPasteParser.parse(
            rawInput = pasteInput,
            defaultCategory = selectedCategory,
            customDisplayName = customName
        )
        when (parsed) {
            is ParsedProviderInput.Invalid -> {
                statusMessage = parsed.reason
                isError = true
            }
            is ParsedProviderInput.RemoteManifestUrl -> {
                isWorking = true
                statusMessage = "Menyinkronkan manifest..."
                isError = false
                scope.launch {
                    val res = ProviderRegistry.syncFromRemoteUrl(context, parsed.url)
                    isWorking = false
                    res.onSuccess { count ->
                        pasteInput = ""
                        customName = ""
                        refreshList()
                        statusMessage = "Berhasil sinkron $count provider dari URL."
                        isError = false
                    }.onFailure { err ->
                        statusMessage = "Gagal sinkron manifest: ${err.message ?: "Error"}"
                        isError = true
                    }
                }
            }
            is ParsedProviderInput.Entries -> {
                ProviderRegistry.upsertCustomProviders(context, parsed.configs)
                pasteInput = ""
                customName = ""
                refreshList()
                val label = if (parsed.configs.size == 1) {
                    "Provider \"${parsed.configs.first().displayName}\" terpasang."
                } else {
                    "${parsed.configs.size} provider berhasil dipasang."
                }
                statusMessage = label
                isError = false
            }
        }
    }

    val activeCount = providers.count { !it.disabled }

    AlertDialog(
        onDismissRequest = { if (!isWorking) onDismiss() },
        containerColor = HimeEveBackground,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Kelola Provider", fontWeight = FontWeight.Bold, fontSize = 19.sp, color = HimeEveInk)
                Text(
                    "$activeCount aktif dari ${providers.size} terdaftar · tanpa rebuild APK",
                    fontSize = 12.sp,
                    color = HimeEveMuted
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = HimeEveSurface,
                    border = BorderStroke(1.dp, HimeEveLine.copy(alpha = 0.75f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Tempel Provider", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = HimeEveInk)
                            TextButton(onClick = ::pasteFromClipboard, enabled = !isWorking) {
                                Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp), tint = HimeEveAccent)
                                Spacer(Modifier.width(4.dp))
                                Text("Tempel", color = HimeEveAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        Text(
                            "Tempel URL manifest.json, URL katalog JSON HTTPS, link/ID channel YouTube (UC...), atau objek JSON.",
                            fontSize = 11.sp,
                            color = HimeEveMuted
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("anime" to "Anime", "film" to "Film", "tokusatsu" to "Tokusatsu").forEach { (key, label) ->
                                FilterChip(
                                    selected = selectedCategory == key,
                                    onClick = { selectedCategory = key },
                                    label = { Text(label, fontSize = 11.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = HimeEveAccentSoft,
                                        selectedLabelColor = HimeEveAccent
                                    )
                                )
                            }
                        }

                        OutlinedTextField(
                            value = customName,
                            onValueChange = { customName = it },
                            label = { Text("Nama (opsional)", fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = pasteInput,
                            onValueChange = { pasteInput = it },
                            label = { Text("URL / ID / JSON provider", fontSize = 12.sp) },
                            placeholder = { Text("https://.../manifest.json", fontSize = 12.sp, color = HimeEveMuted) },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = ::installFromPaste,
                            enabled = !isWorking && pasteInput.isNotBlank(),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = HimeEveAccent, contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (isWorking) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                                Spacer(Modifier.width(8.dp))
                                Text("Memproses...", color = Color.White, fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Pasang Provider", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }

                        statusMessage?.let { msg ->
                            Text(
                                text = msg,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isError) Color(0xFFB42318) else Color(0xFF067647)
                            )
                        }
                    }
                }

                // Quick Sync / Reset actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            isWorking = true
                            statusMessage = "Sinkron dari GitHub..."
                            isError = false
                            scope.launch {
                                val res = ProviderRegistry.syncFromRemoteUrl(
                                    context,
                                    ProviderRegistry.getRemoteManifestUrl(context)
                                )
                                isWorking = false
                                res.onSuccess { count ->
                                    refreshList()
                                    statusMessage = "Sinkron GitHub selesai ($count provider)."
                                    isError = false
                                }.onFailure { err ->
                                    statusMessage = "Gagal sinkron: ${err.message ?: "Error"}"
                                    isError = true
                                }
                            }
                        },
                        enabled = !isWorking,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(15.dp), tint = HimeEveAccent)
                        Spacer(Modifier.width(5.dp))
                        Text("Sinkron", fontSize = 12.sp, color = HimeEveAccent, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            ProviderRegistry.resetToBundled(context)
                            refreshList()
                            statusMessage = "Daftar provider dikembalikan ke bawaan."
                            isError = false
                        },
                        enabled = !isWorking,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Reset", fontSize = 12.sp, color = HimeEveMuted, maxLines = 1)
                    }
                }

                HorizontalDivider(color = HimeEveLine.copy(alpha = 0.6f))
                Text("Daftar Provider Terpasang", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = HimeEveInk)

                providers.forEach { cfg ->
                    ProviderToggleItem(
                        config = cfg,
                        canDelete = cfg.source == "user_paste",
                        onToggle = { enabled ->
                            ProviderRegistry.setProviderEnabled(context, cfg.value, enabled)
                            refreshList()
                        },
                        onDelete = {
                            ProviderRegistry.removeCustomProvider(context, cfg.value)
                            refreshList()
                            statusMessage = "Provider \"${cfg.displayName}\" dihapus."
                            isError = false
                        }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, enabled = !isWorking) {
                Text("Tutup", color = HimeEveAccent, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun ProviderToggleItem(
    config: ProviderConfig,
    canDelete: Boolean,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = HimeEveSurface,
        border = BorderStroke(1.dp, HimeEveLine.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    config.displayName,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = HimeEveInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${config.type.uppercase()} · ${config.sourceType.ifBlank { config.source }}",
                    fontSize = 10.sp,
                    color = HimeEveMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (canDelete) {
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Hapus", tint = HimeEveMuted, modifier = Modifier.size(18.dp))
                }
            }
            Spacer(Modifier.width(4.dp))
            Switch(
                checked = !config.disabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = HimeEveAccent
                )
            )
        }
    }
}
