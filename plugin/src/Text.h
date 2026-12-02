#pragma once
#include <juce_core/juce_core.h>

namespace lma
{
/** Chaîne française (UTF-8) : tous les textes accentués passent par ici. */
inline juce::String fr (const char* utf8) { return juce::String::fromUTF8 (utf8); }

/** Majuscules françaises (accents compris : « à » → « À »), indépendantes de la langue du système. */
inline juce::String upper (const juce::String& s)
{
    static const juce::String lower = juce::String::fromUTF8 ("àâäçéèêëîïôöùûüÿœæ"), up = juce::String::fromUTF8 ("ÀÂÄÇÉÈÊËÎÏÔÖÙÛÜŸŒÆ");
    juce::String out;
    for (auto c : s)
    {
        auto i = lower.indexOfChar (c);
        out += i >= 0 ? up[i] : juce::CharacterFunctions::toUpperCase (c);
    }
    return out;
}

/** Accord du nombre : « 1 leçon », « 3 leçons » (0 et 1 au singulier). */
inline juce::String plural (int n, const char* one, const char* many)
{
    return juce::String (n) + " " + fr (n > 1 ? many : one);
}
} // namespace lma
