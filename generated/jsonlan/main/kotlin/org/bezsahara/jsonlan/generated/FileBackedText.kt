package org.bezsahara.jsonlan.generated

import java.lang.ref.SoftReference
import java.nio.file.Files
import java.nio.file.Path
import kotlin.properties.ReadOnlyProperty
import kotlin.reflect.KProperty

sealed class FileBackedText(private val path: String, private val asResource: Boolean) : ReadOnlyProperty<Any?, String> {
    protected abstract fun set(value: String)
    protected abstract fun get(): String?

    final override fun getValue(thisRef: Any?, property: KProperty<*>): String {
        val cached = get()
        if (cached != null) return cached

        synchronized(this) {
            get()?.let { return it }

            val loaded: String = if (asResource) {
                this::class.java.getResourceAsStream(path).use { stream ->
                    stream!!.bufferedReader().readText()
                }
            } else {
                Files.readString(Path.of(path))
            }
            set(loaded)
            return loaded
        }
    }

    companion object {
        fun create(path: String, asResource: Boolean, asSoft: Boolean): FileBackedText {
            return if (asSoft) {
                FileBackedTextSoft(path, asResource)
            } else {
                FileBackedTextLazy(path, asResource)
            }
        }
    }
}

class FileBackedTextSoft(path: String, asResource: Boolean) : FileBackedText(path, asResource) {
    @Volatile
    private var ref: SoftReference<String>? = null

    override fun set(value: String) {
        ref = SoftReference(value)
    }

    override fun get(): String? {
        return ref?.get()
    }
}

class FileBackedTextLazy(path: String, asResource: Boolean) : FileBackedText(path, asResource) {
    @Volatile
    private var ref: String? = null

    override fun set(value: String) {
        ref = value
    }

    override fun get(): String? {
        return ref
    }
}
