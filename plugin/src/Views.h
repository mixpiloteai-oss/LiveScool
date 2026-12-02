#pragma once
#include <juce_gui_extra/juce_gui_extra.h>
#include "Services.h"

namespace lma
{
/** Couleurs de l'appli (thème sombre, accent magenta). */
namespace Theme
{
const juce::Colour night { 0xff0e0a10 }, surface { 0xff17121a }, surfaceHigh { 0xff221a26 }, surfaceHighest { 0xff2d2331 },
    magenta { 0xffff2e93 }, magentaLight { 0xffff7ab8 }, magentaContainer { 0xff3d0f27 }, violet { 0xffb98cff },
    acid { 0xffc6ff4d }, text { 0xfff5eef3 }, textSecondary { 0xffc2b3bd }, outline { 0xff5e4c58 },
    error { 0xffff6b6b }, warning { 0xffffc857 };
juce::Font font (float height, bool bold = false);
} // namespace Theme

class LookAndFeel : public juce::LookAndFeel_V4
{
public:
    LookAndFeel();
    void drawButtonBackground (juce::Graphics&, juce::Button&, const juce::Colour&, bool over, bool down) override;
    juce::Font getTextButtonFont (juce::TextButton&, int) override { return Theme::font (14.0f, true); }
    juce::Font getComboBoxFont (juce::ComboBox&) override { return Theme::font (14.0f, true); }
    juce::Font getPopupMenuFont() override { return Theme::font (14.0f); }
};

/** Bloc de texte : titre, sur-titre, paragraphe, puce, source du manuel… */
struct Block
{
    enum Kind { title, eyebrow, body, strong, small, ref, bullet, error, success, user, assistant } kind;
    juce::String text;
};

/** Suite de blocs de texte avec retour à la ligne, hauteur calculée selon la largeur. */
class RichText : public juce::Component
{
public:
    void setBlocks (std::vector<Block> b) { blocks = std::move (b); repaint(); }
    int heightFor (int width) const;
    void paint (juce::Graphics&) override;

private:
    std::vector<Block> blocks;
    static juce::AttributedString attributed (const Block&);
    static int indent (const Block& b) { return b.kind == Block::bullet ? 16 : (b.kind == Block::user || b.kind == Block::assistant) ? 12 : 0; }
};

/** Ligne entièrement cliquable avec case à cocher (étape) ou bouton radio (réponse de quiz). */
class ChoiceRow : public juce::Component
{
public:
    enum class Style { check, radio };
    enum class Mark { none, correct, wrong };
    ChoiceRow (Style s, juce::String t) : text (std::move (t)), style (s) { setWantsKeyboardFocus (true); setMouseCursor (juce::MouseCursor::PointingHandCursor); }
    std::function<void()> onClick;
    bool selected = false, enabled = true;
    Mark mark = Mark::none;
    int heightFor (int width) const;
    void paint (juce::Graphics&) override;
    void mouseUp (const juce::MouseEvent&) override { fire(); }
    /** Action différée : elle peut reconstruire l'écran (et détruire cette ligne) sans risque. */
    void fire();
    bool keyPressed (const juce::KeyPress& k) override;
    std::unique_ptr<juce::AccessibilityHandler> createAccessibilityHandler() override;
    juce::String text;

private:
    Style style;
};

/** Contenu défilant : enfants empilés verticalement. */
class Stack : public juce::Component
{
public:
    struct Item { juce::Component* c; int gapBefore; std::function<int (int)> height; };
    void clear() { items.clear(); owned.clear(); removeAllChildren(); }
    template <typename T> T* add (std::unique_ptr<T> c, int gap, std::function<int (int)> h)
    {
        auto* raw = c.get();
        addAndMakeVisible (raw);
        items.push_back ({ raw, gap, std::move (h) });
        owned.push_back (std::move (c));
        return raw;
    }
    RichText* text (std::vector<Block> blocks, int gap = 10);
    juce::TextButton* button (const juce::String& label, std::function<void()> click, int gap = 10, int width = 0);
    int layout (int width);
    void resized() override { layout (getWidth()); }

private:
    std::vector<Item> items;
    std::vector<std::unique_ptr<juce::Component>> owned;
};

/** Zone défilante qui adapte la largeur du contenu à la sienne. */
class Scroller : public juce::Viewport
{
public:
    Scroller() { setViewedComponent (&stack, false); setScrollBarsShown (true, false); }
    Stack stack;
    void refreshLayout();
    void resized() override { juce::Viewport::resized(); refreshLayout(); }
};

class LessonView : public Scroller
{
public:
    LessonView (Services& s) : services (s) {}
    void show (const Course&, const Lesson&);
    std::function<void (const juce::String&)> onOpenLesson;
    std::function<void()> onOpenQuiz, onAskAssistant;

private:
    Services& services;
    juce::String courseId, lessonId;
};

class QuizView : public Scroller
{
public:
    enum class Kind { lesson, final, review };
    QuizView (Services& s) : services (s) {}
    void start (const Course&, Kind, const juce::String& lessonId);
    void rebuild();
    juce::String currentTitle() const { return title; }
    std::function<void()> onBackToLesson;

private:
    Services& services;
    const Course* course = nullptr;
    Kind kind = Kind::lesson;
    juce::String lessonId, quizId, title;
    std::vector<Question> questions;
    std::vector<int> answers;
    bool submitted = false;
};

class AssistantView : public juce::Component
{
public:
    AssistantView (Services&);
    void show (const Course&, const juce::String& lessonId);
    void refresh();
    void resized() override;
    void paint (juce::Graphics&) override;
    std::function<void()> onLogin;

private:
    void send();
    Services& services;
    const Course* course = nullptr;
    juce::String lessonId;
    Scroller transcript;
    juce::TextEditor input;
    juce::TextButton sendButton { juce::String::fromUTF8 ("Envoyer") }, clearButton, actionButton;
    RichText info;
};

class LoginView : public juce::Component
{
public:
    LoginView (Services&);
    void resized() override;
    void paint (juce::Graphics&) override;
    void refresh();
    std::function<void()> onClose;

private:
    Services& services;
    juce::TextEditor email, password;
    juce::TextButton loginButton, cancelButton, createButton;
    RichText info;
};
} // namespace lma
