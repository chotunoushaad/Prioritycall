package com.prioritycall.data.db.dao

import androidx.room.*
import com.prioritycall.data.db.entity.AutoAnswerConfigEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AutoAnswerConfigDao {

    @Query("SELECT * FROM auto_answer_configuration WHERE id = 0")
    suspend fun getConfig(): AutoAnswerConfigEntity?

    /** Reactive version — observed by Home and Settings screens. */
    @Query("SELECT * FROM auto_answer_configuration WHERE id = 0")
    fun getConfigFlow(): Flow<AutoAnswerConfigEntity?>

    /** INSERT OR REPLACE covers both first-launch insert and subsequent updates. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConfig(config: AutoAnswerConfigEntity)
}
