package com.bitirmeprojesi.trainerasistantmobile.data.remote

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "ChatLiveUpdates"

/**
 * Sohbetin anlık yolu (ADR 0019 karar 5): chat-service artık mesajı soketten
 * İTMİYOR; konuşma dokümanı (`chat_conversations/{id}`) her mesajda ve her
 * "okundu"da değişiyor, istemci bu değişikliği dinliyor.
 *
 * ★ DOKÜMAN SİNYAL, VERİ API'DEN ★ Dinleyici yalnızca "bir şey değişti" der;
 * mesaj gövdeleri yine `GET /v1/chat/.../messages` ile geliyor. Böylece
 * redaksiyon (silinmiş hesap), sayfalama ve alan eşlemesi tek yerde (backend)
 * kalıyor ve Firestore kuralları mesaj alt koleksiyonunu hiç açmıyor.
 *
 * Kurallar `request.auth.token.nabiz_uid`'e bakıyor — backend'in ilk istekte
 * Firebase kullanıcısına yazdığı özel talep. Talep, token yenilenene kadar
 * görünmez; yoksa token bir kez zorla yenilenir.
 */
@Singleton
class ChatLiveUpdates @Inject constructor() {

    private val auth get() = FirebaseAuth.getInstance()
    private val firestore get() = FirebaseFirestore.getInstance()

    /** Konuşmanın sayaç özeti: yeni mesaj (`nextSeq`) ya da karşı tarafın okuması. */
    data class ConversationSignal(val nextSeq: Long, val readUpToSeq: Map<String, Long>)

    /** Servislerin kimliği (UUIDv5). Talep eksikse token yenilenip tekrar bakılır. */
    suspend fun myUserId(): String? {
        val user = auth.currentUser ?: return null
        val claim = user.getIdToken(false).await().claims["nabiz_uid"] as? String
        return claim ?: user.getIdToken(true).await().claims["nabiz_uid"] as? String
    }

    fun conversation(conversationId: String): Flow<ConversationSignal> = callbackFlow {
        if (myUserId() == null) {
            Log.w(TAG, "nabiz_uid talebi yok — anlık güncelleme kapalı")
            awaitClose { }
            return@callbackFlow
        }
        val registration = firestore.collection("chat_conversations").document(conversationId)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    // İzin hatası ya da ağ: dinleyici kapanır, ekran HTTP ile çalışmaya devam eder.
                    Log.w(TAG, "konuşma dinlenemedi: ${error.code}")
                    return@addSnapshotListener
                }
                if (snap == null || !snap.exists()) return@addSnapshotListener
                val reads = (snap.get("reads") as? Map<*, *>).orEmpty().mapNotNull { (uid, value) ->
                    val seq = ((value as? Map<*, *>)?.get("last_read_seq") as? Number)?.toLong() ?: return@mapNotNull null
                    (uid as? String)?.let { it to seq }
                }.toMap()
                trySend(ConversationSignal((snap.getLong("next_seq") ?: 1L), reads))
            }
        awaitClose { registration.remove() }
    }.distinctUntilChanged()

    /** Kullanıcının herhangi bir konuşmasında değişiklik — liste ve rozet tazelensin. */
    fun anyConversationChanged(): Flow<Unit> = callbackFlow {
        val me = myUserId()
        if (me == null) {
            awaitClose { }
            return@callbackFlow
        }
        val registration = firestore.collection("chat_conversations")
            .whereArrayContains(FieldPath.of("participants"), me)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    Log.w(TAG, "konuşma listesi dinlenemedi: ${error.code}")
                    return@addSnapshotListener
                }
                // İlk anlık görüntü de gelir; listeyi ekran zaten yüklüyor, zararsız.
                if (snap != null && !snap.metadata.hasPendingWrites()) trySend(Unit)
            }
        awaitClose { registration.remove() }
    }
}
