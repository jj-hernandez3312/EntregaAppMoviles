package cl.duoc.vitairosm.data

import cl.duoc.vitairosm.data.remote.OpenLibraryApi
import cl.duoc.vitairosm.data.remote.VitairosApi

enum class TemaLectura(val etiqueta: String, internal val consulta: String) {
    HABITOS("Hábitos", "habits"),
    SUENO("Sueño", "sleep habits"),
    ESTRES("Estrés", "stress management")
}

data class Lectura(val titulo: String, val autores: List<String>, val url: String)

class LecturasRepository internal constructor(
    private val api: OpenLibraryApi,
    private val ahora: () -> Long = System::currentTimeMillis
) {
    constructor() : this(VitairosApi.openLibrary)

    private data class Entrada(val guardadaEn: Long, val libros: List<Lectura>)

    private val cache = mutableMapOf<TemaLectura, Entrada>()
    private val obra = Regex("OL[0-9]+W")

    suspend fun buscar(tema: TemaLectura): List<Lectura> {
        cache[tema]?.let {
            if (ahora() - it.guardadaEn in 0 until 300_000L) return it.libros
        }
        val libros = api.buscar(tema.consulta).resultados.orEmpty().mapNotNull { resultado ->
            val clave = resultado.clave?.removePrefix("/works/") ?: return@mapNotNull null
            val titulo = resultado.titulo?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            if (!obra.matches(clave)) return@mapNotNull null
            val autores = resultado.autores.orEmpty().mapNotNull { it?.trim()?.takeIf(String::isNotEmpty) }
                .distinct().take(3)
            Lectura(titulo, autores, "https://openlibrary.org/works/$clave")
        }.distinctBy { it.url }.take(6)
        cache[tema] = Entrada(ahora(), libros)
        return libros
    }
}
