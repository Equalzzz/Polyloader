package org.im.polyloader.core.mixin

import java.io.ByteArrayInputStream
import java.io.File
import java.io.InputStream
import java.net.URL
import java.net.URLClassLoader
import java.util.jar.JarFile

// All mod mixin configs are passed in a single loader, but they just try their best at finding
// resource in any URL available, so any config with the same relative path could be loaded - which might be a problem
// as in rare cases one mod could read other mod's config or load other mod's mixins, which shouldn't be allowed
// will fix it when it becomes a problem todo: ^^^
class PolyloaderClassLoader : URLClassLoader {
    companion object {
        private val classTransformers: MutableList<IPolyloaderClassTransformer> = mutableListOf()
    }
    private val jarFiles : MutableList<File> = mutableListOf()

    constructor(urls: Array<URL>, parentClassLoader: ClassLoader, isMain: Boolean = false): super(urls, parentClassLoader) {
        this.isMain = isMain
    }
    private val isMain : Boolean
    override fun findClass(name: String): Class<*> {
        val classPath = name.replace('.', '/') + ".class"
        var rawBytes = getResource(classPath)?.readBytes()
            ?: readResourceBytesFromJar(classPath)
            ?: parent?.getResource(classPath)?.readBytes()
            ?: throw ClassNotFoundException(name)
        classTransformers.forEach { transformer ->
            rawBytes = transformer.transformClassBytes(rawBytes, name)
        }
        return defineClass(name, rawBytes, 0, rawBytes.size)
    }

    override fun loadClass(name: String, resolve: Boolean): Class<*> {
        synchronized(getClassLoadingLock(name)) {
            val c = findLoadedClass(name) ?:
                if (isMain && shouldLoadHere(name)) findClass(name)
                else super.loadClass(name, false)
            if (resolve)
                resolveClass(c)
            return c
        }
    }
    private fun shouldLoadHere(name: String): Boolean {
        return name.startsWith("org.im.polyloader.")
                && !name.startsWith("org.im.polyloader.core.")
    }
    fun addJar(jarFile: File) = jarFiles.add(jarFile)

    override fun getResourceAsStream(name: String): InputStream {
        super.getResourceAsStream(name)?.let { return it }
        val path = name.substringAfter(':')
        return readResourceBytesFromJar(path)?.let { ByteArrayInputStream(it) }
            ?: throw Exception("Resource not found: $name")
    }
    private fun readResourceBytesFromJar(path: String): ByteArray? {
        for (jarFile in jarFiles) {
            if (!jarFile.exists()) continue
            JarFile(jarFile, false).use { jar -> // Open a file
                jar.getJarEntry(path)?.let { entry -> // Get a resource
                    jar.getInputStream(entry)?.use { return it.readBytes() } // Convert it to stream and read it fully
                }
            }
        }
        return null
    }

    fun addTransformer(classTransformer: IPolyloaderClassTransformer) {
        classTransformers.add(classTransformer)
        classTransformers.sortWith(Comparator.comparingInt(IPolyloaderClassTransformer::transformPriority))
    }
}