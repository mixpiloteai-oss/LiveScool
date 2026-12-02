# Plugin « Live Machine Academy » pour Ableton Live (VST3 Windows/macOS, AU macOS ; Linux pour les tests).
# Guide l'utilisateur dans les cours Ableton Live 11/12 de l'appli (contenu vérifié exporté depuis l'appli),
# synchronise la progression avec le compte, et ouvre l'assistant IA aux membres Premium (vérifié par le serveur).
#
#   ./gradlew -p tools/course-export run              # génère plugin/generated/course.json
#   cmake -B build -S plugin -DLMA_SERVER_URL=https://… && cmake --build build --config Release
cmake_minimum_required(VERSION 3.22)

# Version alignée sur l'appli Android (app/build.gradle.kts).
file(READ "${CMAKE_CURRENT_SOURCE_DIR}/../app/build.gradle.kts" LMA_GRADLE)
string(REGEX MATCH "versionName = \"([0-9.]+)\"" _ "${LMA_GRADLE}")
set(LMA_VERSION "${CMAKE_MATCH_1}")

project(LiveMachineAcademyPlugin VERSION ${LMA_VERSION} LANGUAGES C CXX)
set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
if(APPLE)
  # Binaire universel : Mac Apple Silicon et Mac Intel.
  set(CMAKE_OSX_ARCHITECTURES "arm64;x86_64" CACHE STRING "" FORCE)
  set(CMAKE_OSX_DEPLOYMENT_TARGET "11.0" CACHE STRING "" FORCE)
endif()

# Adresse publique du serveur (pas un secret) ; vide = fonctions en ligne indisponibles.
set(LMA_SERVER_URL "" CACHE STRING "Adresse du serveur Live Machine Academy")

# JUCE 8 (licence : AGPLv3 ou licence commerciale JUCE, gratuite « Starter » sous un plafond de revenus).
set(JUCE_DIR "" CACHE PATH "Dossier JUCE local (sinon téléchargé)")
if(JUCE_DIR)
  add_subdirectory(${JUCE_DIR} juce)
else()
  include(FetchContent)
  FetchContent_Declare(juce URL https://github.com/juce-framework/JUCE/archive/refs/tags/8.0.8.tar.gz)
  FetchContent_MakeAvailable(juce)
endif()

set(LMA_COURSE_JSON "${CMAKE_CURRENT_SOURCE_DIR}/generated/course.json")
if(NOT EXISTS "${LMA_COURSE_JSON}")
  message(FATAL_ERROR "plugin/generated/course.json absent : lancer d'abord ./gradlew -p tools/course-export run")
endif()
juce_add_binary_data(LmaCourseData SOURCES "${LMA_COURSE_JSON}")

set(LMA_FORMATS VST3 Standalone)
if(APPLE)
  list(APPEND LMA_FORMATS AU)
endif()

juce_add_plugin(LiveMachineAcademy
  VERSION ${LMA_VERSION}
  COMPANY_NAME "Live Machine Academy"
  COMPANY_WEBSITE "https://livescool-234303726601.europe-west1.run.app"
  BUNDLE_ID "com.livemachine.academy.plugin"
  PLUGIN_MANUFACTURER_CODE Lmac
  PLUGIN_CODE Lmag
  FORMATS ${LMA_FORMATS}
  PRODUCT_NAME "Live Machine Academy"
  DESCRIPTION "Cours Ableton Live guidés, leçon par leçon"
  IS_SYNTH FALSE
  NEEDS_MIDI_INPUT FALSE
  NEEDS_MIDI_OUTPUT FALSE
  IS_MIDI_EFFECT FALSE
  EDITOR_WANTS_KEYBOARD_FOCUS TRUE
  VST3_CATEGORIES Fx Tools
  AU_MAIN_TYPE kAudioUnitType_Effect
  NEEDS_CURL TRUE
  NEEDS_WEB_BROWSER FALSE
  COPY_PLUGIN_AFTER_BUILD FALSE)

set(LMA_SOURCES
  src/Course.cpp src/Progress.cpp src/Api.cpp src/Services.cpp
  src/PluginProcessor.cpp src/PluginEditor.cpp src/Views.cpp)
target_sources(LiveMachineAcademy PRIVATE ${LMA_SOURCES})

set(LMA_DEFINITIONS
  JUCE_WEB_BROWSER=0
  JUCE_USE_CURL=1
  JUCE_VST3_CAN_REPLACE_VST2=0
  JUCE_REPORT_APP_USAGE=0
  JUCE_DISPLAY_SPLASH_SCREEN=0
  JUCE_STRICT_REFCOUNTEDPOINTER=1
  LMA_SERVER_URL="${LMA_SERVER_URL}"
  LMA_VERSION="${LMA_VERSION}")
target_compile_definitions(LiveMachineAcademy PUBLIC ${LMA_DEFINITIONS})
target_link_libraries(LiveMachineAcademy
  PRIVATE LmaCourseData juce::juce_audio_utils juce::juce_gui_extra
  PUBLIC juce::juce_recommended_config_flags juce::juce_recommended_lto_flags juce::juce_recommended_warning_flags)

# Tests (console) : cours, progression, fusion, quiz, et captures de l'interface en PNG.
juce_add_console_app(LmaPluginTests PRODUCT_NAME "LmaPluginTests" NEEDS_CURL TRUE)
target_sources(LmaPluginTests PRIVATE tests/Tests.cpp ${LMA_SOURCES})
target_compile_definitions(LmaPluginTests PRIVATE ${LMA_DEFINITIONS}
  JucePlugin_Name="Live Machine Academy" JucePlugin_VersionString="${LMA_VERSION}"
  JUCE_STANDALONE_APPLICATION=1 JUCE_MODAL_LOOPS_PERMITTED=1 LMA_TESTS=1)
target_link_libraries(LmaPluginTests PRIVATE LmaCourseData juce::juce_audio_utils juce::juce_gui_extra
  juce::juce_recommended_config_flags juce::juce_recommended_warning_flags)
