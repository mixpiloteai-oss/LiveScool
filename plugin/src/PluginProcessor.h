#pragma once
#include <juce_audio_processors/juce_audio_processors.h>
#include "Services.h"

/**
 * Plugin d'effet « transparent » : le son passe sans aucune modification. Il lit seulement le tempo et l'état
 * de lecture d'Ableton (pour guider les exercices) et retient, dans le projet, le cours et la leçon ouverts.
 */
class LmaProcessor : public juce::AudioProcessor
{
public:
    LmaProcessor();

    void prepareToPlay (double, int) override {}
    void releaseResources() override {}
    bool isBusesLayoutSupported (const BusesLayout& layouts) const override;
    void processBlock (juce::AudioBuffer<float>&, juce::MidiBuffer&) override;
    using juce::AudioProcessor::processBlock;

    juce::AudioProcessorEditor* createEditor() override;
    bool hasEditor() const override { return true; }
    const juce::String getName() const override { return JucePlugin_Name; }
    bool acceptsMidi() const override { return false; }
    bool producesMidi() const override { return false; }
    double getTailLengthSeconds() const override { return 0.0; }
    int getNumPrograms() override { return 1; }
    int getCurrentProgram() override { return 0; }
    void setCurrentProgram (int) override {}
    const juce::String getProgramName (int) override { return {}; }
    void changeProgramName (int, const juce::String&) override {}
    void getStateInformation (juce::MemoryBlock& dest) override;
    void setStateInformation (const void* data, int size) override;

    /** Informations de l'hôte, lues dans le fil audio, affichées par l'interface. */
    struct HostInfo { double bpm = 0.0; bool playing = false, known = false; int num = 4, den = 4; float level = 0.0f; };
    HostInfo hostInfo() const;

    juce::String courseId, lessonId;
    juce::SharedResourcePointer<lma::Services> services;

private:
    std::atomic<double> bpm { 0.0 };
    std::atomic<bool> playing { false }, known { false };
    std::atomic<int> num { 4 }, den { 4 };
    std::atomic<float> level { 0.0f };

    JUCE_DECLARE_NON_COPYABLE_WITH_LEAK_DETECTOR (LmaProcessor)
};
