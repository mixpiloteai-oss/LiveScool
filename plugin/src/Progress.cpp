#include "Progress.h"
#include "Course.h"
#include "Text.h"

namespace lma
{
namespace
{
juce::var list (const std::set<juce::String>& s)
{
    juce::Array<juce::var> a;
    for (auto& x : s) a.add (x); // std::set : déjà trié, comme l'appli
    return a;
}

std::set<juce::String> set (const juce::var& v)
{
    std::set<juce::String> out;
    if (auto* a = v.getArray())
        for (auto& x : *a) out.insert (x.toString());
    return out;
}

template <typename T> std::set<T> unite (const std::set<T>& a, const std::set<T>& b)
{
    auto out = a;
    out.insert (b.begin(), b.end());
    return out;
}
} // namespace

void Progress::recordAnswer (const juce::String& questionId, bool correct)
{
    if (correct) wrongQuestions.erase (questionId);
    else wrongQuestions.insert (questionId);
}

void Progress::recordScore (const juce::String& quizId, QuizScore s)
{
    auto it = scores.find (quizId);
    if (it == scores.end() || s.ratio() > it->second.ratio()) scores[quizId] = s;
}

juce::var Progress::toSnapshot() const
{
    auto* o = new juce::DynamicObject();
    o->setProperty ("completedLessons", list (lessons));
    o->setProperty ("completedExercises", list (exercises));
    auto* sc = new juce::DynamicObject();
    for (auto& [k, v] : scores) sc->setProperty (k, juce::String (v.correct) + "/" + juce::String (v.total));
    o->setProperty ("bestQuizScores", juce::var (sc));
    o->setProperty ("wrongQuestions", list (wrongQuestions));
    o->setProperty ("completedSteps", list (steps));
    o->setProperty ("completedChallenges", list (challenges));
    return juce::var (o);
}

Progress Progress::fromSnapshot (const juce::var& v)
{
    Progress p;
    if (! v.isObject()) return p;
    p.lessons = set (v["completedLessons"]);
    p.exercises = set (v["completedExercises"]);
    p.wrongQuestions = set (v["wrongQuestions"]);
    p.steps = set (v["completedSteps"]);
    p.challenges = set (v["completedChallenges"]);
    if (auto* sc = v["bestQuizScores"].getDynamicObject())
        for (auto& prop : sc->getProperties())
        {
            auto parts = juce::StringArray::fromTokens (prop.value.toString(), "/", "");
            if (parts.size() == 2 && parts[0].containsOnly ("0123456789") && parts[1].containsOnly ("0123456789")
                && parts[0].isNotEmpty() && parts[1].isNotEmpty())
                p.scores[prop.name.toString()] = { parts[0].getIntValue(), parts[1].getIntValue() };
        }
    return p;
}

Progress Progress::merge (const Progress& a, const Progress& b)
{
    Progress m;
    m.lessons = unite (a.lessons, b.lessons);
    m.exercises = unite (a.exercises, b.exercises);
    m.wrongQuestions = unite (a.wrongQuestions, b.wrongQuestions);
    m.steps = unite (a.steps, b.steps);
    m.challenges = unite (a.challenges, b.challenges);
    m.scores = a.scores;
    for (auto& [k, s] : b.scores) m.recordScore (k, s);
    return m;
}

int Progress::lessonsDone (const Course& course) const
{
    int n = 0;
    for (auto* l : course.allLessons()) n += lessons.count (l->id) > 0 ? 1 : 0;
    return n;
}

juce::String Progress::level (const Course& course) const
{
    auto total = (int) course.allLessons().size();
    if (total == 0) return fr ("débutant");
    auto ratio = (float) lessonsDone (course) / (float) total;
    return fr (ratio < 0.25f ? "débutant" : ratio < 0.7f ? "intermédiaire" : "avancé");
}
} // namespace lma
