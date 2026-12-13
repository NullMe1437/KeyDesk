package com.keydesk.launcher.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.keydesk.launcher.R
import com.keydesk.launcher.data.AppThemeMode
import com.keydesk.launcher.data.BindingTarget
import com.keydesk.launcher.data.InstalledAppItem
import com.keydesk.launcher.data.KeyBinding
import com.keydesk.launcher.domain.KeyBindingValidator
import com.keydesk.launcher.ui.i18n.LocalLocalizedResources
import com.keydesk.launcher.ui.i18n.localizedDisplayLabel
import com.keydesk.launcher.ui.i18n.str
import com.keydesk.launcher.ui.theme.ResolvedKeyPalette
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppDrawerOverlay(
    visible: Boolean,
    apps: List<InstalledAppItem>,
    loading: Boolean,
    bindings: List<KeyBinding>,
    palette: ResolvedKeyPalette,
    appThemeMode: AppThemeMode,
    onRefresh: () -> Unit,
    onLaunchApp: (InstalledAppItem) -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(animationSpec = tween(180)) { it / 3 } + fadeIn(tween(160)),
        exit = slideOutVertically(animationSpec = tween(150)) { it / 3 } + fadeOut(tween(140))
    ) {
        val useDarkSurface = when (appThemeMode) {
            AppThemeMode.SYSTEM -> isSystemInDarkTheme()
            AppThemeMode.LIGHT -> false
            AppThemeMode.DARK -> true
        }
        val colorScheme = if (useDarkSurface) darkColorScheme() else lightColorScheme()
        val surfaceColor = if (useDarkSurface) {
            Color(0xE80F172A)
        } else {
            Color(0xF0F8FAFC)
        }
        val res = LocalLocalizedResources.current
        val dismissThresholdPx = with(LocalDensity.current) { 56.dp.toPx() }
        var search by remember { mutableStateOf("") }
        var dragAccumulator by remember { mutableFloatStateOf(0f) }

        val filtered = remember(apps, search) {
            val q = search.trim().lowercase(Locale.ROOT)
            if (q.isEmpty()) apps else apps.filter {
                it.displayLabel.lowercase(Locale.ROOT).contains(q) ||
                    it.packageName.lowercase(Locale.ROOT).contains(q)
            }
        }

        MaterialTheme(colorScheme = colorScheme) {
            Surface(
                color = surfaceColor,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 10.dp)
                    .imePadding()
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Drag-down handle + header
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onDragStart = { dragAccumulator = 0f },
                                    onDragEnd = { dragAccumulator = 0f },
                                    onDragCancel = { dragAccumulator = 0f },
                                    onVerticalDrag = { _, dragAmount ->
                                        if (dragAmount > 0f) {
                                            dragAccumulator += dragAmount
                                            if (dragAccumulator > dismissThresholdPx) {
                                                dragAccumulator = 0f
                                                onDismiss()
                                            }
                                        }
                                    }
                                )
                            }
                            .padding(top = 10.dp, start = 16.dp, end = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .width(38.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f))
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = str(R.string.drawer_title_fmt, apps.size),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = onRefresh) {
                                    Icon(Icons.Filled.Refresh, contentDescription = str(R.string.common_refresh))
                                }
                                IconButton(onClick = {
                                    onDismiss()
                                    onOpenSettings()
                                }) {
                                    Icon(Icons.Filled.Settings, contentDescription = str(R.string.common_settings))
                                }
                                IconButton(onClick = onDismiss) {
                                    Icon(Icons.Filled.Close, contentDescription = str(R.string.common_close))
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (search.isNotEmpty()) {
                                IconButton(onClick = { search = "" }) {
                                    Icon(Icons.Filled.Clear, contentDescription = str(R.string.common_clear))
                                }
                            }
                        },
                        placeholder = { Text(str(R.string.drawer_search_hint)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    )

                    if (loading && apps.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(
                                items = filtered,
                                key = { "drawer_${it.packageName}|${it.className}|${it.userSerialNumber}" }
                            ) { item ->
                                val appBindings = bindings.filter { b ->
                                    val t = b.target
                                    t is BindingTarget.AppTarget && item.matchesTarget(t)
                                }
                                val bitmap = remember(item.icon) {
                                    item.icon?.let {
                                        runCatching { it.toBitmap(96, 96).asImageBitmap() }.getOrNull()
                                    }
                                }
                                val displayName = item.localizedDisplayLabel(res)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            search = ""
                                            onLaunchApp(item)
                                        }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (bitmap != null) {
                                        Image(
                                            bitmap = bitmap,
                                            contentDescription = displayName,
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = displayName.take(1).uppercase(),
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = displayName,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (appBindings.isNotEmpty()) {
                                            Spacer(modifier = Modifier.height(3.dp))
                                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                appBindings.forEach { b ->
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(4.dp))
                                                            .background(MaterialTheme.colorScheme.primaryContainer)
                                                            .padding(horizontal = 6.dp, vertical = 1.dp)
                                                    ) {
                                                        Text(
                                                            text = KeyBindingValidator.formatDisplayBadge(b.keyCode),
                                                            fontSize = 11.sp,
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
                        }
                    }
                }
            }
        }
    }
}
