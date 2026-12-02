#include "Api.h"
#include "Text.h"

namespace lma
{
juce::String HttpResult::message() const
{
    if (offline()) return fr ("Pas de connexion au serveur. Les cours restent disponibles hors ligne.");
    auto m = json["error"]["message"].toString();
    if (m.isNotEmpty()) return m; // messages du serveur : déjà en français et sans détail technique
    if (status == 401) return fr ("Session expirée : reconnecte-toi.");
    if (status >= 500) return fr ("Serveur momentanément indisponible, réessaie.");
    return fr ("La demande n'a pas abouti, réessaie.");
}

Api::Api (juce::String baseUrl) : base (baseUrl.trimCharactersAtEnd ("/")) {}

HttpResult Api::call (const juce::String& method, const juce::String& path, const juce::var& body, const juce::String& token) const
{
    HttpResult r;
    if (! configured()) return r;
    juce::URL u (base + path);
    juce::String headers = "Accept: application/json\r\n";
    if (token.isNotEmpty()) headers << "Authorization: Bearer " << token << "\r\n";
    auto handling = juce::URL::ParameterHandling::inAddress;
    if (! body.isVoid())
    {
        u = u.withPOSTData (juce::JSON::toString (body, true));
        headers << "Content-Type: application/json; charset=utf-8\r\n";
        handling = juce::URL::ParameterHandling::inPostData;
    }
    int status = 0;
    auto options = juce::URL::InputStreamOptions (handling)
                       .withExtraHeaders (headers)
                       .withConnectionTimeoutMs (20000)
                       .withStatusCode (&status)
                       .withHttpRequestCmd (method);
    if (auto stream = u.createInputStream (options))
    {
        auto text = stream->readEntireStreamAsString();
        r.status = status;
        r.json = juce::JSON::parse (text);
    }
    return r;
}
} // namespace lma
