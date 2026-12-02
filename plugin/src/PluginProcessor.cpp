#include "PluginProcessor.h"
#include "PluginEditor.h"

LmaProcessor::LmaProcessor()
    : AudioProcessor (BusesProperties()
                          .withInput ("Entrée", juce::AudioChannelSet::stereo(), true)
                          .withOutput ("Sortie", juce::AudioChannelSet::stereo(), true))
{
    auto& cat = services->catalog();
    courseId = cat.courses.front().id;
    lessonId = cat.courses.front().modules.front().lessons.front().id;
}

bool LmaProcessor::isBusesLayoutSupported (const BusesLayout& layouts) const
{
    auto out = layouts.getMainOutputChannelSet();
    if (out != juce::AudioChannelSet::mono() && out != juce::AudioChannelSet::stereo()) return false;
    return layouts.getMainInputChannelSet() == out;
}

void LmaProcessor::processBlock (juce::AudioBuffer<float>& buffer, juce::MidiBuffer&)
{
    juce::ScopedNoDenormals noDenormals;
    // Le son traverse sans modification ; on ne fait que mesurer le niveau crête.
    float peak = 0.0f;
    for (int ch = 0; ch < getTotalNumInputChannels(); ++ch)
        peak = juce::jmax (peak, buffer.getMagnitude (ch, 0, buffer.getNumSamples()));
    for (int ch = getTotalNumInputChannels(); ch < getTotalNumOutputChannels(); ++ch)
        buffer.clear (ch, 0, buffer.getNumSamples());
    level.store (juce::jmax (peak, level.load() * 0.9f));

    if (auto* head = getPlayHead())
        if (auto pos = head->getPosition())
        {
            known.store (true);
            if (auto b = pos->getBpm()) bpm.store (*b);
            playing.store (pos->getIsPlaying());
            if (auto ts = pos->getTimeSignature()) { num.store (ts->numerator); den.store (ts->denominator); }
        }
}

LmaProcessor::HostInfo LmaProcessor::hostInfo() const
{
    return { bpm.load(), playing.load(), known.load(), num.load(), den.load(), level.load() };
}

void LmaProcessor::getStateInformation (juce::MemoryBlock& dest)
{
    juce::ValueTree state ("LmaState");
    state.setProperty ("course", courseId, nullptr);
    state.setProperty ("lesson", lessonId, nullptr);
    if (auto xml = state.createXml()) copyXmlToBinary (*xml, dest);
}

void LmaProcessor::setStateInformation (const void* data, int size)
{
    if (auto xml = getXmlFromBinary (data, size))
    {
        auto state = juce::ValueTree::fromXml (*xml);
        auto& cat = services->catalog();
        auto c = state.getProperty ("course").toString();
        auto l = state.getProperty ("lesson").toString();
        if (auto* course = cat.course (c); course != nullptr && course->id == c)
        {
            courseId = c;
            if (course->lesson (l) != nullptr) lessonId = l;
        }
    }
}

juce::AudioProcessorEditor* LmaProcessor::createEditor() { return new LmaEditor (*this); }

#if ! LMA_TESTS
juce::AudioProcessor* JUCE_CALLTYPE createPluginFilter() { return new LmaProcessor(); }
#endif
