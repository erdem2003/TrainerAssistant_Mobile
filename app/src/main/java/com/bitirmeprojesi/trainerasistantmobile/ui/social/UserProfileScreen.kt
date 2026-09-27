package com.bitirmeprojesi.trainerasistantmobile.ui.social

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bitirmeprojesi.trainerasistantmobile.data.repository.LeaderboardEntry
import com.bitirmeprojesi.trainerasistantmobile.data.repository.Post
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimAvatar
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimAvatarSize
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimBadge
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButtonStyle
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIconButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimStatTile
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimTone
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

/** Profil ekranının ihtiyaç duyduğu, farklı kaynaklardan birleşen bilgi. */
data class UserProfileUi(
    val userId: String,
    val displayName: String,
    val username: String,
    /** NONE / PENDING_OUTGOING / PENDING_INCOMING / FRIENDS / SELF. */
    val relationship: String,
    val friendsSince: Long? = null,
    /** Haftalık skor satırı — yalnız arkadaşsa (ya da kendinse) var. */
    val week: LeaderboardEntry? = null,
    val posts: List<Post> = emptyList(),
)

/**
 * Kullanıcı profili — Figma `Sosyal / Kullanıcı profili` (46:1456).
 *
 * Figma'daki "seri" ve "rozet" başka kullanıcı için sunucuda YOK; kutular
 * haftalık skor satırından (skor · tekrar · aktif gün) doluyor. Gönderiler,
 * akışta yüklenmiş olanların bu kişiye ait olanları.
 */
@Composable
internal fun UserProfileContent(
    ui: UserProfileUi,
    sending: Boolean,
    loadingClip: Boolean,
    onBack: () -> Unit,
    onMessage: () -> Unit,
    onCoWorkout: () -> Unit,
    onAddFriend: () -> Unit,
    onRemoveFriend: () -> Unit,
    onLike: (Post) -> Unit,
    onOpenPost: (Post) -> Unit,
    onPlayClip: (Post) -> Unit,
    modifier: Modifier = Modifier,
    photo: @Composable (Post) -> Unit = {},
) {
    val c = HacimTheme.colors
    Column(modifier.fillMaxSize().background(c.bgCanvas).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = HacimSpacing.screen, vertical = HacimSpacing.sm)) {
            HacimIconButton(HacimIcons.ChevronLeft, "Geri", onBack)
            Box(Modifier.weight(1f))
            if (ui.relationship == "FRIENDS") {
                var menu by remember { mutableStateOf(false) }
                Box {
                    HacimIconButton(HacimIcons.More, "Diğer", { menu = true })
                    DropdownMenu(menu, { menu = false }) {
                        DropdownMenuItem({ Text("Arkadaşlıktan çıkar", style = HacimType.bodyM, color = c.textError) }, { menu = false; onRemoveFriend() })
                    }
                }
            }
        }
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(start = HacimSpacing.screen, end = HacimSpacing.screen, bottom = HacimSpacing.x3xl),
            verticalArrangement = Arrangement.spacedBy(HacimSpacing.lg),
        ) {
            item {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(HacimSpacing.xs)) {
                    HacimAvatar(initialsOf(ui.displayName), size = HacimAvatarSize.XL)
                    Text(ui.displayName, style = HacimType.h1, color = c.textPrimary, textAlign = TextAlign.Center, modifier = Modifier.padding(top = HacimSpacing.sm))
                    val since = ui.friendsSince?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).year }
                    Text(
                        "@${ui.username}" + (since?.let { " · $it’ten beri arkadaş" } ?: ""),
                        style = HacimType.bodyM, color = c.textSecondary,
                    )
                }
            }
            item {
                val w = ui.week
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HacimStatTile(w?.score?.let { String.format(Locale("tr"), "%,d", it) } ?: "—", "bu hafta skor", null, Modifier.weight(1f))
                    HacimStatTile(w?.totalReps?.toString() ?: "—", "tekrar", null, Modifier.weight(1f))
                    HacimStatTile(w?.activeDays?.let { "$it gün" } ?: "—", "aktif", null, Modifier.weight(1f))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    when (ui.relationship) {
                        "FRIENDS" -> {
                            HacimButton("Mesaj", onMessage, Modifier.weight(1f), style = HacimButtonStyle.Secondary, icon = HacimIcons.Comment)
                            HacimButton("Birlikte çalış", onCoWorkout, Modifier.weight(1f), style = HacimButtonStyle.Reward, icon = HacimIcons.Flame)
                        }
                        "PENDING_OUTGOING" -> HacimBadge("İstek gönderildi", HacimTone.Neutral)
                        "PENDING_INCOMING" -> HacimButton("İsteği kabul et", onAddFriend, Modifier.weight(1f), loading = sending)
                        "SELF" -> Unit
                        else -> HacimButton("Arkadaş ekle", onAddFriend, Modifier.weight(1f), icon = HacimIcons.Plus, loading = sending)
                    }
                }
            }
            item { Text("Gönderiler", style = HacimType.h2, color = c.textPrimary) }
            if (ui.posts.isEmpty()) item {
                Text("Akışta bu kişinin gönderisi yok.", style = HacimType.bodyM, color = c.textSecondary)
            }
            items(ui.posts, key = { it.id }) { p ->
                PostCard(p, loadingClip, onLike = { onLike(p) }, onOpen = { onOpenPost(p) }, onPlayClip = { onPlayClip(p) }, onOpenAuthor = {}, photo = { photo(p) })
            }
            item { Box(Modifier.height(8.dp)) }
        }
    }
}
