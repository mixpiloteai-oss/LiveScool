#include "Course.h"
#include "BinaryData.h"

namespace lma
{
namespace
{
juce::String str (const juce::var& v) { return v.isVoid() || v.isUndefined() ? juce::String() : v.toString(); }

juce::StringArray strings (const juce::var& v)
{
    juce::StringArray out;
    if (auto* a = v.getArray())
        for (auto& s : *a) out.add (s.toString());
    return out;
}

Question question (const juce::var& q)
{
    Question r;
    r.id = str (q["id"]); r.prompt = str (q["prompt"]); r.explanation = str (q["explanation"]);
    r.ref = str (q["ref"]); r.options = strings (q["options"]); r.correct = (int) q["correct"];
    if (r.id.isEmpty() || r.options.isEmpty() || r.correct < 0 || r.correct >= r.options.size())
        throw std::runtime_error ("question invalide");
    return r;
}
} // namespace

const Lesson* Course::lesson (const juce::String& lessonId) const
{
    for (auto& m : modules)
        for (auto& l : m.lessons)
            if (l.id == lessonId) return &l;
    return nullptr;
}

const Module* Course::moduleOf (const juce::String& lessonId) const
{
    for (auto& m : modules)
        for (auto& l : m.lessons)
            if (l.id == lessonId) return &m;
    return nullptr;
}

std::vector<const Lesson*> Course::allLessons() const
{
    std::vector<const Lesson*> out;
    for (auto& m : modules)
        for (auto& l : m.lessons) out.push_back (&l);
    return out;
}

const Lesson* Course::neighbour (const juce::String& lessonId, int delta) const
{
    auto all = allLessons();
    for (size_t i = 0; i < all.size(); ++i)
        if (all[i]->id == lessonId)
        {
            auto j = (long) i + delta;
            return j >= 0 && j < (long) all.size() ? all[(size_t) j] : nullptr;
        }
    return nullptr;
}

const Course* Catalog::course (const juce::String& id) const
{
    for (auto& c : courses)
        if (c.id == id) return &c;
    return courses.empty() ? nullptr : &courses.front();
}

Catalog Catalog::parse (const juce::String& json)
{
    auto root = juce::JSON::parse (json);
    if (! root.isObject()) throw std::runtime_error ("JSON des cours illisible");
    Catalog cat;
    cat.version = str (root["version"]);
    cat.passRatio = root.hasProperty ("passRatio") ? (float) (double) root["passRatio"] : 0.8f;
    cat.finalQuizSize = root.hasProperty ("finalQuizSize") ? (int) root["finalQuizSize"] : 10;
    if (auto* cs = root["courses"].getArray())
        for (auto& c : *cs)
        {
            Course course;
            course.id = str (c["id"]); course.name = str (c["name"]); course.shortName = str (c["shortName"]);
            if (auto* ms = c["modules"].getArray())
                for (auto& m : *ms)
                {
                    Module mod;
                    mod.id = str (m["id"]); mod.title = str (m["title"]); mod.summary = str (m["summary"]);
                    mod.goal = str (m["goal"]); mod.finalQuizId = str (m["finalQuizId"]); mod.number = (int) m["number"];
                    if (auto* ls = m["lessons"].getArray())
                        for (auto& l : *ls)
                        {
                            Lesson les;
                            les.id = str (l["id"]); les.title = str (l["title"]); les.minutes = (int) l["minutes"];
                            les.objective = str (l["objective"]); les.explanation = str (l["explanation"]);
                            les.expected = str (l["expected"]);
                            les.steps = strings (l["steps"]); les.mistakes = strings (l["mistakes"]); les.refs = strings (l["refs"]);
                            if (auto* ctl = l["controls"].getArray())
                                for (auto& x : *ctl) les.controls.push_back ({ str (x["name"]), str (x["role"]), str (x["ref"]) });
                            auto ex = l["exercise"];
                            if (ex.isObject())
                                les.exercise = Exercise { str (ex["id"]), str (ex["title"]), str (ex["success"]), str (ex["style"]), strings (ex["instructions"]) };
                            if (auto* qs = l["quiz"].getArray())
                                for (auto& q : *qs) les.quiz.push_back (question (q));
                            if (les.id.isEmpty() || les.title.isEmpty()) throw std::runtime_error ("leçon sans identifiant");
                            mod.lessons.push_back (std::move (les));
                        }
                    course.modules.push_back (std::move (mod));
                }
            if (course.id.isEmpty() || course.modules.empty()) throw std::runtime_error ("cours vide");
            cat.courses.push_back (std::move (course));
        }
    if (cat.courses.empty()) throw std::runtime_error ("aucun cours");
    return cat;
}

const Catalog& Catalog::embedded()
{
    static const Catalog cat = parse (juce::String::fromUTF8 (BinaryData::course_json, BinaryData::course_jsonSize));
    return cat;
}
} // namespace lma
