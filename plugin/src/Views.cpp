#include "Views.h"
#include "Text.h"
#include <random>

namespace lma
{
juce::Font Theme::font (float height, bool bold)
{
    juce::Font f (juce::FontOptions { height });
    return bold ? f.boldened() : f;
}

// ---- Apparence ----

LookAndFeel::LookAndFeel()
{
    setColourScheme ({ Theme::night, Theme::surface, Theme::surfaceHigh, Theme::outline, Theme::text,
                       Theme::magenta, Theme::night, Theme::magenta, Theme::text });
    setColour (juce::TextButton::buttonColourId, Theme::surfaceHighest);
    setColour (juce::TextButton::buttonOnColourId, Theme::magenta);
    setColour (juce::TextButton::textColourOffId, Theme::text);
    setColour (juce::TextButton::textColourOnId, Theme::night);
    setColour (juce::TextEditor::backgroundColourId, Theme::surfaceHigh);
    setColour (juce::TextEditor::textColourId, Theme::text);
    setColour (juce::TextEditor::outlineColourId, Theme::outline);
    setColour (juce::TextEditor::focusedOutlineColourId, Theme::magenta);
    setColour (juce::TextEditor::highlightColourId, Theme::magentaContainer);
    setColour (juce::CaretComponent::caretColourId, Theme::magenta);
    setColour (juce::ComboBox::backgroundColourId, Theme::surfaceHigh);
    setColour (juce::ComboBox::outlineColourId, Theme::outline);
    setColour (juce::ComboBox::arrowColourId, Theme::magenta);
    setColour (juce::PopupMenu::backgroundColourId, Theme::surfaceHigh);
    setColour (juce::PopupMenu::highlightedBackgroundColourId, Theme::magentaContainer);
    setColour (juce::ScrollBar::thumbColourId, Theme::outline);
    setColour (juce::ListBox::backgroundColourId, Theme::surface);
}

void LookAndFeel::drawButtonBackground (juce::Graphics& g, juce::Button& b, const juce::Colour& colour, bool over, bool down)
{
    auto r = b.getLocalBounds().toFloat().reduced (0.5f);
    auto c = b.getToggleState() ? Theme::magenta : colour;
    if (! b.isEnabled()) c = c.withMultipliedAlpha (0.45f);
    else if (down) c = c.brighter (0.15f);
    else if (over) c = c.brighter (0.08f);
    g.setColour (c);
    g.fillRoundedRectangle (r, r.getHeight() / 2.0f);
    if (b.hasKeyboardFocus (true))
    {
        g.setColour (Theme::magentaLight);
        g.drawRoundedRectangle (r.reduced (1.0f), r.getHeight() / 2.0f, 2.0f);
    }
}

// ---- Texte ----

juce::AttributedString RichText::attributed (const Block& b)
{
    juce::AttributedString s;
    s.setWordWrap (juce::AttributedString::byWord);
    s.setLineSpacing (b.kind == Block::body || b.kind == Block::bullet ? 3.0f : 1.0f);
    switch (b.kind)
    {
        case Block::title: s.append (b.text, Theme::font (24.0f, true), Theme::text); break;
        case Block::eyebrow: s.append (upper (b.text), Theme::font (12.0f, true), Theme::magenta); break;
        case Block::strong: s.append (b.text, Theme::font (15.5f, true), Theme::text); break;
        case Block::small: s.append (b.text, Theme::font (13.0f), Theme::textSecondary); break;
        case Block::ref: s.append (b.text, Theme::font (13.0f), Theme::violet); break;
        case Block::bullet: s.append (fr ("•  ") + b.text, Theme::font (15.0f), Theme::text); break;
        case Block::error: s.append (b.text, Theme::font (14.5f), Theme::error); break;
        case Block::success: s.append (b.text, Theme::font (14.5f, true), Theme::acid); break;
        case Block::user: s.append (b.text, Theme::font (15.0f), Theme::text); break;
        case Block::assistant: s.append (b.text, Theme::font (15.0f), Theme::text); break;
        case Block::body: default: s.append (b.text, Theme::font (15.5f), Theme::text); break;
    }
    return s;
}

int RichText::heightFor (int width) const
{
    float y = 0.0f;
    for (auto& b : blocks)
    {
        juce::TextLayout tl;
        tl.createLayout (attributed (b), (float) juce::jmax (40, width - indent (b) * 2));
        y += tl.getHeight() + (b.kind == Block::user || b.kind == Block::assistant ? 20.0f : 6.0f);
    }
    return (int) std::ceil (y);
}

void RichText::paint (juce::Graphics& g)
{
    float y = 0.0f;
    auto w = (float) getWidth();
    for (auto& b : blocks)
    {
        juce::TextLayout tl;
        auto in = (float) indent (b);
        tl.createLayout (attributed (b), juce::jmax (40.0f, w - in * 2));
        if (b.kind == Block::user || b.kind == Block::assistant)
        {
            g.setColour (b.kind == Block::user ? Theme::magentaContainer : Theme::surfaceHighest);
            g.fillRoundedRectangle (0.0f, y, w, tl.getHeight() + 14.0f, 10.0f);
            tl.draw (g, { in, y + 7.0f, w - in * 2, tl.getHeight() });
            y += tl.getHeight() + 20.0f;
        }
        else
        {
            tl.draw (g, { in, y, w - in * 2, tl.getHeight() });
            y += tl.getHeight() + 6.0f;
        }
    }
}

// ---- Lignes cliquables ----

int ChoiceRow::heightFor (int width) const
{
    juce::AttributedString s;
    s.setWordWrap (juce::AttributedString::byWord);
    s.append (text, Theme::font (15.0f), Theme::text);
    juce::TextLayout tl;
    tl.createLayout (s, (float) juce::jmax (40, width - 48));
    return juce::jmax (40, (int) std::ceil (tl.getHeight()) + 18);
}

void ChoiceRow::paint (juce::Graphics& g)
{
    auto r = getLocalBounds().toFloat();
    auto bg = mark == Mark::correct ? Theme::acid.withAlpha (0.12f) : mark == Mark::wrong ? Theme::error.withAlpha (0.12f)
            : selected ? Theme::magentaContainer : Theme::surfaceHigh;
    g.setColour (bg);
    g.fillRoundedRectangle (r, 10.0f);
    if (hasKeyboardFocus (false)) { g.setColour (Theme::magentaLight); g.drawRoundedRectangle (r.reduced (1.0f), 10.0f, 2.0f); }

    auto box = juce::Rectangle<float> (14.0f, r.getCentreY() - 9.0f, 18.0f, 18.0f);
    auto accent = mark == Mark::correct ? Theme::acid : mark == Mark::wrong ? Theme::error : Theme::magenta;
    g.setColour (selected || mark != Mark::none ? accent : Theme::outline);
    if (style == Style::check)
    {
        g.drawRoundedRectangle (box, 4.0f, 2.0f);
        if (selected) { g.fillRoundedRectangle (box.reduced (4.0f), 2.0f); }
    }
    else
    {
        g.drawEllipse (box, 2.0f);
        if (selected) g.fillEllipse (box.reduced (5.0f));
    }
    juce::AttributedString s;
    s.setWordWrap (juce::AttributedString::byWord);
    auto colour = ! enabled && mark == Mark::none ? Theme::textSecondary : Theme::text;
    s.append (text, Theme::font (15.0f), style == Style::check && selected ? Theme::textSecondary : colour);
    juce::TextLayout tl;
    tl.createLayout (s, r.getWidth() - 48.0f);
    tl.draw (g, { 44.0f, (r.getHeight() - tl.getHeight()) / 2.0f, r.getWidth() - 48.0f, tl.getHeight() });
}

void ChoiceRow::fire()
{
    if (! enabled || ! onClick) return;
    auto cb = onClick;
    juce::Component::SafePointer<juce::Component> parent (getParentComponent());
    juce::MessageManager::callAsync ([cb, parent] { if (parent != nullptr) cb(); });
}

bool ChoiceRow::keyPressed (const juce::KeyPress& k)
{
    if (k == juce::KeyPress::spaceKey || k == juce::KeyPress::returnKey) { fire(); return true; }
    return false;
}

std::unique_ptr<juce::AccessibilityHandler> ChoiceRow::createAccessibilityHandler()
{
    auto role = style == Style::check ? juce::AccessibilityRole::toggleButton : juce::AccessibilityRole::radioButton;
    return std::make_unique<juce::AccessibilityHandler> (*this, role,
        juce::AccessibilityActions().addAction (juce::AccessibilityActionType::press, [this] { fire(); }));
}

// ---- Pile défilante ----

RichText* Stack::text (std::vector<Block> blocks, int gap)
{
    auto t = std::make_unique<RichText>();
    t->setBlocks (std::move (blocks));
    auto* raw = t.get();
    return add (std::move (t), gap, [raw] (int w) { return raw->heightFor (w); });
}

juce::TextButton* Stack::button (const juce::String& label, std::function<void()> click, int gap, int width)
{
    auto b = std::make_unique<juce::TextButton> (label);
    // Action différée : elle peut reconstruire la pile (et détruire ce bouton) sans risque.
    juce::Component::SafePointer<Stack> self (this);
    b->onClick = [self, click = std::move (click)] { juce::MessageManager::callAsync ([self, click] { if (self != nullptr) click(); }); };
    auto* raw = b.get();
    auto w = width > 0 ? width : juce::jmax (160, (int) juce::GlyphArrangement::getStringWidth (Theme::font (14.0f, true), label) + 40);
    auto* added = add (std::move (b), gap, [] (int) { return 38; });
    added->getProperties().set ("fixedWidth", w);
    return raw;
}

int Stack::layout (int width)
{
    int y = 0;
    int rowX = 0, rowH = 0;
    for (auto& it : items)
    {
        auto fixed = (int) it.c->getProperties().getWithDefault ("fixedWidth", 0);
        if (fixed > 0)
        {
            // Boutons côte à côte, renvoyés à la ligne s'ils ne tiennent pas.
            auto w = juce::jmin (fixed, width);
            if (rowX > 0 && rowX + w > width) { y += rowH + 8; rowX = 0; rowH = 0; }
            if (rowX == 0) y += it.gapBefore;
            it.c->setBounds (rowX, y, w, 38);
            rowX += w + 8;
            rowH = 38;
            continue;
        }
        if (rowX > 0) { y += rowH; rowX = 0; rowH = 0; }
        y += it.gapBefore;
        auto h = it.height (width);
        it.c->setBounds (0, y, width, h);
        y += h;
    }
    if (rowX > 0) y += rowH;
    return y + 24;
}

void Scroller::refreshLayout()
{
    auto w = juce::jmax (200, getMaximumVisibleWidth() - 8);
    auto h = stack.layout (w);
    stack.setSize (w, h);
}

// ---- Leçon ----

void LessonView::show (const Course& course, const Lesson& lesson)
{
    auto sameLesson = courseId == course.id && lessonId == lesson.id;
    auto scrollY = getViewPositionY();
    courseId = course.id;
    lessonId = lesson.id;
    auto& p = services.progress (course.id);
    auto* mod = course.moduleOf (lesson.id);
    auto& s = stack;
    s.clear();

    s.text ({ { Block::eyebrow, fr ("Module ") + juce::String (mod ? mod->number : 0) + fr (" · ") + (mod ? mod->title : juce::String()) },
              { Block::title, lesson.title },
              { Block::small, (lesson.minutes > 0 ? juce::String (lesson.minutes) + fr (" min · ") : juce::String())
                                  + fr ("Vérifié dans le ") + (lesson.refs.isEmpty() ? course.name : lesson.refs[0]) } }, 0);
    if (lesson.objective.isNotEmpty()) s.text ({ { Block::eyebrow, fr ("Objectif") }, { Block::body, lesson.objective } }, 18);
    if (lesson.explanation.isNotEmpty()) s.text ({ { Block::eyebrow, fr ("Explication") }, { Block::body, lesson.explanation } }, 18);
    if (! lesson.controls.empty())
    {
        std::vector<Block> b { { Block::eyebrow, fr ("Commandes à utiliser") } };
        for (auto& c : lesson.controls)
        {
            b.push_back ({ Block::strong, c.name });
            b.push_back ({ Block::body, c.role });
            if (c.ref.isNotEmpty()) b.push_back ({ Block::ref, c.ref });
        }
        s.text (std::move (b), 18);
    }
    if (! lesson.steps.isEmpty())
    {
        int done = 0;
        for (int i = 0; i < lesson.steps.size(); ++i) done += p.stepDone (lesson.id, i) ? 1 : 0;
        s.text ({ { Block::eyebrow, fr ("Dans Ableton, étape par étape · ") + juce::String (done) + "/" + juce::String (lesson.steps.size()) } }, 18);
        for (int i = 0; i < lesson.steps.size(); ++i)
        {
            auto row = std::make_unique<ChoiceRow> (ChoiceRow::Style::check, juce::String (i + 1) + ". " + lesson.steps[i]);
            row->selected = p.stepDone (lesson.id, i);
            auto cid = course.id, lid = lesson.id;
            row->onClick = [this, cid, lid, i] {
                services.update (cid, [&] (Progress& pr) {
                    auto key = Progress::stepKey (lid, i);
                    if (pr.steps.count (key)) pr.steps.erase (key); else pr.steps.insert (key);
                });
            };
            auto* raw = row.get();
            s.add (std::move (row), 6, [raw] (int w) { return raw->heightFor (w); });
        }
    }
    if (lesson.expected.isNotEmpty()) s.text ({ { Block::eyebrow, fr ("Résultat attendu") }, { Block::body, lesson.expected } }, 18);
    if (lesson.exercise)
    {
        auto& ex = *lesson.exercise;
        std::vector<Block> b { { Block::eyebrow, fr ("Exercice") }, { Block::strong, ex.title } };
        for (auto& i : ex.instructions) b.push_back ({ Block::bullet, i });
        b.push_back ({ Block::strong, fr ("Réussi si : ") + ex.success });
        if (ex.style.isNotEmpty()) b.push_back ({ Block::small, ex.style });
        s.text (std::move (b), 18);
        auto done = p.exercises.count (ex.id) > 0;
        auto cid = course.id, eid = ex.id;
        auto* bt = s.button (done ? fr ("Exercice validé ✓ (annuler)") : fr ("J'ai réussi l'exercice"), [this, cid, eid] {
            services.update (cid, [&] (Progress& pr) { if (pr.exercises.count (eid)) pr.exercises.erase (eid); else pr.exercises.insert (eid); });
        }, 8);
        bt->setToggleState (done, juce::dontSendNotification);
    }
    if (! lesson.mistakes.isEmpty())
    {
        std::vector<Block> b { { Block::eyebrow, fr ("Erreurs fréquentes") } };
        for (auto& m : lesson.mistakes) b.push_back ({ Block::bullet, m });
        s.text (std::move (b), 18);
    }
    if (! lesson.refs.isEmpty())
    {
        std::vector<Block> b { { Block::eyebrow, fr ("Sources") } };
        for (auto& r : lesson.refs) b.push_back ({ Block::ref, r });
        s.text (std::move (b), 18);
    }

    auto done = p.lessons.count (lesson.id) > 0;
    auto cid = course.id, lid = lesson.id;
    auto* finish = s.button (done ? fr ("Leçon terminée ✓") : fr ("Marquer la leçon comme terminée"), [this, cid, lid] {
        services.update (cid, [&] (Progress& pr) { if (pr.lessons.count (lid)) pr.lessons.erase (lid); else pr.lessons.insert (lid); });
    }, 24);
    finish->setToggleState (done, juce::dontSendNotification);
    if (! lesson.quiz.empty())
        s.button (fr ("Quiz de la leçon (") + plural ((int) lesson.quiz.size(), "question", "questions") + ")", [this] { if (onOpenQuiz) onOpenQuiz(); }, 24);
    s.button (fr ("Demander à l'assistant"), [this] { if (onAskAssistant) onAskAssistant(); }, 24);
    if (auto* prev = course.neighbour (lesson.id, -1))
    {
        auto id = prev->id;
        s.button (fr ("← Leçon précédente"), [this, id] { if (onOpenLesson) onOpenLesson (id); }, 12);
    }
    if (auto* next = course.neighbour (lesson.id, 1))
    {
        auto id = next->id;
        s.button (fr ("Leçon suivante →"), [this, id] { if (onOpenLesson) onOpenLesson (id); }, 12);
    }
    refreshLayout();
    setViewPosition (0, sameLesson ? scrollY : 0);
}

// ---- Quiz ----

void QuizView::start (const Course& c, Kind k, const juce::String& lesson)
{
    course = &c;
    kind = k;
    lessonId = lesson;
    questions.clear();
    if (k == Kind::lesson)
    {
        if (auto* l = c.lesson (lesson)) { questions = l->quiz; quizId = l->id; title = fr ("Quiz · ") + l->title; }
    }
    else if (k == Kind::final)
    {
        if (auto* m = c.moduleOf (lesson))
        {
            for (auto& l : m->lessons) questions.insert (questions.end(), l.quiz.begin(), l.quiz.end());
            std::shuffle (questions.begin(), questions.end(), std::mt19937 { (unsigned) juce::Time::currentTimeMillis() });
            if ((int) questions.size() > services.catalog().finalQuizSize) questions.resize ((size_t) services.catalog().finalQuizSize);
            quizId = m->finalQuizId;
            title = fr ("Quiz final · Module ") + juce::String (m->number) + fr (" · ") + m->title;
        }
    }
    else
    {
        auto& p = services.progress (c.id);
        for (auto* l : c.allLessons())
            for (auto& q : l->quiz)
                if (p.wrongQuestions.count (q.id) && questions.size() < 15) questions.push_back (q);
        quizId = {};
        title = fr ("Révision de tes erreurs");
    }
    answers.assign (questions.size(), -1);
    submitted = false;
    rebuild();
    setViewPosition (0, 0);
}

void QuizView::rebuild()
{
    auto& s = stack;
    s.clear();
    s.text ({ { Block::eyebrow, course ? course->name : juce::String() }, { Block::title, title } }, 0);
    if (questions.empty())
    {
        s.text ({ { Block::body, kind == Kind::review ? fr ("Aucune erreur à réviser. Les questions ratées dans les quiz apparaîtront ici.")
                                                      : fr ("Pas de question pour cette leçon.") } }, 16);
        s.button (fr ("Retour à la leçon"), [this] { if (onBackToLesson) onBackToLesson(); }, 16);
        refreshLayout();
        return;
    }
    int correct = 0;
    for (size_t i = 0; i < questions.size(); ++i) correct += answers[i] == questions[i].correct ? 1 : 0;
    for (size_t i = 0; i < questions.size(); ++i)
    {
        auto& q = questions[i];
        s.text ({ { Block::strong, juce::String ((int) i + 1) + ". " + q.prompt } }, 22);
        for (int o = 0; o < q.options.size(); ++o)
        {
            auto row = std::make_unique<ChoiceRow> (ChoiceRow::Style::radio, q.options[o]);
            row->selected = answers[i] == o;
            row->enabled = ! submitted;
            if (submitted) row->mark = o == q.correct ? ChoiceRow::Mark::correct : answers[i] == o ? ChoiceRow::Mark::wrong : ChoiceRow::Mark::none;
            row->onClick = [this, i, o] { if (! submitted) { answers[i] = o; rebuild(); } };
            auto* raw = row.get();
            s.add (std::move (row), 6, [raw] (int w) { return raw->heightFor (w); });
        }
        if (submitted)
        {
            std::vector<Block> b { { answers[i] == q.correct ? Block::success : Block::error, answers[i] == q.correct ? fr ("Bonne réponse.") : fr ("Pas tout à fait.") },
                                   { Block::body, q.explanation } };
            if (q.ref.isNotEmpty()) b.push_back ({ Block::ref, q.ref });
            s.text (std::move (b), 8);
        }
    }
    if (! submitted)
    {
        int answered = 0;
        for (auto a : answers) answered += a >= 0 ? 1 : 0;
        auto* b = s.button (fr ("Corriger (") + juce::String (answered) + "/" + juce::String ((int) questions.size()) + ")", [this, correct] {
            submitted = true;
            auto cid = course->id;
            auto qs = questions;
            auto as = answers;
            auto id = quizId;
            services.update (cid, [&] (Progress& p) {
                for (size_t i = 0; i < qs.size(); ++i) p.recordAnswer (qs[i].id, as[i] == qs[i].correct);
                if (id.isNotEmpty()) p.recordScore (id, { correct, (int) qs.size() });
            });
            rebuild();
        }, 24);
        b->setEnabled (answered == (int) questions.size());
    }
    else
    {
        auto passed = (float) correct / (float) questions.size() >= services.catalog().passRatio;
        s.text ({ { Block::title, fr ("Score : ") + juce::String (correct) + " / " + juce::String ((int) questions.size()) },
                  { passed ? Block::success : Block::error, passed ? fr ("Réussi (80 % ou plus).") : fr ("Pas encore : relis la leçon puis réessaie.") } }, 24);
        s.button (fr ("Recommencer"), [this] { start (*course, kind, lessonId); }, 12);
        s.button (fr ("Retour à la leçon"), [this] { if (onBackToLesson) onBackToLesson(); }, 12);
    }
    refreshLayout();
}

// ---- Assistant ----

AssistantView::AssistantView (Services& s) : services (s)
{
    addAndMakeVisible (transcript);
    addAndMakeVisible (info);
    addAndMakeVisible (input);
    addAndMakeVisible (sendButton);
    addAndMakeVisible (clearButton);
    addAndMakeVisible (actionButton);
    input.setMultiLine (true, true);
    input.setReturnKeyStartsNewLine (false);
    input.setInputRestrictions (500);
    input.setFont (Theme::font (15.0f));
    input.setTextToShowWhenEmpty (fr ("Pose ta question sur Ableton Live…"), Theme::textSecondary);
    input.onReturnKey = [this] { send(); };
    sendButton.onClick = [this] { send(); };
    clearButton.setButtonText (fr ("Effacer la conversation"));
    clearButton.onClick = [this] { if (course) services.clearChat (course->id); };
}

void AssistantView::show (const Course& c, const juce::String& lesson)
{
    course = &c;
    lessonId = lesson;
    refresh();
}

void AssistantView::send()
{
    if (course == nullptr || input.getText().trim().isEmpty() || services.asking()) return;
    services.ask (course->id, lessonId, input.getText());
    input.clear();
}

void AssistantView::refresh()
{
    if (course == nullptr) return;
    auto* l = course->lesson (lessonId);
    auto ready = services.online() && services.signedIn() && services.premium();
    std::vector<Block> head { { Block::eyebrow, fr ("Assistant IA · Premium") } };
    actionButton.setVisible (false);
    if (! services.online())
        head.push_back ({ Block::body, fr ("Serveur non configuré dans cette version : l'assistant n'est pas disponible.") });
    else if (! services.signedIn())
    {
        head.push_back ({ Block::body, fr ("Connecte-toi avec ton compte Live Machine Academy (le même que dans l'appli) pour utiliser l'assistant.") });
        actionButton.setButtonText (fr ("Se connecter"));
        actionButton.onClick = [this] { if (onLogin) onLogin(); };
        actionButton.setVisible (true);
    }
    else if (! services.premium())
    {
        head.push_back ({ Block::body, fr ("L'assistant IA du plugin est réservé aux membres Premium. Il répond à partir des leçons vérifiées et cite les pages du manuel.") });
        actionButton.setButtonText (fr ("Passer Premium sur le site"));
        actionButton.onClick = [this] { juce::URL (services.siteUrl ("/abonnement")).launchInDefaultBrowser(); };
        actionButton.setVisible (true);
    }
    else
        head.push_back ({ Block::small, fr ("Contexte envoyé : ") + (l ? fr ("leçon « ") + l->title + fr (" »") : course->name)
                                            + fr (". L'assistant s'appuie sur les leçons vérifiées et indique ce qui n'y figure pas.") });
    info.setBlocks (head);

    auto& s = transcript.stack;
    s.clear();
    for (auto& m : services.chat (course->id))
        s.text ({ { m.role == "user" ? Block::user : m.role == "error" ? Block::error : Block::assistant, m.text } }, 8);
    if (services.asking()) s.text ({ { Block::small, fr ("L'assistant réfléchit…") } }, 8);
    transcript.refreshLayout();
    transcript.setViewPosition (0, juce::jmax (0, transcript.stack.getHeight() - transcript.getHeight()));

    input.setEnabled (ready && ! services.asking());
    sendButton.setEnabled (ready && ! services.asking());
    clearButton.setVisible (ready && ! services.chat (course->id).empty());
    transcript.setVisible (ready);
    input.setVisible (ready);
    sendButton.setVisible (ready);
    resized();
}

void AssistantView::resized()
{
    auto r = getLocalBounds().reduced (20, 16);
    auto infoH = info.heightFor (r.getWidth());
    info.setBounds (r.removeFromTop (infoH));
    if (actionButton.isVisible()) actionButton.setBounds (r.removeFromTop (46).removeFromBottom (38).withWidth (260));
    if (! input.isVisible()) return;
    auto bottom = r.removeFromBottom (72);
    clearButton.setBounds (r.removeFromBottom (34).removeFromRight (220).withTrimmedBottom (4));
    sendButton.setBounds (bottom.removeFromRight (120).withSizeKeepingCentre (120, 38));
    bottom.removeFromRight (10);
    input.setBounds (bottom.reduced (0, 6));
    r.removeFromTop (8);
    transcript.setBounds (r);
    transcript.refreshLayout();
}

void AssistantView::paint (juce::Graphics& g) { g.fillAll (Theme::night); }

// ---- Connexion ----

LoginView::LoginView (Services& s) : services (s)
{
    for (auto* e : { &email, &password })
    {
        addAndMakeVisible (e);
        e->setFont (Theme::font (15.0f));
        e->setIndents (10, 10);
    }
    email.setTextToShowWhenEmpty (fr ("E-mail"), Theme::textSecondary);
    password.setTextToShowWhenEmpty (fr ("Mot de passe"), Theme::textSecondary);
    password.setPasswordCharacter ((juce::juce_wchar) 0x2022);
    password.onReturnKey = [this] { loginButton.triggerClick(); };
    addAndMakeVisible (loginButton);
    addAndMakeVisible (cancelButton);
    addAndMakeVisible (createButton);
    addAndMakeVisible (info);
    loginButton.setButtonText (fr ("Se connecter"));
    cancelButton.setButtonText (fr ("Fermer"));
    createButton.setButtonText (fr ("Créer un compte sur le site"));
    loginButton.onClick = [this] { services.login (email.getText(), password.getText()); password.clear(); };
    cancelButton.onClick = [this] { if (onClose) onClose(); };
    createButton.onClick = [this] { juce::URL (services.siteUrl ("/abonnement#compte")).launchInDefaultBrowser(); };
    refresh();
}

void LoginView::refresh()
{
    std::vector<Block> b { { Block::title, fr ("Ton compte") },
                           { Block::body, fr ("Le même compte que dans l'appli : ta progression se synchronise entre Ableton, ton téléphone et ton ordinateur. "
                                              "L'assistant IA est inclus avec Premium.") } };
    if (services.status().isNotEmpty()) b.push_back ({ Block::small, services.status() });
    info.setBlocks (b);
    loginButton.setEnabled (! services.busy());
    resized();
}

void LoginView::paint (juce::Graphics& g)
{
    g.fillAll (Theme::night.withAlpha (0.85f));
    auto panel = getLocalBounds().withSizeKeepingCentre (juce::jmin (460, getWidth() - 40), juce::jmin (440, getHeight() - 40)).toFloat();
    g.setColour (Theme::surface);
    g.fillRoundedRectangle (panel, 16.0f);
    g.setColour (Theme::outline);
    g.drawRoundedRectangle (panel, 16.0f, 1.0f);
}

void LoginView::resized()
{
    auto r = getLocalBounds().withSizeKeepingCentre (juce::jmin (460, getWidth() - 40), juce::jmin (440, getHeight() - 40)).reduced (24);
    info.setBounds (r.removeFromTop (info.heightFor (r.getWidth())));
    r.removeFromTop (8);
    email.setBounds (r.removeFromTop (40)); r.removeFromTop (10);
    password.setBounds (r.removeFromTop (40)); r.removeFromTop (16);
    auto row = r.removeFromTop (38);
    loginButton.setBounds (row.removeFromLeft (160)); row.removeFromLeft (10);
    cancelButton.setBounds (row.removeFromLeft (120));
    r.removeFromTop (12);
    createButton.setBounds (r.removeFromTop (38).withWidth (260));
}
} // namespace lma
