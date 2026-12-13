package org.skillatlas

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File

class Lesson(val slug: String, val name: String, val question: String, vararg val topics: String)
val lessons = listOf(
    Lesson("hidden-cubes", "Hidden Cubes", "How many cubes are hidden inside the box?", "mt_d7XktBQPxm", "mt_nTL-owFJTF"),
    Lesson("moon-visit", "Moon Visit", "Why can we see the Moon in daylight?", "mt_PiWZA8Z0ZJ", "mt_15FduGRf5c"),
    Lesson("bee-builder", "Bee Builder", "Why do bees build hexagons?", "mt_wE7-Gs9ENL", "mt_zuOGOGFAKb", "mt_WtcFrxGOgw"),
    Lesson("otter-forest", "Otter Forest", "Can an otter help a forest grow?", "mt_NPTjGJIyb3", "mt_OnV_DTp5i8"),
    Lesson("sky-colour-explorer", "Sky Colour Explorer", "Why does the sky change colour?", "mt_qzGADV-NGe", "mt_4i-FKXDDXh")
)

data class Topic(val id: String, val name: String, val subject: String, val domain: String, val ages: String)
data class Link(val id: String, val title: String, val strength: String, val reason: String)
data class Standard(val code: String, val scope: String, val source: String, val url: String)
data class Detail(val topic: Topic, val description: String, val evidence: String, val prompt: String,
                  val guidance: String, val summary: String, val before: List<Link>, val after: List<Link>,
                  val standards: List<Standard>)

class Catalogue(context: Context) {
    private val db: SQLiteDatabase
    val subjects: List<String>
    init {
        val digest = context.assets.open("digest").bufferedReader().use { it.readText() }
        val file = File(context.filesDir, "atlas-$digest.db")
        if (!file.exists()) {
            val temp = File.createTempFile("atlas", ".tmp", context.filesDir)
            context.assets.open("atlas.db").use { input -> temp.outputStream().use { input.copyTo(it) } }
            check(temp.renameTo(file))
        }
        db = SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY)
        subjects = rows("SELECT DISTINCT subject FROM topic ORDER BY subject").map { it[0] }
    }

    private fun rows(sql: String, vararg args: String) = db.rawQuery(sql, args).use { cursor ->
        buildList {
            while (cursor.moveToNext()) add(List(cursor.columnCount) { cursor.getString(it).orEmpty() })
        }
    }
    private fun topic(row: List<String>) = Topic(row[0], row[1], row[2], row[3], "Ages ${row[4]}–${row[5]}")

    fun find(query: String, subject: String, age: String): List<Topic> {
        val terms = Regex("[\\p{L}\\p{N}]+").findAll(query).take(12)
            .joinToString(" ") { "\"${it.value}*\"" }
        val filters = mutableListOf<String>()
        val args = mutableListOf<String>()
        if (terms.isNotEmpty()) {
            filters += "rowid IN (SELECT docid FROM search WHERE search MATCH ?)"
            args += terms
        }
        if (subject.isNotEmpty()) {
            filters += "subject=?"
            args += subject
        }
        if (age.isNotEmpty()) {
            filters += "? BETWEEN low AND high"
            args += age
        }
        val where = if (filters.isEmpty()) "" else " WHERE " + filters.joinToString(" AND ")
        return rows("SELECT id,title,subject,domain,low,high FROM topic$where ORDER BY title LIKE ? DESC,title COLLATE NOCASE",
            *args.toTypedArray(), "%${query.trim()}%").map(::topic)
    }

    fun detail(id: String): Detail {
        val row = rows("SELECT * FROM topic WHERE id=?", id).single()
        fun links(from: String, to: String) = rows(
            "SELECT id,title,strength,reason FROM edge JOIN topic ON id=$to WHERE $from=? ORDER BY strength,title", id
        ).map { Link(it[0], it[1], it[2], it[3]) }
        val standards = rows("SELECT code,context,source,url FROM standard WHERE topic=? ORDER BY source,code", id)
            .map { Standard(it[0], it[1], it[2], it[3]) }
        return Detail(topic(row), row[6], row[7], row[8], row[9], row[10],
            links("edge.topic","prerequisite"), links("prerequisite","edge.topic"), standards)
    }
}
