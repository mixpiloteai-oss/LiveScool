#pragma once
#include <juce_events/juce_events.h>
#include "Api.h"
#include "Course.h"
#include "Progress.h"

namespace lma
{
struct ChatMessage { juce::String role, text; };

/**
 * État partagé par toutes les instances du plugin ouvertes dans Ableton : compte, statut Premium (décidé par le serveur),
 * progression de chaque cours (fichier local + copie du compte), assistant. Les appels réseau tournent en arrière-plan ;
 * les résultats reviennent sur le fil de l'interface et déclenchent un message de changement.
 */
class Services : public juce::ChangeBroadcaster, private juce::Timer
{
public:
    Services();
    ~Services() override;

    const Catalog& catalog() const { return Catalog::embedded(); }
    bool online() const { return api.configured(); }
    juce::String siteUrl (const juce::String& path) const { return api.url (path); }

    // Compte
    bool signedIn() const { return token.isNotEmpty(); }
    juce::String pseudo() const { return userPseudo; }
    bool premium() const { return isPremium; }
    juce::int64 premiumUntil() const { return premiumUntilMs; }
    bool busy() const { return pending > 0; }
    juce::String status() const { return statusText; }
    void login (const juce::String& email, const juce::String& password);
    void logout();
    void refreshAccount();

    // Progression
    const Progress& progress (const juce::String& courseId);
    void update (const juce::String& courseId, const std::function<void (Progress&)>& change);
    void syncAll();
    juce::String lastSync() const { return lastSyncText; }

    // Assistant (Premium, vérifié par le serveur)
    const std::vector<ChatMessage>& chat (const juce::String& courseId) { return chats[courseId]; }
    void ask (const juce::String& courseId, const juce::String& lessonId, const juce::String& message);
    bool asking() const { return askPending; }
    void clearChat (const juce::String& courseId) { chats[courseId].clear(); sendChangeMessage(); }

    /** Contexte envoyé à l'assistant : la leçon ouverte puis les leçons les plus proches de la question. */
    static juce::var buildRequest (const Course& course, const Progress& progress, const juce::String& lessonId,
                                   const juce::String& message, const std::vector<ChatMessage>& history);

    juce::File dataDir() const { return dir; }
   #if LMA_TESTS
    juce::String tokenForTests() const { return token; }
    HttpResult callForTests (const juce::String& m, const juce::String& path) const { return api.call (m, path, {}, token); }
   #endif

private:
    void timerCallback() override;
    void run (std::function<void()> job);
    void loadLocal();
    void saveLocal (const juce::String& courseId);
    void saveSession();
    void clearSession (const juce::String& why);
    void syncCourse (const juce::String& courseId, const juce::String& tok);

    Api api;
    juce::File dir;
    juce::String token, userPseudo, userEmail, statusText, lastSyncText;
    bool isPremium = false, askPending = false;
    juce::int64 premiumUntilMs = 0;
    std::atomic<int> pending { 0 };
    std::map<juce::String, Progress> local;
    std::map<juce::String, std::vector<ChatMessage>> chats;
    std::set<juce::String> dirty;
    juce::ThreadPool pool { 2 };

    JUCE_DECLARE_WEAK_REFERENCEABLE (Services)
    JUCE_DECLARE_NON_COPYABLE (Services)
};
} // namespace lma
