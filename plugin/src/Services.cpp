#include "Services.h"
#include "Text.h"

namespace lma
{
namespace
{
juce::String serverUrl()
{
    // Variable d'environnement pour les tests (serveur de recette local), sinon l'adresse compilée.
    auto env = juce::SystemStats::getEnvironmentVariable ("LMA_PLUGIN_SERVER", {});
    return env.isNotEmpty() ? env : juce::String (LMA_SERVER_URL);
}

juce::File defaultDir()
{
    auto env = juce::SystemStats::getEnvironmentVariable ("LMA_PLUGIN_DATA", {});
    if (env.isNotEmpty()) return juce::File (env);
    return juce::File::getSpecialLocation (juce::File::userApplicationDataDirectory)
        .getChildFile ("Live Machine Academy").getChildFile ("Plugin");
}

juce::String clip (const juce::String& s, int max) { return s.length() <= max ? s : s.substring (0, max - 1) + fr ("…"); }
} // namespace

Services::Services() : api (serverUrl()), dir (defaultDir())
{
    dir.createDirectory();
    loadLocal();
    if (signedIn()) { refreshAccount(); syncAll(); }
}

Services::~Services()
{
    stopTimer();
    pool.removeAllJobs (true, 20000);
}

void Services::run (std::function<void()> job)
{
    ++pending;
    sendChangeMessage();
    pool.addJob ([job = std::move (job), this] { job(); --pending; });
}

// ---- Données locales ----

void Services::loadLocal()
{
    auto session = juce::JSON::parse (dir.getChildFile ("session.json"));
    token = session["token"].toString();
    userPseudo = session["pseudo"].toString();
    userEmail = session["email"].toString();
    for (auto& c : catalog().courses)
        local[c.id] = Progress::fromSnapshot (juce::JSON::parse (dir.getChildFile ("progress_" + c.id + ".json")));
}

void Services::saveLocal (const juce::String& courseId)
{
    // Écriture atomique : fichier temporaire puis remplacement.
    juce::TemporaryFile tmp (dir.getChildFile ("progress_" + courseId + ".json"));
    tmp.getFile().replaceWithText (juce::JSON::toString (local[courseId].toSnapshot(), true));
    tmp.overwriteTargetFileWithTemporary();
}

void Services::saveSession()
{
    auto* o = new juce::DynamicObject();
    o->setProperty ("token", token); o->setProperty ("pseudo", userPseudo); o->setProperty ("email", userEmail);
    dir.getChildFile ("session.json").replaceWithText (juce::JSON::toString (juce::var (o), true));
}

void Services::clearSession (const juce::String& why)
{
    token = {}; userPseudo = {}; userEmail = {}; isPremium = false; premiumUntilMs = 0;
    dir.getChildFile ("session.json").deleteFile();
    statusText = why;
    sendChangeMessage();
}

// ---- Compte ----

void Services::login (const juce::String& email, const juce::String& password)
{
    if (! online()) { statusText = fr ("Serveur non configuré dans cette version."); sendChangeMessage(); return; }
    statusText = fr ("Connexion…");
    auto* body = new juce::DynamicObject();
    body->setProperty ("email", email.trim()); body->setProperty ("password", password);
    juce::var b (body);
    juce::WeakReference<Services> self (this);
    run ([this, self, b] {
        auto r = api.call ("POST", "/v1/account/login", b);
        juce::MessageManager::callAsync ([self, r] {
            auto* s = self.get();
            if (s == nullptr) return;
            if (! r.ok()) { s->statusText = r.message(); s->sendChangeMessage(); return; }
            s->token = r.json["token"].toString();
            s->userPseudo = r.json["account"]["pseudo"].toString();
            s->userEmail = r.json["account"]["email"].toString();
            s->saveSession();
            s->statusText = fr ("Connecté : ") + s->userPseudo;
            s->refreshAccount();
            s->syncAll();
        });
    });
}

void Services::logout()
{
    auto tok = token;
    if (tok.isNotEmpty() && online()) run ([this, tok] { api.call ("POST", "/v1/account/logout", {}, tok); });
    clearSession (fr ("Déconnecté. Ta progression reste enregistrée sur cet ordinateur."));
}

void Services::refreshAccount()
{
    if (! signedIn() || ! online()) return;
    auto tok = token;
    juce::WeakReference<Services> self (this);
    run ([this, self, tok] {
        auto me = api.call ("GET", "/v1/account/me", {}, tok);
        auto prem = me.ok() ? api.call ("GET", "/v1/account/premium", {}, tok) : HttpResult {};
        juce::MessageManager::callAsync ([self, me, prem, tok] {
            auto* s = self.get();
            if (s == nullptr || s->token != tok) return;
            if (me.status == 401) { s->clearSession (fr ("Session expirée : reconnecte-toi.")); return; }
            if (me.ok()) s->userPseudo = me.json["account"]["pseudo"].toString();
            if (prem.ok())
            {
                s->isPremium = (bool) prem.json["premium"];
                s->premiumUntilMs = prem.json["until"].isVoid() ? 0 : (juce::int64) prem.json["until"];
            }
            else if (me.offline()) s->statusText = me.message();
            s->sendChangeMessage();
        });
    });
}

// ---- Progression ----

const Progress& Services::progress (const juce::String& courseId) { return local[courseId]; }

void Services::update (const juce::String& courseId, const std::function<void (Progress&)>& change)
{
    auto before = local[courseId];
    change (local[courseId]);
    if (local[courseId] == before) return;
    saveLocal (courseId);
    dirty.insert (courseId);
    if (signedIn() && online()) startTimer (2500); // envoi groupé après quelques secondes
    sendChangeMessage();
}

void Services::timerCallback()
{
    stopTimer();
    syncAll();
}

void Services::syncAll()
{
    if (! signedIn() || ! online()) return;
    auto tok = token;
    for (auto& c : catalog().courses) syncCourse (c.id, tok);
    dirty.clear();
}

void Services::syncCourse (const juce::String& courseId, const juce::String& tok)
{
    juce::WeakReference<Services> self (this);
    auto localCopy = local[courseId];
    run ([this, self, courseId, tok, localCopy] {
        auto got = api.call ("GET", "/v1/sync/progress?machineId=" + juce::URL::addEscapeChars (courseId, true), {}, tok);
        if (! got.ok())
        {
            juce::MessageManager::callAsync ([self, got] {
                if (auto* s = self.get())
                {
                    if (got.status == 401) { s->clearSession (fr ("Session expirée : reconnecte-toi.")); return; }
                    s->lastSyncText = got.message();
                    s->sendChangeMessage();
                }
            });
            return;
        }
        auto remote = Progress::fromSnapshot (got.json["data"]);
        auto merged = Progress::merge (localCopy, remote);
        HttpResult put { 200, {} };
        if (merged != remote && ! merged.empty())
        {
            auto* body = new juce::DynamicObject();
            body->setProperty ("machineId", courseId);
            body->setProperty ("data", merged.toSnapshot());
            put = api.call ("PUT", "/v1/sync/progress", juce::var (body), tok);
        }
        juce::MessageManager::callAsync ([self, courseId, merged, put] {
            auto* s = self.get();
            if (s == nullptr) return;
            // Les changements faits pendant l'échange sont conservés (fusion, rien n'est perdu).
            auto combined = Progress::merge (s->local[courseId], merged);
            if (combined != s->local[courseId]) { s->local[courseId] = combined; s->saveLocal (courseId); }
            s->lastSyncText = put.ok() ? fr ("Progression synchronisée avec ton compte à ") + juce::Time::getCurrentTime().toString (false, true, false, true)
                                       : put.message();
            s->sendChangeMessage();
        });
    });
}

// ---- Assistant ----

juce::var Services::buildRequest (const Course& course, const Progress& progress, const juce::String& lessonId,
                                  const juce::String& message, const std::vector<ChatMessage>& history)
{
    auto textOf = [] (const Lesson& l) {
        juce::String t = l.objective + " " + l.explanation;
        for (auto& c : l.controls) t << " " << c.name << " : " << c.role << ".";
        for (auto& s : l.steps) t << " " << s;
        return t;
    };
    auto item = [&] (const Lesson& l) {
        auto* o = new juce::DynamicObject();
        o->setProperty ("title", l.title);
        o->setProperty ("text", clip (textOf (l).trim(), 650));
        o->setProperty ("ref", l.refs.isEmpty() ? course.name : l.refs[0]);
        return juce::var (o);
    };
    // Leçons proches : mots de la question (4 lettres ou plus) présents dans la leçon.
    juce::StringArray words;
    words.addTokens (message.toLowerCase(), " ,.;:!?'()«»\"", "");
    std::vector<std::pair<int, const Lesson*>> scored;
    for (auto* l : course.allLessons())
    {
        if (l->id == lessonId) continue;
        auto t = (l->title + " " + textOf (*l)).toLowerCase();
        int score = 0;
        for (auto& w : words) if (w.length() >= 4 && t.contains (w)) ++score;
        if (score > 0) scored.push_back ({ score, l });
    }
    std::stable_sort (scored.begin(), scored.end(), [] (auto& a, auto& b) { return a.first > b.first; });

    juce::Array<juce::var> context;
    if (auto* current = course.lesson (lessonId)) context.add (item (*current));
    for (size_t i = 0; i < scored.size() && context.size() < 4; ++i) context.add (item (*scored[i].second));

    juce::Array<juce::var> hist;
    auto start = history.size() > 6 ? history.size() - 6 : 0;
    for (auto i = start; i < history.size(); ++i)
    {
        auto* h = new juce::DynamicObject();
        h->setProperty ("role", history[i].role); h->setProperty ("text", history[i].text);
        hist.add (juce::var (h));
    }
    auto* machine = new juce::DynamicObject();
    machine->setProperty ("id", course.id); machine->setProperty ("name", course.name);
    auto* req = new juce::DynamicObject();
    req->setProperty ("machine", juce::var (machine));
    if (auto* current = course.lesson (lessonId))
    {
        auto* les = new juce::DynamicObject();
        les->setProperty ("id", current->id); les->setProperty ("title", current->title);
        req->setProperty ("lesson", juce::var (les));
    }
    req->setProperty ("level", progress.level (course));
    req->setProperty ("context", context);
    req->setProperty ("history", hist);
    req->setProperty ("message", message.trim());
    return juce::var (req);
}

void Services::ask (const juce::String& courseId, const juce::String& lessonId, const juce::String& message)
{
    auto* course = catalog().course (courseId);
    if (course == nullptr || message.trim().isEmpty() || askPending || ! signedIn()) return;
    auto body = buildRequest (*course, local[courseId], lessonId, message, chats[courseId]);
    chats[courseId].push_back ({ "user", message.trim() });
    askPending = true;
    sendChangeMessage();
    auto tok = token;
    juce::WeakReference<Services> self (this);
    run ([this, self, body, tok, courseId] {
        auto r = api.call ("POST", "/v1/plugin/assistant", body, tok);
        juce::MessageManager::callAsync ([self, r, courseId] {
            auto* s = self.get();
            if (s == nullptr) return;
            s->askPending = false;
            if (r.ok()) s->chats[courseId].push_back ({ "assistant", r.json["reply"].toString() });
            else
            {
                if (r.errorCode() == "premium_required") s->isPremium = false;
                s->chats[courseId].push_back ({ "error", r.message() });
            }
            s->sendChangeMessage();
        });
    });
}
} // namespace lma
