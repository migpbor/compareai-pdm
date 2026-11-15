package br.ufu.facom.compareai.data

import java.io.File
import java.io.IOException

/** Última resposta válida do dataset, em arquivo. A escrita é atômica: temporário e rename. */
class DatasetCache(private val file: File) {

    fun read(): String? = try {
        if (file.exists()) file.readText() else null
    } catch (e: IOException) {
        null
    }

    fun write(text: String) {
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(text)
        // renameTo substitui o destino no Android e no Linux; se falhar, o cache bom fica intacto.
        if (!tmp.renameTo(file)) {
            tmp.delete()
            throw IOException("não foi possível gravar o cache em $file")
        }
    }
}
