package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "clipboard_items",
    indices = [Index(value = ["content"], unique = true)]
)
data class ClipboardItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val content: String,
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "text_shortcuts",
    indices = [Index(value = ["trigger"], unique = true)]
)
data class TextShortcut(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trigger: String,
    val expansion: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "user_words",
    indices = [Index(value = ["word", "language"], unique = true)]
)
data class UserWord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val word: String,
    val language: String, // "en" or "bn"
    val frequency: Int = 1,
    val lastUsedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "typing_stats")
data class TypingStats(
    @PrimaryKey val id: Int = 1,
    val totalKeystrokes: Long = 0L,
    val totalWords: Long = 0L,
    val totalGlideWords: Long = 0L,
    val totalVoiceWords: Long = 0L,
    val updatedAt: Long = System.currentTimeMillis()
)

@Dao
interface ClipboardDao {
    @Query("SELECT * FROM clipboard_items ORDER BY isPinned DESC, createdAt DESC")
    fun observeAll(): Flow<List<ClipboardItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ClipboardItem)

    @Query("UPDATE clipboard_items SET isPinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean)

    @Query("DELETE FROM clipboard_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM clipboard_items WHERE isPinned = 0")
    suspend fun clearUnpinned()

    @Query(
        "DELETE FROM clipboard_items WHERE isPinned = 0 AND id NOT IN " +
            "(SELECT id FROM clipboard_items WHERE isPinned = 0 ORDER BY createdAt DESC LIMIT :keepLimit)"
    )
    suspend fun trimUnpinned(keepLimit: Int)
}

@Dao
interface TextShortcutDao {
    @Query("SELECT * FROM text_shortcuts ORDER BY trigger ASC")
    fun observeAll(): Flow<List<TextShortcut>>

    @Query("SELECT * FROM text_shortcuts")
    suspend fun getAllNow(): List<TextShortcut>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(shortcut: TextShortcut)

    @Query("DELETE FROM text_shortcuts WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM text_shortcuts")
    suspend fun count(): Int
}

@Dao
interface UserWordDao {
    @Query("SELECT * FROM user_words ORDER BY frequency DESC, lastUsedAt DESC")
    fun observeAll(): Flow<List<UserWord>>

    @Query("SELECT * FROM user_words WHERE language = :language ORDER BY frequency DESC, lastUsedAt DESC LIMIT 500")
    suspend fun getTopByLanguage(language: String): List<UserWord>

    @Query("SELECT * FROM user_words WHERE word = :word AND language = :language LIMIT 1")
    suspend fun findExact(word: String, language: String): UserWord?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(word: UserWord)

    @Query("DELETE FROM user_words WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM user_words")
    suspend fun clearAll()
}

@Dao
interface TypingStatsDao {
    @Query("SELECT * FROM typing_stats WHERE id = 1")
    fun observe(): Flow<TypingStats?>

    @Query("SELECT * FROM typing_stats WHERE id = 1")
    suspend fun getNow(): TypingStats?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(stats: TypingStats)
}

@Entity(
    tableName = "emoji_mixes",
    indices = [Index(value = ["emojiA", "emojiB", "styleId"], unique = true)]
)
data class EmojiMixItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val emojiA: String,
    val emojiB: String,
    val styleId: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface EmojiMixDao {
    @Query("SELECT * FROM emoji_mixes ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<EmojiMixItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(mix: EmojiMixItem)

    @Query("DELETE FROM emoji_mixes WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Database(
    entities = [ClipboardItem::class, TextShortcut::class, UserWord::class, TypingStats::class, EmojiMixItem::class],
    version = 2,
    exportSchema = false
)
abstract class LipiDatabase : RoomDatabase() {
    abstract fun clipboardDao(): ClipboardDao
    abstract fun shortcutDao(): TextShortcutDao
    abstract fun userWordDao(): UserWordDao
    abstract fun statsDao(): TypingStatsDao
    abstract fun emojiMixDao(): EmojiMixDao

    companion object {
        @Volatile
        private var INSTANCE: LipiDatabase? = null

        fun getInstance(context: Context): LipiDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LipiDatabase::class.java,
                    "lipiboard.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
