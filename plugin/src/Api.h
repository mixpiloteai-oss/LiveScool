#pragma once
#include <juce_core/juce_core.h>

namespace lma
{
/** Réponse HTTP du serveur Live Machine Academy. */
struct HttpResult
{
    int status = 0;          // 0 = pas de réponse (hors ligne)
    juce::var json;
    bool ok() const { return status >= 200 && status < 300; }
    bool offline() const { return status == 0; }
    juce::String errorCode() const { return json["error"]["code"].toString(); }
    /** Message lisible en français (jamais de détail technique). */
    juce::String message() const;
};

/** Client HTTP minimal (appels bloquants : à lancer hors du fil de l'interface). */
class Api
{
public:
    explicit Api (juce::String baseUrl);
    bool configured() const { return base.isNotEmpty(); }
    juce::String url (const juce::String& path) const { return base + path; }
    HttpResult call (const juce::String& method, const juce::String& path, const juce::var& body = {}, const juce::String& token = {}) const;

private:
    juce::String base;
};
} // namespace lma
