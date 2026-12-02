#include "PluginEditor.h"
#include "Text.h"

using namespace lma;

// ---- Liste des leçons ----

LessonList::LessonList (Services& s) : services (s)
{
    setModel (this);
    setRowHeight (34);
    setColour (juce::ListBox::backgroundColourId, Theme::surface);
    setTitle (fr ("Leçons du cours"));
}

void LessonList::setCourse (const Course& c, const juce::String& sel)
{
    course = &c;
    selected = sel;
    rows.clear();
    for (auto& m : c.modules)
    {
        rows.push_back ({ true, &m, nullptr });
        for (auto& l : m.lessons) rows.push_back ({ false, &m, &l });
    }
    updateContent();
    for (size_t i = 0; i < rows.size(); ++i)
        if (rows[i].lesson && rows[i].lesson->id == sel) { selectRow ((int) i, true, true); scrollToEnsureRowIsOnscreen ((int) i); }
    repaint();
}

juce::String LessonList::getNameForRow (int row)
{
    if (row < 0 || row >= (int) rows.size()) return {};
    auto& r = rows[(size_t) row];
    return r.header ? fr ("Module ") + juce::String (r.module->number) + " : " + r.module->title : r.lesson->title;
}

void LessonList::paintListBoxItem (int row, juce::Graphics& g, int w, int h, bool)
{
    if (row < 0 || row >= (int) rows.size() || course == nullptr) return;
    auto& r = rows[(size_t) row];
    auto& p = services.progress (course->id);
    if (r.header)
    {
        int done = 0;
        for (auto& l : r.module->lessons) done += p.lessons.count (l.id) ? 1 : 0;
        g.setColour (Theme::magenta);
        g.setFont (Theme::font (12.0f, true));
        g.drawText (fr ("MODULE ") + juce::String (r.module->number), 14, 4, w - 60, 14, juce::Justification::left);
        g.setColour (Theme::textSecondary);
        g.drawText (juce::String (done) + "/" + juce::String ((int) r.module->lessons.size()), w - 50, 4, 38, 14, juce::Justification::right);
        g.setColour (Theme::text);
        g.setFont (Theme::font (13.0f, true));
        g.drawText (r.module->title, 14, 17, w - 26, 16, juce::Justification::left, true);
        return;
    }
    auto isSel = r.lesson->id == selected;
    if (isSel) { g.setColour (Theme::magentaContainer); g.fillRoundedRectangle (6.0f, 2.0f, (float) w - 12.0f, (float) h - 4.0f, 8.0f); }
    auto done = p.lessons.count (r.lesson->id) > 0;
    g.setColour (done ? Theme::acid : Theme::outline);
    g.setFont (Theme::font (14.0f, true));
    g.drawText (done ? juce::String::fromUTF8 ("✓") : juce::String::fromUTF8 ("○"), 16, 0, 18, h, juce::Justification::centred);
    g.setColour (isSel ? Theme::text : Theme::textSecondary);
    g.setFont (Theme::font (14.0f));
    g.drawText (r.lesson->title, 40, 0, w - 50, h, juce::Justification::centredLeft, true);
}

void LessonList::choose (int row)
{
    if (row < 0 || row >= (int) rows.size()) return;
    auto& r = rows[(size_t) row];
    auto* lesson = r.lesson ? r.lesson : (r.module->lessons.empty() ? nullptr : &r.module->lessons.front());
    if (lesson && onSelect) onSelect (lesson->id);
}

// ---- Éditeur ----

LmaEditor::LmaEditor (LmaProcessor& p)
    : AudioProcessorEditor (p), proc (p), services (*p.services), list (services), lessonView (services), quizView (services),
      assistantView (services), loginView (services)
{
    setLookAndFeel (&lnf);
    for (auto& c : services.catalog().courses) courseBox.addItem (c.name, courseBox.getNumItems() + 1);
    courseBox.setTitle (fr ("Cours"));
    courseBox.onChange = [this] {
        auto& c = services.catalog().courses[(size_t) juce::jmax (0, courseBox.getSelectedItemIndex())];
        if (c.id == proc.courseId) return;
        proc.courseId = c.id;
        proc.lessonId = c.modules.front().lessons.front().id;
        openLesson (proc.lessonId);
    };
    for (auto* l : { &hostLabel, &syncLabel })
    {
        l->setColour (juce::Label::textColourId, Theme::textSecondary);
        l->setFont (Theme::font (13.0f));
    }
    hostLabel.setJustificationType (juce::Justification::centredRight);
    tabLesson.setButtonText (fr ("Leçon"));
    tabQuiz.setButtonText (fr ("Quiz"));
    tabAssistant.setButtonText (fr ("Assistant IA"));
    finalQuizButton.setButtonText (fr ("Quiz final du module"));
    reviewButton.setButtonText (fr ("Réviser mes erreurs"));
    tabLesson.onClick = [this] { showTab (Tab::lesson); };
    tabQuiz.onClick = [this] { startQuiz (QuizView::Kind::lesson); };
    tabAssistant.onClick = [this] { showTab (Tab::assistant); };
    finalQuizButton.onClick = [this] { startQuiz (QuizView::Kind::final); };
    reviewButton.onClick = [this] { startQuiz (QuizView::Kind::review); };
    accountButton.onClick = [this] {
        if (! services.signedIn()) { showLogin (true); return; }
        juce::PopupMenu m;
        m.addItem (1, fr ("Synchroniser maintenant"));
        m.addItem (2, fr ("Gérer mon abonnement sur le site"));
        m.addSeparator();
        m.addItem (3, fr ("Se déconnecter"));
        m.showMenuAsync (juce::PopupMenu::Options().withTargetComponent (accountButton), [this] (int r) {
            if (r == 1) services.syncAll();
            if (r == 2) juce::URL (services.siteUrl ("/abonnement")).launchInDefaultBrowser();
            if (r == 3) services.logout();
        });
    };
    list.onSelect = [this] (const juce::String& id) { openLesson (id); };
    lessonView.onOpenLesson = [this] (const juce::String& id) { openLesson (id); };
    lessonView.onOpenQuiz = [this] { startQuiz (QuizView::Kind::lesson); };
    lessonView.onAskAssistant = [this] { showTab (Tab::assistant); };
    quizView.onBackToLesson = [this] { showTab (Tab::lesson); };
    assistantView.onLogin = [this] { showLogin (true); };
    loginView.onClose = [this] { showLogin (false); };

    for (juce::Component* c : std::initializer_list<juce::Component*> { &courseBox, &hostLabel, &syncLabel, &accountButton, &tabLesson, &tabQuiz,
                                                                         &tabAssistant, &finalQuizButton, &reviewButton, &list, &lessonView,
                                                                         &quizView, &assistantView })
        addAndMakeVisible (c);
    addChildComponent (loginView);

    services.addChangeListener (this);
    setResizable (true, true);
    setResizeLimits (760, 520, 1800, 1300);
    setSize (1040, 700);
    openLesson (proc.lessonId);
    refresh();
    startTimerHz (8);
}

LmaEditor::~LmaEditor()
{
    services.removeChangeListener (this);
    setLookAndFeel (nullptr);
}

const Course& LmaEditor::course() const { return *services.catalog().course (proc.courseId); }

void LmaEditor::openLesson (const juce::String& lessonId)
{
    auto& c = course();
    auto* l = c.lesson (lessonId);
    if (l == nullptr) l = c.allLessons().front();
    proc.lessonId = l->id;
    for (size_t i = 0; i < services.catalog().courses.size(); ++i)
        if (services.catalog().courses[i].id == c.id) courseBox.setSelectedItemIndex ((int) i, juce::dontSendNotification);
    list.setCourse (c, l->id);
    lessonView.show (c, *l);
    assistantView.show (c, l->id);
    if (tab == Tab::quiz) tab = Tab::lesson;
    showTab (tab);
}

void LmaEditor::startQuiz (QuizView::Kind k)
{
    quizView.start (course(), k, proc.lessonId);
    showTab (Tab::quiz);
}

void LmaEditor::showTab (Tab t)
{
    tab = t;
    lessonView.setVisible (t == Tab::lesson);
    quizView.setVisible (t == Tab::quiz);
    assistantView.setVisible (t == Tab::assistant);
    tabLesson.setToggleState (t == Tab::lesson, juce::dontSendNotification);
    tabQuiz.setToggleState (t == Tab::quiz, juce::dontSendNotification);
    tabAssistant.setToggleState (t == Tab::assistant, juce::dontSendNotification);
    if (t == Tab::assistant) assistantView.refresh();
}

void LmaEditor::showLogin (bool visible)
{
    loginView.refresh();
    loginView.setVisible (visible);
    if (visible) loginView.toFront (true);
}

void LmaEditor::refresh()
{
    auto& c = course();
    if (auto* l = c.lesson (proc.lessonId))
    {
        list.setCourse (c, l->id);
        lessonView.show (c, *l);
    }
    assistantView.refresh();
    if (loginView.isVisible())
    {
        if (services.signedIn()) showLogin (false); else loginView.refresh();
    }
    juce::String acc = services.signedIn() ? services.pseudo() + (services.premium() ? fr (" · Premium") : fr (" · Gratuit"))
                                           : fr ("Se connecter");
    accountButton.setButtonText (services.busy() ? acc + fr (" …") : acc);
    tabAssistant.setButtonText (services.premium() ? fr ("Assistant IA") : fr ("Assistant IA · Premium"));
    auto& p = services.progress (c.id);
    reviewButton.setEnabled (! p.wrongQuestions.empty());
    reviewButton.setButtonText (p.wrongQuestions.empty() ? fr ("Réviser mes erreurs")
                                                         : fr ("Réviser mes erreurs (") + juce::String ((int) p.wrongQuestions.size()) + ")");
    auto done = p.lessonsDone (c);
    juce::String line = plural (done, "leçon terminée", "leçons terminées") + fr (" sur ") + juce::String ((int) c.allLessons().size());
    if (services.lastSync().isNotEmpty()) line << fr (" · ") << services.lastSync();
    else if (! services.signedIn()) line << fr (" · progression enregistrée sur cet ordinateur");
    syncLabel.setText (line, juce::dontSendNotification);
    resized();
    repaint();
}

void LmaEditor::timerCallback()
{
    auto h = proc.hostInfo();
    juce::String t;
    if (! h.known) t = fr ("Tempo d'Ableton : en attente de lecture");
    else
    {
        t << fr ("Ableton : ") << juce::String (h.bpm, 1).replace (".", ",") << " BPM · " << h.num << "/" << h.den << fr (" · ")
          << (h.playing ? fr ("lecture") : fr ("arrêt"));
    }
    if (hostLabel.getText() != t) hostLabel.setText (t, juce::dontSendNotification);
}

void LmaEditor::paint (juce::Graphics& g)
{
    g.fillAll (Theme::night);
    auto header = getLocalBounds().removeFromTop (64);
    g.setColour (Theme::surface);
    g.fillRect (header);
    g.setColour (Theme::magenta);
    g.setFont (Theme::font (19.0f, true));
    g.drawText (fr ("Live Machine"), 18, 10, 200, 24, juce::Justification::left);
    g.setColour (Theme::textSecondary);
    g.setFont (Theme::font (13.0f, true));
    g.drawText (upper (fr ("Academy · Ableton Live")), 18, 34, 220, 18, juce::Justification::left);
    g.setColour (Theme::outline.withAlpha (0.6f));
    g.drawHorizontalLine (64, 0.0f, (float) getWidth());
}

void LmaEditor::resized()
{
    auto r = getLocalBounds();
    auto header = r.removeFromTop (64).reduced (14, 13);
    header.removeFromLeft (220);
    accountButton.setBounds (header.removeFromRight (juce::jmin (240, juce::jmax (150, (int) juce::GlyphArrangement::getStringWidth (Theme::font (14.0f, true), accountButton.getButtonText()) + 40))));
    header.removeFromRight (12);
    courseBox.setBounds (header.removeFromLeft (220));
    header.removeFromLeft (12);
    hostLabel.setBounds (header);

    auto side = r.removeFromLeft (juce::jlimit (240, 320, getWidth() / 4));
    auto sideButtons = side.removeFromBottom (96).reduced (10, 8);
    finalQuizButton.setBounds (sideButtons.removeFromTop (38)); sideButtons.removeFromTop (6);
    reviewButton.setBounds (sideButtons.removeFromTop (38));
    list.setBounds (side);

    auto tabs = r.removeFromTop (54).reduced (20, 8);
    tabLesson.setBounds (tabs.removeFromLeft (110)); tabs.removeFromLeft (8);
    tabQuiz.setBounds (tabs.removeFromLeft (100)); tabs.removeFromLeft (8);
    tabAssistant.setBounds (tabs.removeFromLeft (200));
    syncLabel.setBounds (r.removeFromBottom (28).reduced (20, 4));
    auto content = r.reduced (20, 0);
    lessonView.setBounds (content);
    quizView.setBounds (content);
    assistantView.setBounds (r);
    loginView.setBounds (getLocalBounds());
}
