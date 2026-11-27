package ua.kpi.geothermal.rgr.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "rgr_wells")
data class WellEntity(
    @PrimaryKey(autoGenerate = true) val wellId: Long = 0,
    val name: String,
    val lat: Double,
    val lon: Double,
    val status: String
)

@Entity(
    tableName = "rgr_readings",
    foreignKeys = [
        ForeignKey(
            entity = WellEntity::class,
            parentColumns = ["wellId"],
            childColumns = ["wellId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("wellId")]
)
data class ReadingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val wellId: Long,
    val temperatureC: Double,
    val pressureBar: Double,
    val powerMw: Double,
    val timestampMs: Long = System.currentTimeMillis()
)

@Dao
interface RgrGeothermalDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWell(well: WellEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReading(reading: ReadingEntity)

    @Delete
    suspend fun deleteReading(reading: ReadingEntity)

    @Query("SELECT * FROM rgr_wells ORDER BY wellId ASC")
    fun observeWells(): Flow<List<WellEntity>>

    @Query("SELECT * FROM rgr_readings ORDER BY id DESC")
    fun observeReadings(): Flow<List<ReadingEntity>>

    @Query("SELECT COUNT(*) FROM rgr_wells")
    suspend fun countWells(): Int
}

@Database(entities = [WellEntity::class, ReadingEntity::class], version = 1, exportSchema = false)
abstract class RgrDatabase : RoomDatabase() {
    abstract fun dao(): RgrGeothermalDao

    companion object {
        @Volatile private var INSTANCE: RgrDatabase? = null

        fun getInstance(context: Context): RgrDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RgrDatabase::class.java,
                    "rgr_geothermal.db"
                ).build().also { INSTANCE = it }
            }
    }
}
