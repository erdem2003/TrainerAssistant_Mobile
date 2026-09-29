package com.bitirmeprojesi.trainerasistantmobile.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.bitirmeprojesi.trainerasistantmobile.MainActivity
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.push.PushNavigation
import java.time.LocalDate

/**
 * Ana ekran widget'ı: günün hedefi, seri, tek dokunuşla antrenman.
 *
 * ★ AĞA ÇIKMAZ ★ Uygulama her yenilemede son değerleri [WidgetState]'e yazar,
 * widget yalnız onu okur. Widget'ın kendi ağ çağrısı olsaydı arka planda token
 * yenileme, hata ve pil yönetimi gerekirdi; uygulama zaten günde birkaç kez
 * açılıyor. Gün değişince (updatePeriodMillis) bugünkü tekrar 0'a döner.
 */
class NabizWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { manager.updateAppWidget(it, views(context)) }
    }

    companion object {
        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, NabizWidget::class.java))
            if (ids.isNotEmpty()) ids.forEach { manager.updateAppWidget(it, views(context)) }
        }

        private fun views(context: Context): RemoteViews {
            val state = WidgetState.read(context)
            val views = RemoteViews(context.packageName, R.layout.widget_nabiz)
            val open = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("type", PushNavigation.TYPE_OPEN_WORKOUTS)
            }
            val tap = PendingIntent.getActivity(context, 7401, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            views.setOnClickPendingIntent(R.id.widget_root, tap)
            views.setOnClickPendingIntent(R.id.widget_start, tap)

            if (state == null) {
                views.setTextViewText(R.id.widget_reps, "Nabız")
                views.setTextViewText(R.id.widget_goal, "Giriş yap, günün hedefi burada görünsün")
                views.setViewVisibility(R.id.widget_progress, View.GONE)
                views.setTextViewText(R.id.widget_streak, "")
                return views
            }
            val today = if (state.date == LocalDate.now()) state.todayReps else 0
            views.setTextViewText(R.id.widget_reps, "$today / ${state.goal}")
            views.setTextViewText(
                R.id.widget_goal,
                if (today >= state.goal) "Günün hedefi tamam!" else "tekrar · ${state.goal - today} kaldı",
            )
            views.setViewVisibility(R.id.widget_progress, View.VISIBLE)
            views.setProgressBar(R.id.widget_progress, state.goal.coerceAtLeast(1), today.coerceAtMost(state.goal), false)
            views.setTextViewText(R.id.widget_streak, if (state.streak > 0) "${state.streak} gün seri" else "Seri ilk antrenmanla başlar")
            return views
        }
    }
}

/** Widget'ın okuduğu son durum — uygulama yazar (`DashboardViewModel`). */
data class WidgetState(val date: LocalDate, val todayReps: Int, val goal: Int, val streak: Int) {
    companion object {
        private const val PREFS = "widget"

        fun save(context: Context, todayReps: Int, goal: Int, streak: Int) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString("date", LocalDate.now().toString())
                .putInt("today", todayReps).putInt("goal", goal).putInt("streak", streak)
                .apply()
            NabizWidget.refreshAll(context)
        }

        /** Çıkışta: başka hesabın sayıları ana ekranda kalmasın. */
        fun clear(context: Context) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
            NabizWidget.refreshAll(context)
        }

        fun read(context: Context): WidgetState? {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val date = prefs.getString("date", null) ?: return null
            return WidgetState(
                LocalDate.parse(date), prefs.getInt("today", 0), prefs.getInt("goal", 20), prefs.getInt("streak", 0),
            )
        }
    }
}
