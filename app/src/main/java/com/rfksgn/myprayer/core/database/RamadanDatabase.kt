package com.rfksgn.myprayer.core.database

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.rfksgn.myprayer.domain.model.FastingStatus
import com.rfksgn.myprayer.domain.model.RamadanDayLog
import kotlinx.coroutines.flow.Flow

@Immutable
@Entity(
    tableName = "ramadan_day_logs",
    primaryKeys = ["hijriYear", "ramadanDay"]
)
data class RamadanDayLogEntity(
    val hijriYear: Int,
    val ramadanDay: Int,
    val fastingStatus: String = FastingStatus.NONE.name,
    val fajrDone: Boolean = false,
    val dhuhrDone: Boolean = false,
    val asrDone: Boolean = false,
    val maghribDone: Boolean = false,
    val ishaDone: Boolean = false,
    val tarawihDone: Boolean = false,
    val quranDone: Boolean = false,
    val sahurDone: Boolean = false,
    val dhikrCharityDone: Boolean = false
)

fun RamadanDayLogEntity.toDomain(): RamadanDayLog = RamadanDayLog(
    hijriYear = hijriYear,
    ramadanDay = ramadanDay,
    fastingStatus = FastingStatus.fromName(fastingStatus),
    fajrDone = fajrDone,
    dhuhrDone = dhuhrDone,
    asrDone = asrDone,
    maghribDone = maghribDone,
    ishaDone = ishaDone,
    tarawihDone = tarawihDone,
    quranDone = quranDone,
    sahurDone = sahurDone,
    dhikrCharityDone = dhikrCharityDone
)

fun RamadanDayLog.toEntity(): RamadanDayLogEntity = RamadanDayLogEntity(
    hijriYear = hijriYear,
    ramadanDay = ramadanDay,
    fastingStatus = fastingStatus.name,
    fajrDone = fajrDone,
    dhuhrDone = dhuhrDone,
    asrDone = asrDone,
    maghribDone = maghribDone,
    ishaDone = ishaDone,
    tarawihDone = tarawihDone,
    quranDone = quranDone,
    sahurDone = sahurDone,
    dhikrCharityDone = dhikrCharityDone
)

@Dao
interface RamadanDao {
    @Query("SELECT * FROM ramadan_day_logs WHERE hijriYear = :hijriYear ORDER BY ramadanDay ASC")
    fun getLogsForYearFlow(hijriYear: Int): Flow<List<RamadanDayLogEntity>>

    @Query("SELECT * FROM ramadan_day_logs WHERE hijriYear = :hijriYear AND ramadanDay = :ramadanDay LIMIT 1")
    suspend fun getLog(hijriYear: Int, ramadanDay: Int): RamadanDayLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLog(log: RamadanDayLogEntity)
}

@Database(
    entities = [RamadanDayLogEntity::class],
    version = 1,
    exportSchema = false
)
abstract class RamadanDatabase : RoomDatabase() {
    abstract fun ramadanDao(): RamadanDao

    companion object {
        @Volatile
        private var INSTANCE: RamadanDatabase? = null

        fun getInstance(context: Context): RamadanDatabase {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    RamadanDatabase::class.java,
                    "myprayer_ramadan.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
