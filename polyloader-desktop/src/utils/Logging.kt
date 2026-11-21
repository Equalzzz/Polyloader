package org.im.polyloader.utils

import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.logging.Logger
import java.util.logging.Level

object Log {
    private const val DEFAULT = "\u001b[0m"
    private const val GREEN = "\u001b[32m"
    private const val YELLOW = "\u001b[33m"
    private const val RED = "\u001b[31m"
    private const val GRAY = "\u001b[37m"
    enum class Level(val label: String, val color: String) {
        DEBUG("D", GREEN),
        INFO("I", DEFAULT),
        WARN("W", YELLOW),
        ERROR("E", RED),
    }
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss.SSS")
    private val lock = Any()

    // Minimum level of logs that should be shown. NULL if you want everything
    var minLevel : Log.Level? = Level.DEBUG
    // A log file to write logs to
    var logFile : File? = File("last-log.txt")
    // Whether console output will have ansi-colors or not
    var supportColors : Boolean = true
    private fun log(
        level: Level,
        msg: Any?,
        e: Throwable? = null,
        showSource: Boolean = false
    ) {
        if (minLevel?.let { min -> min.ordinal <= level.ordinal } ?: false)
            return
        val time = timeFormatter.format(LocalDateTime.now())
        val msg = "[$time] [${level.label}] [Polyloader] $msg"
        val source = if (showSource) "\n\tat ${getSource()}" else ""
        val stacktrace = e?.let { "\n${e.stackTraceToString().trimEnd()}" } ?: ""
        synchronized(lock) {
            if (supportColors)
                println("${level.color}$msg$GRAY$source${level.color}$stacktrace$DEFAULT")
            else println("$msg$source$stacktrace")
            logFile?.appendText("$msg$source$stacktrace\n")
        }
    }

    private fun getSource() : String {
        return Thread.currentThread().stackTrace
            .drop(2) // ignore ".stackTrace" and ".getSource"
            .firstOrNull { !it.className.startsWith(Log::class.java.name) } // ignore everything called inside this class
            ?.let { "${it.className}.${it.methodName}(${it.fileName}:${it.lineNumber})" }
            ?: "Fuck where's source?"
    }

    fun info(msg: Any?) = log(Log.Level.INFO, msg)
    fun warn(msg: Any?, showSource: Boolean = true) = log(Log.Level.WARN, msg ?: "", null, showSource)
    fun warn(msg: Any?, e: Throwable) = log(Log.Level.WARN, msg ?: "", e)
    fun error(msg: Any?, e: Throwable? = null) = log(Log.Level.ERROR, msg ?: "" , e, true)
    fun error(e: Throwable) = log(Log.Level.ERROR, "", e)
    fun debug(msg: Any?, showSource: Boolean = true) = log(Log.Level.DEBUG, msg, null, showSource)
}
fun debug(msg: Any?, silent: Boolean = false) = Log.debug(msg, silent)
fun info(msg: Any?) = Log.info(msg)
fun warn(msg: Any?, silent: Boolean = true) = Log.warn(msg, silent)
fun logError(msg: Any?, e: Exception? = null) = Log.error(msg, e)
fun logError(e: Exception) = Log.error(e)