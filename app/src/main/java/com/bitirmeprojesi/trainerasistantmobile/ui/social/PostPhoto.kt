package com.bitirmeprojesi.trainerasistantmobile.ui.social

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.core.graphics.decodeBitmap
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import java.nio.ByteBuffer

/**
 * `posts.hasPhoto` gönderisinin fotoğrafı (ADR 0016) — `GET /v1/social/posts/
 * {id}/photo` her zaman kimlik doğrulamalı (arkadaşlık kontrolünden geçer),
 * bu yüzden Coil gibi genel bir görsel yükleyici yerine [SocialViewModel]'in
 * kendi (auth header'ları zaten taşıyan) Retrofit istemcisi kullanılıyor —
 * yeni bir bağımlılık eklemeden (`.claude/CLAUDE.md` §5).
 */
@Composable
fun PostPhoto(postId: String, viewModel: SocialViewModel, modifier: Modifier = Modifier) {
    LaunchedEffect(postId) { viewModel.loadPhotoIfNeeded(postId) }
    val bytes = viewModel.photoFor(postId)

    androidx.compose.foundation.layout.Box(
        modifier = modifier.height(200.dp).clip(RoundedCornerShape(HacimRadius.xl)).background(HacimTheme.colors.bgSurfaceMuted),
        contentAlignment = Alignment.Center,
    ) {
        if (bytes == null) {
            androidx.compose.material3.Icon(HacimIcons.Photo, null, Modifier.size(32.dp), tint = HacimTheme.colors.iconSecondary)
        } else {
            val bitmap = remember(bytes) {
                val source = android.graphics.ImageDecoder.createSource(ByteBuffer.wrap(bytes))
                source.decodeBitmap { _, _ -> }
            }
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            )
        }
    }
}
