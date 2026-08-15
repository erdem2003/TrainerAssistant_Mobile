package com.bitirmeprojesi.trainerasistantmobile.data

import com.bitirmeprojesi.trainerasistant.core.pose.FormError
import com.bitirmeprojesi.trainerasistant.core.workout.CompletedRep
import com.bitirmeprojesi.trainerasistant.core.workout.CompletedSet
import com.bitirmeprojesi.trainerasistant.core.workout.SyncState
import com.bitirmeprojesi.trainerasistant.core.workout.WorkoutRecord
import java.util.UUID

/**
 * `:core` sozlesmesi <-> Room varliklari donusumu.
 *
 * Tek yerde durmasi onemli: eslestirme dagilirsa iki tarafin alanlari sessizce
 * ayrisir ve fark ancak veri kaybedildiginde anlasilir.
 */

private const val ERROR_SEPARATOR = ","

/** Kaydi uc tablonun satirlarina cevirir. */
fun WorkoutRecord.toRows(): Triple<WorkoutSessionEntity, List<ExerciseSetEntity>, List<RepEntity>> {
    val setRows = mutableListOf<ExerciseSetEntity>()
    val repRows = mutableListOf<RepEntity>()

    sets.forEach { set ->
        // Set ve tekrar ID'leri de istemcide uretiliyor — oturum ID'siyle ayni
        // gerekce (idempotent senkron, ADR 0006).
        val setId = UUID.randomUUID().toString()

        setRows += ExerciseSetEntity(
            id = setId,
            sessionId = id,
            orderIndex = set.index,
            startedAt = set.startedAtMillis,
            endedAt = set.endedAtMillis,
            repCount = set.repCount,
        )

        set.reps.forEach { rep ->
            repRows += RepEntity(
                id = UUID.randomUUID().toString(),
                setId = setId,
                orderIndex = rep.index,
                durationMs = (rep.durationSeconds * 1000).toInt(),
                eccentricMs = (rep.eccentricSeconds * 1000).toInt(),
                concentricMs = (rep.concentricSeconds * 1000).toInt(),
                rom = rep.rom,
                formErrors = rep.formErrors.joinToString(ERROR_SEPARATOR) { it.name },
            )
        }
    }

    val session = WorkoutSessionEntity(
        id = id,
        exerciseId = exerciseId,
        startedAt = startedAtMillis,
        endedAt = endedAtMillis,
        totalSets = totalSets,
        totalReps = totalReps,
        syncState = SyncState.PENDING.name,
    )

    return Triple(session, setRows, repRows)
}

/**
 * Satirlari kayda geri cevirir.
 *
 * Taninmayan hata adi ATLANIR, patlamaz: eski bir kayitta artik var olmayan bir
 * enum adi bulunabilir (kural kaldirilmis ya da yeniden adlandirilmis olabilir).
 * Gecmisi okunamaz kilmak, bir satiri kaybetmekten kotudur.
 */
fun buildRecord(
    session: WorkoutSessionEntity,
    sets: List<ExerciseSetEntity>,
    repsBySet: Map<String, List<RepEntity>>,
): WorkoutRecord = WorkoutRecord(
    id = session.id,
    exerciseId = session.exerciseId,
    startedAtMillis = session.startedAt,
    endedAtMillis = session.endedAt,
    sets = sets.map { set ->
        CompletedSet(
            index = set.orderIndex,
            startedAtMillis = set.startedAt,
            endedAtMillis = set.endedAt,
            reps = repsBySet[set.id].orEmpty().map { rep ->
                CompletedRep(
                    index = rep.orderIndex,
                    durationSeconds = rep.durationMs / 1000f,
                    eccentricSeconds = rep.eccentricMs / 1000f,
                    concentricSeconds = rep.concentricMs / 1000f,
                    rom = rep.rom,
                    formErrors = rep.formErrors.parseErrors(),
                )
            },
        )
    },
)

private fun String.parseErrors(): List<FormError> =
    if (isBlank()) {
        emptyList()
    } else {
        split(ERROR_SEPARATOR).mapNotNull { name ->
            FormError.entries.find { it.name == name }
        }
    }
