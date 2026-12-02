#pragma once
#include <juce_core/juce_core.h>
#include <map>
#include <set>

namespace lma
{
struct Course;

struct QuizScore
{
    int correct = 0, total = 0;
    float ratio() const { return total > 0 ? (float) correct / (float) total : 0.0f; }
    bool operator== (const QuizScore& o) const { return correct == o.correct && total == o.total; }
};

/**
 * Progression d'un cours, au format de l'appli (ProgressMerge.kt) : la même copie est échangée avec le serveur
 * (PUT/GET /v1/sync/progress), donc ce qui est validé dans Ableton apparaît sur le téléphone et inversement.
 */
struct Progress
{
    std::set<juce::String> lessons, exercises, wrongQuestions, steps, challenges;
    std::map<juce::String, QuizScore> scores;

    bool operator== (const Progress& o) const
    {
        return lessons == o.lessons && exercises == o.exercises && wrongQuestions == o.wrongQuestions
            && steps == o.steps && challenges == o.challenges && scores == o.scores;
    }
    bool operator!= (const Progress& o) const { return ! (*this == o); }
    bool empty() const { return *this == Progress(); }

    static juce::String stepKey (const juce::String& lessonId, int index) { return lessonId + "#" + juce::String (index); }
    bool stepDone (const juce::String& lessonId, int index) const { return steps.count (stepKey (lessonId, index)) > 0; }

    /** Enregistre une réponse : une question ratée part en révision, réussie elle en sort. */
    void recordAnswer (const juce::String& questionId, bool correct);
    /** Garde le meilleur score du quiz. */
    void recordScore (const juce::String& quizId, QuizScore s);

    /** Copie JSON (format serveur/appli). */
    juce::var toSnapshot() const;
    static Progress fromSnapshot (const juce::var& v);
    /** Fusion sans perte : union, meilleur score (identique à l'appli). */
    static Progress merge (const Progress& a, const Progress& b);

    /** Niveau envoyé à l'assistant (même seuils que l'appli). */
    juce::String level (const Course& course) const;
    int lessonsDone (const Course& course) const;
};
} // namespace lma
