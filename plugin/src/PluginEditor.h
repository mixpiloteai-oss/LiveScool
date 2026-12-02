#pragma once
#include "PluginProcessor.h"
#include "Views.h"

/** Liste des modules et des leçons du cours (avec coches de progression). */
class LessonList : public juce::ListBox, private juce::ListBoxModel
{
public:
    explicit LessonList (lma::Services& s);
    void setCourse (const lma::Course& c, const juce::String& selectedLesson);
    std::function<void (const juce::String&)> onSelect;

private:
    struct Row { bool header; const lma::Module* module; const lma::Lesson* lesson; };
    int getNumRows() override { return (int) rows.size(); }
    void paintListBoxItem (int row, juce::Graphics&, int w, int h, bool selected) override;
    void listBoxItemClicked (int row, const juce::MouseEvent&) override { choose (row); }
    void returnKeyPressed (int row) override { choose (row); }
    void choose (int row);
    juce::String getNameForRow (int row) override;
    lma::Services& services;
    const lma::Course* course = nullptr;
    std::vector<Row> rows;
    juce::String selected;
};

class LmaEditor : public juce::AudioProcessorEditor, private juce::ChangeListener, private juce::Timer
{
public:
    explicit LmaEditor (LmaProcessor&);
    ~LmaEditor() override;
    void paint (juce::Graphics&) override;
    void resized() override;

    enum class Tab { lesson, quiz, assistant };
    void openLesson (const juce::String& lessonId);
    void showTab (Tab);
    /** Pour les tests et captures. */
    void openLoginForTests() { showLogin (true); }
    void startQuizForTests (lma::QuizView::Kind k) { startQuiz (k); }

private:
    void changeListenerCallback (juce::ChangeBroadcaster*) override { refresh(); }
    void timerCallback() override;
    void refresh();
    void startQuiz (lma::QuizView::Kind);
    void showLogin (bool);
    const lma::Course& course() const;

    LmaProcessor& proc;
    lma::Services& services;
    lma::LookAndFeel lnf;
    juce::ComboBox courseBox;
    juce::Label hostLabel, syncLabel;
    juce::TextButton accountButton, tabLesson, tabQuiz, tabAssistant, finalQuizButton, reviewButton;
    LessonList list;
    lma::LessonView lessonView;
    lma::QuizView quizView;
    lma::AssistantView assistantView;
    lma::LoginView loginView;
    Tab tab = Tab::lesson;

    JUCE_DECLARE_NON_COPYABLE_WITH_LEAK_DETECTOR (LmaEditor)
};
