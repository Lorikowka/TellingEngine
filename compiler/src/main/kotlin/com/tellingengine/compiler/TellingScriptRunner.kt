package com.tellingengine.compiler

import java.io.File
import kotlin.script.experimental.api.EvaluationResult
import kotlin.script.experimental.api.ResultWithDiagnostics
import kotlin.script.experimental.host.toScriptSource
import kotlin.script.experimental.jvmhost.BasicJvmScriptingHost
import kotlin.script.experimental.jvmhost.createJvmCompilationConfigurationFromTemplate

/** Код с прямыми ссылками на Kotlin compiler; загружается только дочерним classloader. */
object TellingScriptRunner {
    @JvmStatic
    fun eval(file: File): List<String> {
        val configuration = createJvmCompilationConfigurationFromTemplate<TellingScript>()
        val result: ResultWithDiagnostics<EvaluationResult> =
            BasicJvmScriptingHost().eval(file.toScriptSource(), configuration, null)
        return result.reports
            .filter { it.severity.name == "ERROR" }
            .map { report ->
                val line = report.location?.start?.line?.toString() ?: "?"
                val cause = report.exception?.stackTraceToString()?.let { "\n$it" } ?: ""
                "line $line: ${report.message}$cause"
            }
    }
}
