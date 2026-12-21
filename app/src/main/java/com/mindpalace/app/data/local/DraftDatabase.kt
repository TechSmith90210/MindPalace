package com.mindpalace.app.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Upsert
import com.mindpalace.app.domain.editor.DocumentKey
import com.mindpalace.app.domain.editor.DocumentSnapshot
import com.mindpalace.app.domain.editor.Draft
import com.mindpalace.app.domain.editor.DraftStore

@Entity(tableName = "drafts", primaryKeys = ["accountId", "documentId"])
data class DraftEntity(
    val accountId: String,
    val documentId: String,
    val title: String,
    val description: String,
    val content: String,
    val baseVersion: String
)

@Dao
interface DraftDao {
    @Query("SELECT * FROM drafts WHERE accountId = :accountId AND documentId = :documentId")
    suspend fun find(accountId: String, documentId: String): DraftEntity?

    @Upsert
    suspend fun upsert(draft: DraftEntity)

    @Query("DELETE FROM drafts WHERE accountId = :accountId AND documentId = :documentId")
    suspend fun delete(accountId: String, documentId: String)
}

/** Excluded from backups in res/xml, because drafts hold private text. */
@Database(entities = [DraftEntity::class], version = 1, exportSchema = false)
abstract class DraftDatabase : RoomDatabase() {
    abstract fun drafts(): DraftDao
}

class RoomDraftStore(private val dao: DraftDao) : DraftStore {
    override suspend fun load(key: DocumentKey): Draft? =
        dao.find(key.accountId, key.documentId)?.let {
            Draft(key, DocumentSnapshot(it.title, it.description, it.content), it.baseVersion)
        }

    override suspend fun save(draft: Draft) = dao.upsert(
        DraftEntity(
            accountId = draft.key.accountId,
            documentId = draft.key.documentId,
            title = draft.snapshot.title,
            description = draft.snapshot.description,
            content = draft.snapshot.content,
            baseVersion = draft.baseVersion
        )
    )

    override suspend fun delete(key: DocumentKey) = dao.delete(key.accountId, key.documentId)
}
