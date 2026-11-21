package org.im.polyloader.utils

import java.io.BufferedWriter
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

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
    private var writer: BufferedWriter? = null

    // Sets the log file to write logs to
    var logFile : File? = null
        set(filePath) {
            synchronized(lock) {
                closeLogFile()
                val file = filePath.apply { this?.parentFile?.mkdirs() }
                writer = file?.bufferedWriter()
                field = filePath
            }
        }

    // Minimum level of logs that should be shown. NULL if you want everything
    var minLevel : Level? = null
    // Whether console output will have ansi-colors or not
    var supportColors : Boolean = true
    fun info(msg: Any?) = log(Level.INFO, msg)
    fun warn(msg: Any?, showSource: Boolean = true) = log(Level.WARN, msg ?: "", null, showSource)
    fun warn(msg: Any?, e: Throwable) = log(Level.WARN, msg ?: "", e)
    fun error(msg: Any?, e: Throwable? = null) = log(Level.ERROR, msg ?: "" , e, true)
    fun error(e: Throwable) = log(Level.ERROR, "", e)
    fun debug(msg: Any?, showSource: Boolean = true) = log(Level.DEBUG, msg, null, showSource)

    private fun log(
        level: Level,
        msg: Any?,
        e: Throwable? = null,
        showSource: Boolean = false
    ) {
        if (minLevel?.let { min -> min.ordinal > level.ordinal } ?: false)
            return
        val time = timeFormatter.format(LocalDateTime.now())
        val msg = "[$time] [${level.label}] [Polyloader] $msg"
        val source = if (showSource) "\n\tat ${getSource()}" else ""
        val stacktrace = e?.let { "\n${e.stackTraceToString().trimEnd()}" } ?: ""
        synchronized(lock) {
            // Print to console
            if (supportColors)
                println("${level.color}$msg$GRAY$source${level.color}$stacktrace$DEFAULT")
            else println("$msg$source$stacktrace")
            // Print to file
            writer?.apply {
                write("$msg$source$stacktrace")
                newLine()
                flush()
            }
        }
    }
    private fun closeLogFile() {
        synchronized(lock) {
            try {
                writer?.flush()
                writer?.close()
            }
            finally { writer = null }
        }
    }
    private fun getSource() : String {
        return Thread.currentThread().stackTrace
            .drop(2) // ignore ".stackTrace" and ".getSource"
            .firstOrNull { !it.className.startsWith(Log::class.java.name) } // ignore everything called inside this class
            ?.let { "${it.className}.${it.methodName}(${it.fileName}:${it.lineNumber})" }
            ?: "Fuck where's source?"
    }
}
fun debug(msg: Any?, silent: Boolean = false) = Log.debug(msg, silent)
fun info(msg: Any?) = Log.info(msg)
fun warn(msg: Any?, silent: Boolean = true) = Log.warn(msg, silent)
fun logError(msg: Any?, e: Exception? = null) = Log.error(msg, e)
fun logError(e: Exception) = Log.error(e)