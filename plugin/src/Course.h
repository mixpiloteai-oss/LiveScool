#pragma once
#include <juce_core/juce_core.h>

/** Cours Ableton Live exportés depuis l'appli (contenu vérifié, mêmes identifiants que l'appli). */
namespace lma
{
struct Question
{
    juce::String id, prompt, explanation, ref;
    juce::StringArray options;
    int correct = 0;
};

struct Control { juce::String name, role, ref; };

struct Exercise
{
    juce::String id, title, success, style;
    juce::StringArray instructions;
};

struct Lesson
{
    juce::String id, title, objective, explanation, expected;
    int minutes = 0;
    std::vector<Control> controls;
    juce::StringArray steps, mistakes, refs;
    std::optional<Exercise> exercise;
    std::vector<Question> quiz;
};

struct Module
{
    juce::String id, title, summary, goal, finalQuizId;
    int number = 0;
    std::vector<Lesson> lessons;
};

struct Course
{
    juce::String id, name, shortName;
    std::vector<Module> modules;

    const Lesson* lesson (const juce::String& lessonId) const;
    const Module* moduleOf (const juce::String& lessonId) const;
    std::vector<const Lesson*> allLessons() const;
    /** Leçon suivante / précédente dans l'ordre du cours (nullptr en bout de parcours). */
    const Lesson* neighbour (const juce::String& lessonId, int delta) const;
};

struct Catalog
{
    juce::String version;
    float passRatio = 0.8f;
    int finalQuizSize = 10;
    std::vector<Course> courses;

    const Course* course (const juce::String& id) const;
    /** Lit le JSON exporté par l'appli ; lève une exception si le format est invalide. */
    static Catalog parse (const juce::String& json);
    /** Cours embarqués dans le plugin. */
    static const Catalog& embedded();
};
} // namespace lma
