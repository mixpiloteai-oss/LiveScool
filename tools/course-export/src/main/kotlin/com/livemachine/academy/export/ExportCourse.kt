package com.livemachine.academy.export

import com.livemachine.academy.data.content.MachineCatalog
import com.livemachine.academy.data.model.ContentStatus
import com.livemachine.academy.data.model.ManualRef
import com.livemachine.academy.data.model.QuizQuestion
import com.livemachine.academy.domain.ProgressRules
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.File

/**
 * Export des cours Ableton Live (contenu VÉRIFIÉ de l'appli, sans réécriture) pour le plugin VST3 :
 * `./gradlew -p tools/course-export run` → plugin/generated/course.json, embarqué dans le plugin à la compilation.
 * Les identifiants (leçons, exercices, questions, étapes, quiz final) sont ceux de l'appli : la progression se synchronise.
 */
object ExportCourse {
    val COURSES = listOf("ableton-live-12", "ableton-live-11")

    private fun ref(r: ManualRef?): JsonElement = r?.let { JsonPrimitive("${it.doc.label} — ${it.chapter}, p. ${it.pages}") } ?: JsonNull
    private fun strings(list: List<String>) = JsonArray(list.map { JsonPrimitive(it) })
    private fun question(q: QuizQuestion) = buildJsonObject {
        put("id", q.id); put("prompt", q.prompt); put("options", strings(q.options)); put("correct", q.correctIndex)
        put("explanation", q.explanation); put("ref", ref(q.manualRef))
    }

    fun json(): String {
        val root = buildJsonObject {
            put("version", System.getProperty("lma.version", ""))
            put("passRatio", ProgressRules.PASS_RATIO)
            put("finalQuizSize", ProgressRules.FINAL_QUIZ_SIZE)
            put("courses", buildJsonArray {
                for (id in COURSES) {
                    val m = MachineCatalog.all.first { it.id == id }
                    require(m.modules.isNotEmpty()) { "Cours vide : $id" }
                    add(buildJsonObject {
                        put("id", m.id); put("name", m.fullName); put("shortName", m.name)
                        put("modules", buildJsonArray {
                            for (mod in m.modules) add(buildJsonObject {
                                put("id", mod.id); put("number", mod.number); put("title", mod.title)
                                put("summary", mod.summary); put("goal", mod.goal)
                                put("finalQuizId", ProgressRules.finalQuizId(mod.id))
                                put("lessons", buildJsonArray {
                                    for (l in mod.lessons) {
                                        require(l.status == ContentStatus.VERIFIED) { "Leçon non vérifiée exportée : ${l.id}" }
                                        add(buildJsonObject {
                                            put("id", l.id); put("title", l.title)
                                            put("minutes", l.durationMinutes ?: 0)
                                            put("objective", l.objective ?: ""); put("explanation", l.explanation ?: "")
                                            put("controls", buildJsonArray {
                                                for (c in l.controls) add(buildJsonObject { put("name", c.name); put("role", c.role); put("ref", ref(c.manualRef)) })
                                            })
                                            put("steps", strings(l.steps))
                                            put("expected", l.expectedResult ?: "")
                                            put("exercise", l.exercise?.let { ex ->
                                                buildJsonObject {
                                                    put("id", ex.id); put("title", ex.title); put("instructions", strings(ex.instructions))
                                                    put("success", ex.successCriteria); put("style", ex.styleHint ?: "")
                                                }
                                            } ?: JsonNull)
                                            put("mistakes", strings(l.commonMistakes))
                                            put("refs", JsonArray(l.manualRefs.map { ref(it) }))
                                            put("quiz", JsonArray(l.quiz.map(::question)))
                                        })
                                    }
                                })
                            })
                        })
                    })
                }
            })
        }
        return Json { prettyPrint = false }.encodeToString(JsonElement.serializer(), root)
    }

    @JvmStatic
    fun main(args: Array<String>) {
        val out = File(args.firstOrNull() ?: "../plugin/generated/course.json")
        out.parentFile.mkdirs()
        out.writeText(json())
        println("Cours exportés (${COURSES.joinToString()}) : ${out.absolutePath} (${out.length() / 1024} Ko)")
    }
}
