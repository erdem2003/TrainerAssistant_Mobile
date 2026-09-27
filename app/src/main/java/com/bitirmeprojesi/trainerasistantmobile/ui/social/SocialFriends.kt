package com.bitirmeprojesi.trainerasistantmobile.ui.social

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bitirmeprojesi.trainerasistantmobile.data.repository.Friend
import com.bitirmeprojesi.trainerasistantmobile.data.repository.PendingRequest
import com.bitirmeprojesi.trainerasistantmobile.data.repository.SocialProfileSummary
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimAvatar
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimBadge
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButtonSize
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButtonStyle
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimTone
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType

/**
 * Arkadaşlar — Figma `Sosyal / Arkadaşlar` (46:567).
 *
 * Gelen istekler EN ÜSTTE: kullanıcı önceden gelen isteği "hiçbir sayfada
 * göremiyorum" diye bildirmişti — sekmeye girdiği anda ilk gördüğü şey bu.
 */
@Composable
internal fun FriendsSection(
    incoming: List<PendingRequest>,
    friends: List<Friend>,
    onAccept: (PendingRequest) -> Unit,
    onReject: (PendingRequest) -> Unit,
    onOpenSearch: () -> Unit,
    onMessage: (Friend) -> Unit,
    onCoWorkout: (Friend) -> Unit,
    onOpenProfile: (userId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = HacimTheme.colors
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = HacimSpacing.screen, end = HacimSpacing.screen, top = HacimSpacing.xs, bottom = HacimSpacing.x3xl),
        verticalArrangement = Arrangement.spacedBy(HacimSpacing.md),
    ) {
        if (incoming.isNotEmpty()) item {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(HacimRadius.xl)).background(c.bgBrandSubtle).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Gelen istekler · ${incoming.size}", style = HacimType.bodyMStrong, color = c.textBrand)
                incoming.forEach { r ->
                    PersonRow(r.displayName, "@${r.username}", onClick = { onOpenProfile(r.userId) }) {
                        HacimButton("Kabul et", { onAccept(r) }, size = HacimButtonSize.M)
                        Icon(HacimIcons.Close, "Reddet", Modifier.size(40.dp).clip(RoundedCornerShape(HacimRadius.md)).clickable { onReject(r) }.padding(10.dp), tint = c.iconPrimary)
                    }
                }
            }
        }
        item { SearchField("", {}, Modifier.clickable(onClick = onOpenSearch), enabled = false) }
        item { Text("Arkadaşların · ${friends.size}", style = HacimType.h2, color = c.textPrimary, modifier = Modifier.padding(top = HacimSpacing.xs)) }
        if (friends.isEmpty()) item {
            Text("Henüz arkadaşın yok. Yukarıdan kullanıcı adıyla ara.", style = HacimType.bodyM, color = c.textSecondary)
        }
        items(friends, key = { it.userId }) { f ->
            PersonRow(f.displayName, "@${f.username}", onClick = { onOpenProfile(f.userId) }) {
                SmallIcon(HacimIcons.Comment, "Mesaj") { onMessage(f) }
                SmallIcon(HacimIcons.Flame, "Birlikte antrenman") { onCoWorkout(f) }
            }
        }
    }
}

/**
 * Kullanıcı arama — Figma `Sosyal / Arama sonuçları` (46:712) ve sonuç yok (46:829).
 * Satırın sağı gerçek ilişki durumunu gösterir (`relationship_status`).
 */
@Composable
internal fun SearchSection(
    query: String,
    results: List<SocialProfileSummary>,
    sendingTo: Set<String>,
    error: String?,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    onAdd: (SocialProfileSummary) -> Unit,
    onRetry: () -> Unit,
    onOpenProfile: (userId: String) -> Unit,
    modifier: Modifier = Modifier,
    autoFocus: Boolean = true,
) {
    val c = HacimTheme.colors
    val focus = remember { FocusRequester() }
    if (autoFocus) LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(horizontal = HacimSpacing.screen), verticalArrangement = Arrangement.spacedBy(HacimSpacing.md)) {
            SearchField(query, onQueryChange, Modifier.padding(top = HacimSpacing.xs).focusRequester(focus), onClear = onClose)
            val q = query.trim()
            when {
                q.length < 2 -> Text("Kullanıcı adının en az 2 harfini yaz.", style = HacimType.caption, color = c.textSecondary)
                results.isEmpty() -> Column(
                    Modifier.fillMaxWidth().padding(top = 200.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(HacimSpacing.sm),
                ) {
                    Text("“$q” adında biri yok.", style = HacimType.h3, color = c.textPrimary, textAlign = TextAlign.Center)
                    Text("Kullanıcı adını arkadaşından iste; büyük/küçük harf fark etmez.", style = HacimType.bodyM, color = c.textSecondary, textAlign = TextAlign.Center)
                }
                else -> {
                    Text("“$q” için ${results.size} sonuç", style = HacimType.caption, color = c.textSecondary)
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(HacimSpacing.md), contentPadding = PaddingValues(bottom = 96.dp)) {
                        items(results, key = { it.userId }) { p ->
                            PersonRow(p.displayName, "@${p.username}", onClick = { onOpenProfile(p.userId) }) {
                                val sending = p.userId in sendingTo
                                when (p.relationshipStatus) {
                                    "FRIENDS" -> HacimBadge("Arkadaşın", HacimTone.Success)
                                    "PENDING_OUTGOING" -> HacimBadge("İstek gönderildi", HacimTone.Neutral)
                                    "PENDING_INCOMING" -> HacimButton("İsteği kabul et", { onAdd(p) }, size = HacimButtonSize.M, loading = sending)
                                    else -> HacimButton("Ekle", { onAdd(p) }, size = HacimButtonSize.M, style = HacimButtonStyle.Secondary, icon = HacimIcons.Plus, loading = sending)
                                }
                            }
                        }
                    }
                }
            }
        }
        if (error != null) {
            Row(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(HacimSpacing.screen)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(HacimRadius.lg))
                    .background(c.bgInverse)
                    .padding(horizontal = HacimSpacing.lg, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(HacimSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(HacimIcons.Alert, null, Modifier.size(22.dp), tint = c.textReward)
                Text(error, style = HacimType.bodyM, color = c.textInverse, modifier = Modifier.weight(1f))
                Text("Tekrar dene", style = HacimType.bodyMStrong, color = c.textInverse, modifier = Modifier.clickable(onClick = onRetry))
            }
        }
    }
}

/** Figma `SearchBar`. `enabled=false` iken yalnızca dokunulacak bir giriş. */
@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, onClear: (() -> Unit)? = null) {
    val c = HacimTheme.colors
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(HacimRadius.lg)).background(c.bgSurface).padding(horizontal = HacimSpacing.lg, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(HacimIcons.Search, null, Modifier.size(20.dp), tint = c.iconSecondary)
        BasicTextField(
            query, onQueryChange, enabled = enabled, singleLine = true,
            textStyle = HacimType.bodyM.copy(color = c.textPrimary),
            cursorBrush = SolidColor(c.textBrand),
            modifier = Modifier.weight(1f),
            decorationBox = { inner ->
                if (query.isEmpty()) Text("Kullanıcı adıyla ara", style = HacimType.bodyM, color = c.textDisabled)
                inner()
            },
        )
        if (onClear != null) Icon(HacimIcons.Close, "Aramayı kapat", Modifier.size(20.dp).clickable(onClick = onClear), tint = c.iconPrimary)
    }
}

@Composable
internal fun PersonRow(name: String, subtitle: String, onClick: () -> Unit, trailing: @Composable () -> Unit) {
    val c = HacimTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(HacimRadius.lg))
            .background(c.bgSurface)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(HacimSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HacimAvatar(initialsOf(name))
        Column(Modifier.weight(1f)) {
            Text(name, style = HacimType.bodyMStrong, color = c.textPrimary, maxLines = 1)
            Text(subtitle, style = HacimType.caption, color = c.textSecondary, maxLines = 1)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(HacimSpacing.xs), verticalAlignment = Alignment.CenterVertically) { trailing() }
    }
}

@Composable
private fun SmallIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, onClick: () -> Unit) {
    Icon(
        icon, description,
        Modifier.size(40.dp).clip(RoundedCornerShape(HacimRadius.md)).clickable(role = Role.Button, onClick = onClick).padding(10.dp),
        tint = HacimTheme.colors.iconPrimary,
    )
}
