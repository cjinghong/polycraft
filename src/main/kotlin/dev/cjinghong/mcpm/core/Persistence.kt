package dev.cjinghong.mcpm.core

import kotlinx.serialization.json.Json
import java.io.File

class Persistence(private val dir: File) {
    private val json = Json { prettyPrint = true }
    private val file = File(dir, "data.json")

    fun load(): Db {
        return if (file.exists()) json.decodeFromString(Db.serializer(), file.readText()) else Db()
    }

    fun save(db: Db) {
        if (!dir.exists()) dir.mkdirs()
        file.writeText(json.encodeToString(Db.serializer(), db))
    }
}