package com.example.carecircle

import androidx.room.*

/** Persisted supporting care records; each kind has a dedicated screen and validation. */
@Entity(tableName = "care_entries")
data class CareEntry(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val kind: String,
    val title: String,
    val detail: String = "",
    val date: String = "",
    val time: String = "",
    val notes: String = "",
    val extra: String = ""
)

@Dao
interface CareEntryDao {
    @Query("SELECT * FROM care_entries WHERE kind = :kind ORDER BY date, time, id DESC")
    suspend fun list(kind: String): List<CareEntry>
    @Query("SELECT * FROM care_entries WHERE id = :id")
    suspend fun find(id: Int): CareEntry?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(entry: CareEntry): Long
    @Delete suspend fun delete(entry: CareEntry)
}
