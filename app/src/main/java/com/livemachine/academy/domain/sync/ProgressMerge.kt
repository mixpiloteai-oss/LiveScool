package com.livemachine.academy.domain.sync

import com.livemachine.academy.data.model.QuizScore
import com.livemachine.academy.data.model.UserProgress
import kotlinx.serialization.Serializable

/** Copie JSON de la progression d'une machine (format envoyé au serveur). */
@Serializable
data class ProgressSnapshot(
    val completedLessons: List<String> = emptyList(),
    val completedExercises: List<String> = emptyList(),
    /** quizId → « bonnes/total ». */
    val bestQuizScores: Map<String, String> = emptyMap(),
    val wrongQuestions: List<String> = emptyList(),
    val completedSteps: List<String> = emptyList(),
    val completedChallenges: List<String> = emptyList(),
)

object ProgressMerge {
    fun toSnapshot(p: UserProgress) = ProgressSnapshot(
        completedLessons = p.completedLessons.sorted(),
        completedExercises = p.completedExercises.sorted(),
        bestQuizScores = p.bestQuizScores.mapValues { "${it.value.correct}/${it.value.total}" }.toSortedMap(),
        wrongQuestions = p.wrongQuestions.sorted(),
        completedSteps = p.completedSteps.sorted(),
        completedChallenges = p.completedChallenges.sorted(),
    )

    fun fromSnapshot(s: ProgressSnapshot) = UserProgress(
        completedLessons = s.completedLessons.toSet(),
        completedExercises = s.completedExercises.toSet(),
        bestQuizScores = s.bestQuizScores.mapNotNull { (k, v) ->
            val parts = v.split("/")
            val c = parts.getOrNull(0)?.toIntOrNull()
            val t = parts.getOrNull(1)?.toIntOrNull()
            if (c == null || t == null) null else k to QuizScore(c, t)
        }.toMap(),
        wrongQuestions = s.wrongQuestions.toSet(),
        completedSteps = s.completedSteps.toSet(),
        completedChallenges = s.completedChallenges.toSet(),
    )

    /**
     * Fusion de deux téléphones : rien de ce qui est validé n'est perdu (union), meilleur score gardé.
     * Une question à réviser le reste si elle l'est encore d'un côté et que son quiz n'est pas réussi à 100 % de l'autre.
     */
    fun merge(a: UserProgress, b: UserProgress) = UserProgress(
        completedLessons = a.completedLessons + b.completedLessons,
        completedExercises = a.completedExercises + b.completedExercises,
        bestQuizScores = (a.bestQuizScores.keys + b.bestQuizScores.keys).associateWith { k ->
            listOfNotNull(a.bestQuizScores[k], b.bestQuizScores[k]).maxBy { it.ratio }
        },
        wrongQuestions = a.wrongQuestions + b.wrongQuestions,
        completedSteps = a.completedSteps + b.completedSteps,
        completedChallenges = a.completedChallenges + b.completedChallenges,
    )
}
