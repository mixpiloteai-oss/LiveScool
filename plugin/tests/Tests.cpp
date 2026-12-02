// Tests du plugin (sans hôte) : cours embarqué, progression compatible avec l'appli, contexte de l'assistant,
// échanges avec un serveur de recette (si LMA_PLUGIN_SERVER est défini) et captures PNG de l'interface.
//   LmaPluginTests [dossier_captures]
#include "../src/PluginEditor.h"
#include "../src/Text.h"
#include <iostream>

using namespace lma;

namespace
{
int failures = 0, checks = 0;
void check (bool ok, const juce::String& what)
{
    ++checks;
    if (! ok) { ++failures; std::cout << "ECHEC  " << what << std::endl; }
}

void pump (int ms)
{
    auto end = juce::Time::getMillisecondCounter() + (juce::uint32) ms;
    while (juce::Time::getMillisecondCounter() < end) juce::MessageManager::getInstance()->runDispatchLoopUntil (20);
}

template <typename Cond> bool waitFor (Cond cond, int ms)
{
    auto end = juce::Time::getMillisecondCounter() + (juce::uint32) ms;
    while (juce::Time::getMillisecondCounter() < end) { if (cond()) return true; pump (50); }
    return cond();
}

void testCatalog()
{
    auto& cat = Catalog::embedded();
    check (cat.courses.size() == 2, "deux cours Ableton embarqués");
    for (auto& c : cat.courses)
    {
        auto prefix = c.id == "ableton-live-12" ? "abl12-" : "abl11-";
        auto lessons = c.allLessons();
        check (c.modules.size() == 9, c.id + " : 9 modules");
        check (lessons.size() == 27, c.id + " : 27 leçons");
        std::set<juce::String> ids;
        for (auto* l : lessons)
        {
            check (l->id.startsWith (prefix), l->id + " : préfixe de l'appli");
            check (ids.insert (l->id).second, l->id + " : identifiant unique");
            check (! l->quiz.empty() && ! l->refs.isEmpty(), l->id + " : quiz et sources");
            check (l->objective.isNotEmpty() && l->explanation.isNotEmpty(), l->id + " : objectif et explication");
            for (auto& ctl : l->controls) check (ctl.ref.isNotEmpty(), l->id + " : commande « " + ctl.name + " » sourcée");
        }
        check (c.neighbour (lessons.front()->id, -1) == nullptr && c.neighbour (lessons.front()->id, 1) == lessons[1], c.id + " : navigation");
        check (c.modules.front().finalQuizId == "final-" + c.modules.front().id, c.id + " : identifiant du quiz final");
    }
    std::cout << "Cours : " << cat.courses[0].name << " et " << cat.courses[1].name << " (version " << cat.version << ")" << std::endl;
}

void testProgress()
{
    // Copie produite par l'appli Android (ProgressMerge.toSnapshot) : relue à l'identique.
    auto fromApp = juce::JSON::parse (juce::String (R"({"completedLessons":["abl12-m1-l1"],"completedExercises":["abl12-m1-l1-ex"],
        "bestQuizScores":{"abl12-m1-l1":"3/4","final-abl12-m1":"bad"},"wrongQuestions":["abl12-m1-l1-q2"],
        "completedSteps":["abl12-m1-l1#0"],"completedChallenges":[]})"));
    auto p = Progress::fromSnapshot (fromApp);
    check (p.lessons.count ("abl12-m1-l1") == 1 && p.stepDone ("abl12-m1-l1", 0), "lecture du format de l'appli");
    check (p.scores.size() == 1 && p.scores["abl12-m1-l1"].correct == 3, "scores valides seulement");
    check (Progress::fromSnapshot (p.toSnapshot()) == p, "aller-retour JSON");
    check (juce::JSON::toString (p.toSnapshot(), true).contains ("\"3/4\""), "score au format « bonnes/total »");

    Progress b;
    b.lessons.insert ("abl12-m1-l2");
    b.recordScore ("abl12-m1-l1", { 4, 4 });
    auto m = Progress::merge (p, b);
    check (m.lessons.size() == 2, "fusion : union des leçons");
    check (m.scores["abl12-m1-l1"].correct == 4, "fusion : meilleur score");
    m.recordScore ("abl12-m1-l1", { 1, 4 });
    check (m.scores["abl12-m1-l1"].correct == 4, "un score plus faible ne remplace pas le meilleur");
    m.recordAnswer ("abl12-m1-l1-q2", true);
    check (m.wrongQuestions.empty(), "une question réussie sort de la révision");
    check (Progress().level (*Catalog::embedded().course ("ableton-live-12")) == fr ("débutant"), "niveau débutant");
}

void testAssistantRequest()
{
    auto& c = *Catalog::embedded().course ("ableton-live-12");
    auto& l = *c.allLessons()[3];
    std::vector<ChatMessage> hist;
    for (int i = 0; i < 9; ++i) hist.push_back ({ "user", "message " + juce::String (i) });
    auto req = Services::buildRequest (c, Progress(), l.id, "Comment régler le tempo et la quantification ?", hist);
    auto* ctx = req["context"].getArray();
    check (ctx != nullptr && ctx->size() >= 1 && ctx->size() <= 4, "contexte : 1 à 4 extraits");
    check (ctx != nullptr && (*ctx)[0]["title"].toString() == l.title, "contexte : la leçon ouverte d'abord");
    check (ctx != nullptr && (*ctx)[0]["text"].toString().length() <= 650, "extraits limités à 650 caractères");
    check (req["history"].getArray()->size() == 6, "historique limité à 6 messages");
    check (req["machine"]["id"].toString() == "ableton-live-12" && req["lesson"]["id"].toString() == l.id, "machine et leçon envoyées");
}

void testServer (Services& s)
{
    if (! s.online()) { std::cout << "Serveur de recette : non défini (LMA_PLUGIN_SERVER), échanges réseau non testés" << std::endl; return; }
    std::cout << "Serveur de recette : " << s.siteUrl ("") << std::endl;
    auto email = juce::SystemStats::getEnvironmentVariable ("LMA_TEST_EMAIL", "plugin@recette.test");
    auto pass = juce::SystemStats::getEnvironmentVariable ("LMA_TEST_PASSWORD", "recette123");
    s.login (email, "mauvais-mot-de-passe1");
    check (waitFor ([&] { return ! s.busy() && s.status().isNotEmpty() && s.status() != fr ("Connexion…"); }, 15000) && ! s.signedIn(), "connexion refusée avec un mauvais mot de passe");
    s.login (email, pass);
    check (waitFor ([&] { return s.signedIn() && ! s.busy(); }, 20000), "connexion au compte");
    check (! s.premium(), "compte gratuit : pas Premium (décidé par le serveur)");
    s.update ("ableton-live-12", [] (Progress& p) { p.lessons.insert ("abl12-m1-l1"); p.recordScore ("abl12-m1-l1", { 4, 4 }); });
    s.syncAll();
    check (waitFor ([&] { return ! s.busy() && s.lastSync().contains (fr ("synchronisée")); }, 20000), "progression envoyée au compte");
    s.ask ("ableton-live-12", "abl12-m1-l1", "Comment ouvrir le navigateur ?");
    check (waitFor ([&] { return ! s.asking(); }, 20000), "réponse de l'assistant reçue");
    auto& chat = s.chat ("ableton-live-12");
    check (! chat.empty() && chat.back().role == "error" && chat.back().text.contains ("Premium"), "assistant refusé sans Premium");

    // La progression envoyée est bien sur le compte (lue directement sur le serveur).
    auto stored = s.callForTests ("GET", "/v1/sync/progress?machineId=ableton-live-12");
    auto remote = Progress::fromSnapshot (stored.json["data"]);
    check (stored.ok() && remote.lessons.count ("abl12-m1-l1") == 1 && remote.scores["abl12-m1-l1"].correct == 4, "progression lue sur le serveur");

    // Compte Premium (mois offerts) : l'assistant répond.
    auto premiumEmail = juce::SystemStats::getEnvironmentVariable ("LMA_TEST_PREMIUM_EMAIL", {});
    if (premiumEmail.isEmpty()) { std::cout << "Compte Premium de recette non fourni : réponse de l'assistant non testée" << std::endl; return; }
    s.logout();
    check (! s.signedIn(), "déconnexion");
    s.login (premiumEmail, pass);
    check (waitFor ([&] { return s.signedIn() && s.premium() && ! s.busy(); }, 20000), "compte Premium reconnu (vérifié par le serveur)");
    s.clearChat ("ableton-live-12");
    s.ask ("ableton-live-12", "abl12-m1-l1", "Comment ouvrir le navigateur ?");
    check (waitFor ([&] { return ! s.asking(); }, 20000), "réponse Premium reçue");
    auto& chat2 = s.chat ("ableton-live-12");
    check (chat2.size() == 2 && chat2.back().role == "assistant" && chat2.back().text.contains ("recette"), "l'assistant répond au membre Premium");
}

void snapshot (juce::Component& c, const juce::File& file)
{
    auto img = c.createComponentSnapshot (c.getLocalBounds(), true, 1.0f);
    file.deleteFile();
    juce::FileOutputStream out (file);
    juce::PNGImageFormat().writeImageToStream (img, out);
}

void testEditor (const juce::File& outDir)
{
    LmaProcessor proc;
    proc.setPlayConfigDetails (2, 2, 48000.0, 512);
    juce::AudioBuffer<float> buf (2, 512);
    juce::MidiBuffer midi;
    for (int i = 0; i < 512; ++i) { buf.setSample (0, i, 0.25f); buf.setSample (1, i, -0.25f); }
    proc.processBlock (buf, midi);
    check (juce::exactlyEqual (buf.getSample (0, 10), 0.25f) && juce::exactlyEqual (buf.getSample (1, 10), -0.25f), "le son traverse sans modification");

    // État du projet : cours et leçon retrouvés à la réouverture.
    proc.courseId = "ableton-live-11";
    proc.lessonId = Catalog::embedded().course ("ableton-live-11")->allLessons()[4]->id;
    juce::MemoryBlock state;
    proc.getStateInformation (state);
    LmaProcessor other;
    other.setStateInformation (state.getData(), (int) state.getSize());
    check (other.courseId == proc.courseId && other.lessonId == proc.lessonId, "cours et leçon gardés dans le projet");

    if (outDir == juce::File()) return;
    outDir.createDirectory();
    for (auto courseId : { "ableton-live-12", "ableton-live-11" })
    {
        LmaProcessor p;
        p.courseId = courseId;
        p.lessonId = Catalog::embedded().course (courseId)->allLessons()[1]->id;
        std::unique_ptr<LmaEditor> ed (dynamic_cast<LmaEditor*> (p.createEditor()));
        auto tag = juce::String (courseId).fromLastOccurrenceOf ("-", false, false);
        for (auto [w, h] : { std::pair { 1040, 700 }, std::pair { 760, 520 }, std::pair { 1500, 950 } })
        {
            ed->setSize (w, h);
            pump (150);
            auto base = "live" + tag + "-" + juce::String (w) + "x" + juce::String (h);
            ed->showTab (LmaEditor::Tab::lesson); pump (100); snapshot (*ed, outDir.getChildFile (base + "-lecon.png"));
            ed->startQuizForTests (QuizView::Kind::lesson); pump (100); snapshot (*ed, outDir.getChildFile (base + "-quiz.png"));
            ed->showTab (LmaEditor::Tab::assistant); pump (100); snapshot (*ed, outDir.getChildFile (base + "-assistant.png"));
            if (w == 1040) { ed->openLoginForTests(); pump (100); snapshot (*ed, outDir.getChildFile (base + "-connexion.png")); }
            ed.reset (dynamic_cast<LmaEditor*> (p.createEditor()));
        }
    }
    std::cout << "Captures : " << outDir.findChildFiles (juce::File::findFiles, false, "*.png").size() << " dans " << outDir.getFullPathName() << std::endl;
}
} // namespace

int main (int argc, char* argv[])
{
    auto tmp = juce::File::getSpecialLocation (juce::File::tempDirectory).getChildFile ("lma-plugin-tests-" + juce::String (juce::Time::currentTimeMillis()));
    tmp.createDirectory();
    if (juce::SystemStats::getEnvironmentVariable ("LMA_PLUGIN_DATA", {}).isEmpty())
       #if JUCE_WINDOWS
        _putenv_s ("LMA_PLUGIN_DATA", tmp.getFullPathName().toRawUTF8());
       #else
        setenv ("LMA_PLUGIN_DATA", tmp.getFullPathName().toRawUTF8(), 1);
       #endif
    juce::ScopedJuceInitialiser_GUI gui;
    try
    {
        testCatalog();
        testProgress();
        testAssistantRequest();
        {
            juce::SharedResourcePointer<Services> services;
            testServer (*services);
            testEditor (argc > 1 ? juce::File::getCurrentWorkingDirectory().getChildFile (argv[1]) : juce::File());
        }
    }
    catch (const std::exception& e) { ++failures; std::cout << "ECHEC  exception : " << e.what() << std::endl; }
    std::cout << (failures == 0 ? "RESULTAT : OK" : "RESULTAT : ECHEC") << " (" << checks - failures << "/" << checks << " vérifications)" << std::endl;
    tmp.deleteRecursively();
    return failures == 0 ? 0 : 1;
}
