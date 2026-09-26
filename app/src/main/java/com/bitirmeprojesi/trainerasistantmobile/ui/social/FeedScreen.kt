package com.bitirmeprojesi.trainerasistantmobile.ui.social

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitirmeprojesi.trainerasistantmobile.data.repository.Post
import com.bitirmeprojesi.trainerasistantmobile.ui.components.InitialsAvatar
import com.bitirmeprojesi.trainerasistantmobile.ui.exercise.exerciseLabel
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizBody
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDimens
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Arkadaş feed'i (ADR 0014, Faz S4) — `SocialScreen`'in bir sekmesi.
 *
 * ★ ÜÇ DURUM ★ Yükleniyor: spinner (ilk sayfa). Boş: "Henüz paylaşım yok" +
 * tek eylem yönlendirmesi (antrenman geçmişinden paylaş). Hata: mesaj +
 * tekrar dene — `design-system` kuralı.
 */
@Composable
fun FeedScreen(viewModel: SocialViewModel, modifier: Modifier = Modifier, onGoToWorkouts: () -> Unit = {}) {
    Box(modifier = modifier.fillMaxSize()) {
        when {
            viewModel.feedLoading && viewModel.feed.isEmpty() -> CircularProgressIndicator(
                color = NabizColors.Accent,
                strokeWidth = 2.dp,
                modifier = Modifier.align(Alignment.Center).size(32.dp),
            )

            viewModel.feedError != null && viewModel.feed.isEmpty() -> Column(
                modifier = Modifier.align(Alignment.Center).padding(horizontal = NabizDimens.ScreenPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = viewModel.feedError.orEmpty(),
                    color = NabizColors.Muted,
                    fontFamily = NabizBody,
                    fontSize = 13.sp,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Tekrar dene",
                    color = NabizColors.Accent,
                    fontFamily = NabizBody,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable { viewModel.loadFeed(reset = true) },
                )
            }

            // ★ design-system §5 İHLALİ, DÜZELTİLDİ (2026-08-26) ★ Boş durum
            // önceden yalnızca AÇIKLAYICI metindi — "arkadaşlarla paylaş" nereden
            // yapılacağını anlatıyordu ama dokunulacak hiçbir şey yoktu.
            // Kullanıcı bunu "paylaşma kısmı hiç çıkmıyor" olarak bildirdi.
            // Kural: boş durum bir cümle + TEK eylem BUTONU ister.
            viewModel.feed.isEmpty() -> Column(
                modifier = Modifier.align(Alignment.Center).padding(horizontal = NabizDimens.ScreenPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Henüz paylaşım yok.",
                    color = NabizColors.OnDark,
                    fontFamily = NabizBody,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Bir antrenmanı bitirdiğinde ya da geçmişinden arkadaşlarınla paylaşabilirsin.",
                    color = NabizColors.MutedMore,
                    fontFamily = NabizBody,
                    fontSize = 13.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                Spacer(Modifier.height(16.dp))
                ShareEntryButton(onClick = viewModel::openMotivationComposer)
            }

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Feed dolu olsa bile paylaşma girişi HER ZAMAN görünür kalır —
                // aksi halde yalnızca ilk (boş) ziyarette bulunabilen, sonra bir
                // daha hiç görünmeyen bir eylem olurdu.
                item {
                    ShareEntryCard(
                        onOpenMotivationComposer = viewModel::openMotivationComposer,
                        onGoToWorkouts = onGoToWorkouts,
                    )
                }

                items(viewModel.feed, key = { it.id }) { post ->
                    PostCard(
                        post = post,
                        viewModel = viewModel,
                        onToggleLike = { viewModel.toggleLike(post) },
                        onOpenComments = { viewModel.openPostDetail(post) },
                        loadingClip = viewModel.loadingClip,
                        onPlayClip = { viewModel.playClip(post.id) },
                    )
                }

                if (viewModel.feedNextCursor != null) {
                    item {
                        Text(
                            text = if (viewModel.feedLoading) "Yükleniyor…" else "Daha fazla göster",
                            color = NabizColors.Muted,
                            fontFamily = NabizBody,
                            fontSize = 12.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !viewModel.feedLoading) { viewModel.loadFeed(reset = false) }
                                .padding(vertical = 16.dp),
                        )
                    }
                }
            }
        }

        // ADR 0015, Faz S11 — arkadaşın paylaştığı iskelet klibi. Antrenman
        // ekranındaki oynatıcının AYNISI (`RepReplayDialog`); yeniden yazmak
        // yerine yeniden kullanmak, iki yerde birbirinden sapabilecek bir
        // oynatma mantığı olmasını engelliyor.
        viewModel.playingClip?.let { clip ->
            com.bitirmeprojesi.trainerasistantmobile.camera.RepReplayDialog(
                clip = clip,
                mirrorX = false,
                onDismiss = viewModel::dismissClip,
            )
        }

        // ADR 0016 — Twitter/X tarzı serbest gönderi. Antrenman paylaşımından
        // (workout_id zorunlu, ADR 0012) AYRI bir yol: bu diyalog doğrudan
        // sunucuya yazıyor, `WorkoutSummarySheet`'e ya da geçmişe gitmiyor.
        if (viewModel.motivationComposerOpen) {
            MotivationComposerScreen(
                posting = viewModel.postingMotivation,
                error = viewModel.motivationError,
                onSubmit = viewModel::postMotivation,
                onDismiss = viewModel::dismissMotivationComposer,
            )
        }

        // Faz S13 — Twitter tarzı gönderi detayı: tüm yorumlar + yoruma yorum.
        viewModel.openPostDetail?.let {
            PostDetailDialog(viewModel = viewModel)
        }
    }
}

/** Boş durumun tek eylem butonu — Figma "Templates/History entry" idiyomunun buton hali. */
@Composable
private fun ShareEntryButton(onClick: () -> Unit) {
    Text(
        text = "Bir şey paylaş",
        color = NabizColors.Background,
        fontFamily = NabizBody,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        modifier = Modifier
            .clip(RoundedCornerShape(NabizDimens.ButtonRadius))
            .background(NabizColors.Accent)
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp),
    )
}

/**
 * Akışın en üstünde her zaman duran paylaşma girişi (Figma "Ex card" idiyomu:
 * ikon dairesi solda + başlık/alt başlık + sağda dairesel vurgu düğmesi).
 *
 * ★ İKİ AYRI PAYLAŞIM YOLU, BİLEREK ★ Kartın kendisi (ADR 0016) motivasyon
 * gönderisi diyalogunu AÇAR — serbest metin/fotoğraf, hiçbir antrenmana bağlı
 * değil. Altındaki küçük metin bağlantısı antrenman paylaşımına gider (ADR
 * 0012 gereği bir `workout_id`'ye bağlı olmak ZORUNDA, o yüzden burada
 * doğrudan yazılamıyor — geçmiş/özet ekranına yönlendiriliyor).
 */
@Composable
private fun ShareEntryCard(onOpenMotivationComposer: () -> Unit, onGoToWorkouts: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = NabizDimens.ScreenPadding)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(NabizDimens.CardRadiusLarge))
                .background(NabizColors.Card)
                .clickable(onClick = onOpenMotivationComposer)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(NabizColors.Accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = "✍️", fontSize = 18.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Aklından ne geçiyor?",
                    color = NabizColors.OnDark,
                    fontFamily = NabizBody,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                )
                Text(
                    text = "Motivasyon sözü, fotoğraf ya da ikisi birden paylaş",
                    color = NabizColors.Muted,
                    fontFamily = NabizBody,
                    fontSize = 11.sp,
                )
            }
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(NabizColors.Accent),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = "+", color = NabizColors.Background, fontFamily = NabizBody, fontWeight = FontWeight.Black, fontSize = 18.sp)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = "🏋 Ya da bir antrenmanını paylaş",
            color = NabizColors.Accent,
            fontFamily = NabizBody,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            modifier = Modifier.clickable(onClick = onGoToWorkouts).padding(vertical = 4.dp),
        )
    }
}

@Composable
private fun PostCard(
    post: Post,
    viewModel: SocialViewModel,
    onToggleLike: () -> Unit,
    onOpenComments: () -> Unit,
    loadingClip: Boolean,
    onPlayClip: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = NabizDimens.ScreenPadding)
            .clip(RoundedCornerShape(NabizDimens.CardRadiusLarge))
            .background(NabizColors.Card)
            .clickable(onClick = onOpenComments)
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            InitialsAvatar(displayName = post.authorDisplayName, avatarSeed = post.authorAvatarSeed)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = post.authorDisplayName,
                    color = NabizColors.OnDark,
                    fontFamily = NabizBody,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                )
                Text(
                    text = formatRelative(post.createdAtEpochMs),
                    color = NabizColors.Muted,
                    fontFamily = NabizBody,
                    fontSize = 11.sp,
                )
            }
        }

        // ADR 0016 — MOTIVATION gönderisinde antrenman istatistik şeridi hiç
        // yok (`exerciseId` vb. null): bir workout_id'ye bağlı değil.
        if (post.postType == "WORKOUT") {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(NabizDimens.CardRadius))
                    .background(NabizColors.Background)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                listOf(
                    exerciseLabel(post.exerciseId.orEmpty()) to (post.totalReps ?: 0).toString(),
                    "SET" to (post.totalSets ?: 0).toString(),
                    "EN İYİ" to (post.bestSetReps ?: 0).toString(),
                ).forEach { (label, value) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(value, color = NabizColors.Accent, fontFamily = NabizBody, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(label.uppercase(Locale.getDefault()), color = NabizColors.MutedMore, fontFamily = NabizBody, fontSize = 9.sp)
                    }
                }
            }
        }

        if (post.note.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(post.note, color = NabizColors.OnDark, fontFamily = NabizBody, fontSize = 13.sp)
        }

        // ADR 0016 — motivasyon gönderisinin fotoğrafı, varsa.
        if (post.hasPhoto) {
            Spacer(Modifier.height(10.dp))
            PostPhoto(postId = post.id, viewModel = viewModel, modifier = Modifier.fillMaxWidth())
        }

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Text(
                text = if (post.likedByMe) "♥ ${post.likeCount}" else "♡ ${post.likeCount}",
                color = if (post.likedByMe) NabizColors.Accent else NabizColors.Muted,
                fontFamily = NabizBody,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                modifier = Modifier.clickable(onClick = onToggleLike),
            )
            Text(
                text = "💬 ${post.commentCount}",
                color = NabizColors.Muted,
                fontFamily = NabizBody,
                fontSize = 13.sp,
                modifier = Modifier.clickable(onClick = onOpenComments),
            )
            // ADR 0015, Faz S11 — yalnızca hatalı bir tekrar paylaşıldıysa
            // görünür (`has_clip`). Yalnızca sayısal iskelet oynatılıyor,
            // gerçek görüntü hiçbir zaman sunucuya gitmedi.
            if (post.hasClip) {
                Text(
                    text = if (loadingClip) "…" else "🎬 İskeleti oynat",
                    color = NabizColors.Accent,
                    fontFamily = NabizBody,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable(enabled = !loadingClip, onClick = onPlayClip),
                )
            }
        }
    }
}

private val RELATIVE_FORMATTER = DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale("tr"))

internal fun formatRelative(epochMs: Long): String =
    Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).format(RELATIVE_FORMATTER)
