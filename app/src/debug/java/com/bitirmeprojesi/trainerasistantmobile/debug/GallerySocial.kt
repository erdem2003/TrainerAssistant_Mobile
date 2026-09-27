package com.bitirmeprojesi.trainerasistantmobile.debug

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.bitirmeprojesi.trainerasistantmobile.data.repository.Challenge
import com.bitirmeprojesi.trainerasistantmobile.data.repository.ChallengeParticipant
import com.bitirmeprojesi.trainerasistantmobile.data.repository.Comment
import com.bitirmeprojesi.trainerasistantmobile.data.repository.Friend
import com.bitirmeprojesi.trainerasistantmobile.data.repository.LeaderboardEntry
import com.bitirmeprojesi.trainerasistantmobile.data.repository.NotificationItem
import com.bitirmeprojesi.trainerasistantmobile.data.repository.PendingRequest
import com.bitirmeprojesi.trainerasistantmobile.data.repository.Post
import com.bitirmeprojesi.trainerasistantmobile.data.repository.SocialProfileSummary
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimSheet
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimTab
import com.bitirmeprojesi.trainerasistantmobile.ui.social.ChallengesSection
import com.bitirmeprojesi.trainerasistantmobile.ui.social.ComposerPhoto
import com.bitirmeprojesi.trainerasistantmobile.ui.social.CreateChallengeForm
import com.bitirmeprojesi.trainerasistantmobile.ui.social.FeedSection
import com.bitirmeprojesi.trainerasistantmobile.ui.social.FriendsSection
import com.bitirmeprojesi.trainerasistantmobile.ui.social.LeaderboardSection
import com.bitirmeprojesi.trainerasistantmobile.ui.social.MotivationComposerContent
import com.bitirmeprojesi.trainerasistantmobile.ui.social.NotificationsSection
import com.bitirmeprojesi.trainerasistantmobile.ui.social.PostDetailContent
import com.bitirmeprojesi.trainerasistantmobile.ui.social.SearchSection
import com.bitirmeprojesi.trainerasistantmobile.ui.social.SocialHeader
import com.bitirmeprojesi.trainerasistantmobile.ui.social.SocialSection
import com.bitirmeprojesi.trainerasistantmobile.ui.social.SocialSectionChips
import com.bitirmeprojesi.trainerasistantmobile.ui.social.UserProfileContent
import com.bitirmeprojesi.trainerasistantmobile.ui.social.UserProfileUi
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import java.time.LocalDate

private val NOW = System.currentTimeMillis()
private fun ago(hours: Double) = NOW - (hours * 3_600_000).toLong()
private val n0: () -> Unit = {}

private fun post(id: String, name: String, user: String, type: String, hours: Double, note: String = "", reps: Int? = null, errors: Int? = null, likes: Int = 0, comments: Int = 0, photo: Boolean = false, clip: Boolean = false) = Post(
    id = id, authorUserId = "u-$user", authorUsername = user, authorDisplayName = name, authorAvatarSeed = user,
    postType = type, workoutId = if (type == "WORKOUT") "w$id" else null, note = note,
    exerciseId = if (type == "WORKOUT") "squat" else null, totalSets = if (type == "WORKOUT") 3 else null,
    totalReps = reps, repsWithErrors = errors, bestSetReps = null, hasPhoto = photo,
    likeCount = likes, commentCount = comments, likedByMe = false, hasClip = clip, createdAtEpochMs = ago(hours),
)

private val FEED = listOf(
    post("1", "Mert Aydın", "mert", "WORKOUT", 2.0, reps = 60, errors = 5, likes = 12, comments = 3),
    post("2", "Selin Er", "selin", "MOTIVATION", 5.0, note = "Sabah 6’da salon boştu. Dün yapamadığın tekrar, bugünün ısınması.", likes = 31, comments = 8, photo = true),
)
private val FEED_CLIP = listOf(
    post("3", "Mehmet Ali Karaosmanoğlu-Yıldırım", "mehmetali_karaosmanoglu", "WORKOUT", 26.0, reps = 60, errors = 5, likes = 1204, comments = 96, clip = true),
    post("4", "Ece", "ece", "MOTIVATION", 25.0, note = "Bugün 3 set, yarın 4. Yavaş ama her gün."),
)

@Composable
private fun SocialFrame(section: SocialSection, content: @Composable () -> Unit) {
    TabGallery(HacimTab.Social) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            SocialHeader(n0, n0, n0)
            SocialSectionChips(section, {}, setOf(SocialSection.FRIENDS, SocialSection.NOTIFICATIONS))
            Box(Modifier.weight(1f)) { content() }
        }
    }
}

@Composable
private fun Feed(posts: List<Post>, loading: Boolean = false) = FeedSection(
    posts, loading, null, false, "Deniz Kara", false, n0, n0, n0, n0, {}, {}, {}, {},
    photo = { PhotoPlaceholder() },
)

/** Sunucudan gelen fotoğrafın yerine — `PostPhoto` yüklenirkenki görünümün aynısı. */
@Composable
private fun PhotoPlaceholder() {
    Box(
        Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(HacimRadius.xl)).background(HacimTheme.colors.bgSurfaceMuted),
        contentAlignment = Alignment.Center,
    ) { Icon(HacimIcons.Photo, null, Modifier.size(32.dp), tint = HacimTheme.colors.iconSecondary) }
}

private fun comment(id: String, name: String, body: String, hours: Double, replies: Int = 0, parent: String? = null) =
    Comment(id, "1", "u$id", name.lowercase(), name, name, body, parent, replies, ago(hours))

private val COMMENTS = listOf(
    comment("c1", "Ece Kaya", "Form harika, kalça hiç düşmemiş!", 1.0, replies = 2),
    comment("c2", "Ali Demir", "Yarın ben de 60’a çıkıyorum 💪", 1.0, replies = 2),
)
private val REPLIES = mapOf("c1" to listOf(comment("r1", "Mert Aydın", "Teşekkürler! Kalibrasyonu yeniledim, fark etti.", 1.0, parent = "c1")))

private fun req(name: String, user: String) = PendingRequest("u-$user", user, name, user, NOW)
private fun friend(name: String, user: String) = Friend("u-$user", user, name, user, NOW - 400L * 86_400_000)
private fun person(name: String, user: String, status: String) = SocialProfileSummary("u-$user", user, name, user, status)
private fun lb(rank: Int, name: String, score: Int, reps: Int, days: Int, me: Boolean = false) =
    LeaderboardEntry(rank, "u$rank", name.lowercase(), name, name, me, score, reps, reps - 20, 10, days)

private val BOARD = listOf(
    lb(1, "Mert", 1240, 700, 6), lb(2, "Selin", 1180, 640, 6), lb(3, "Ece", 960, 520, 5),
    lb(4, "Deniz Kara", 910, 412, 5, me = true), lb(5, "Ali Demir", 640, 412, 5),
)

private fun part(name: String?, reps: Int, me: Boolean = false) = ChallengeParticipant("u$name", name, name, name, reps, me)
private val CHALLENGES = listOf(
    Challenge("ch1", "u", "30 günde 1000 şınav", "push_up", 1000, NOW - 12L * 86_400_000, NOW + 18L * 86_400_000 + 3_600_000,
        listOf(part("Deniz", 480, true), part("Mert", 610), part("Selin", 300))),
    Challenge("ch2", "u", "Hafta sonu 300 squat", "squat", 300, NOW - 4L * 86_400_000, NOW - 86_400_000,
        listOf(part("Deniz", 300, true), part("Ece", 210))),
)

private fun notif(id: String, type: String, name: String, hours: Double, read: Boolean) =
    NotificationItem(id, type, "u-$name", name.lowercase(), name, name, "1", ago(hours), read)

private val NOTIFS = listOf(
    notif("n1", "FRIEND_REQUEST", "Mert Aydın", 2.0, false),
    notif("n2", "POST_LIKED", "Ali", 2.0, false),
    notif("n3", "POST_COMMENTED", "Ece", 26.0, true),
    notif("n4", "FRIEND_ACCEPTED", "Selin Er", 30.0, true),
)

/** `10 — Sosyal` */
internal val SOCIAL_SCREENS: Map<String, @Composable () -> Unit> = linkedMapOf(
    "social_feed" to { SocialFrame(SocialSection.FEED) { Feed(FEED) } },                                        // 45:2
    "social_feed_clip" to { SocialFrame(SocialSection.FEED) { Feed(FEED_CLIP) } },                              // 45:192
    "social_feed_empty" to { SocialFrame(SocialSection.FEED) { Feed(emptyList()) } },                           // 45:350
    "social_feed_loading" to { SocialFrame(SocialSection.FEED) { Feed(emptyList(), loading = true) } },          // 45:445
    "social_detail" to {                                                                                        // 45:537
        PostDetailContent(
            FEED[0], COMMENTS, false, null, false, { REPLIES[it] }, { false }, COMMENTS[0], false, false,
            n0, n0, n0, n0, {}, {}, n0, {}, photo = { PhotoPlaceholder() },
        )
    },
    "social_motivation" to {                                                                                    // 45:648
        MotivationComposerContent("Deniz Kara", false, null, ComposerPhoto(null, "image/jpeg", 1_200_000), false, n0, n0, {}, n0,
            initialNote = "Sabah 6’da salon boştu. Dün yapamadığın tekrar, bugünün ısınması.")
    },
    "social_motivation_big" to {                                                                                // 45:689
        MotivationComposerContent("Deniz Kara", false, null, ComposerPhoto(null, "image/jpeg", 8_178_892), false, n0, n0, {}, n0,
            initialNote = "Sabah 6’da salon boştu. Dün yapamadığın tekrar, bugünün ısınması.")
    },
    "social_friends" to {                                                                                       // 46:567
        SocialFrame(SocialSection.FRIENDS) {
            FriendsSection(listOf(req("Ali Demir", "alidemir"), req("Burak Koç", "burakk")),
                listOf(friend("Mert Aydın", "mert"), friend("Selin Er", "selin"), friend("Ece Kaya", "ece")), {}, {}, n0, {}, {}, {})
        }
    },
    "social_search" to {                                                                                        // 46:712
        SocialFrame(SocialSection.FRIENDS) {
            SearchSection("mert", listOf(person("Mert Aydın", "mert", "FRIENDS"), person("Mert Tan", "merttan", "PENDING_OUTGOING"),
                person("Mertcan Yıldız", "mertcan", "PENDING_INCOMING"), person("Mert Öz", "mertoz", "NONE")),
                emptySet(), "Gönderilemedi", {}, n0, {}, n0, {}, autoFocus = false)
        }
    },
    "social_search_none" to {                                                                                   // 46:829
        SocialFrame(SocialSection.FRIENDS) { SearchSection("zzzkullanici", emptyList(), emptySet(), null, {}, n0, {}, n0, {}, autoFocus = false) }
    },
    "social_race" to { SocialFrame(SocialSection.LEADERBOARD) { LeaderboardSection(BOARD, false, null, n0, n0, {}, today = LocalDate.of(2026, 9, 25)) } }, // 46:898
    "social_challenges" to { SocialFrame(SocialSection.CHALLENGES) { ChallengesSection(CHALLENGES, false, null, n0, n0) } },  // 46:1007
    "social_challenge_new" to {                                                                                 // 46:1119
        SocialFrame(SocialSection.CHALLENGES) { ChallengesSection(CHALLENGES, false, null, n0, n0) }
        HacimSheet(n0) { CreateChallengeForm(false) { _, _, _, _ -> } }
    },
    "social_notifications" to {                                                                                 // 46:1239
        SocialFrame(SocialSection.NOTIFICATIONS) { NotificationsSection(NOTIFS, setOf("n1", "n2"), setOf("u-Mert Aydın"), false, null, {}, {}, n0, {}) }
    },
    "social_notifications_empty" to {                                                                           // 46:1382
        SocialFrame(SocialSection.NOTIFICATIONS) { NotificationsSection(emptyList(), emptySet(), emptySet(), false, null, {}, {}, n0, {}) }
    },
    "social_profile" to {                                                                                       // 46:1456
        UserProfileContent(
            UserProfileUi("u-mert", "Mert Aydın", "mert", "FRIENDS", NOW - 400L * 86_400_000, BOARD[0], listOf(FEED[0])),
            false, false, n0, n0, n0, n0, n0, {}, {}, {},
        )
    },
)
