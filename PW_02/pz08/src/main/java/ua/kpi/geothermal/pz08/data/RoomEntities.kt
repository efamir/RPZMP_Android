package ua.kpi.geothermal.pz08.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/** Таблиця геотермальних свердловин. */
@Entity(tableName = "wells")
data class WellEntity(
    @PrimaryKey(autoGenerate = true) val wellId: Long = 0,
    val name: String,
    val zone: String
)

/** Таблиця вимірів параметрів із зовнішнім ключем на свердловину. */
@Entity(
    tableName = "measurements",
    foreignKeys = [
        ForeignKey(
            entity = WellEntity::class,
            parentColumns = ["wellId"],
            childColumns = ["ownerWellId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("ownerWellId")]
)
data class MeasurementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerWellId: Long,
    val temperatureC: Double,
    val powerMw: Double,
    val pressureBar: Double
)

/** Зв'язок 1:N між свердловиною та її замірами. */
data class WellWithMeasurements(
    @Embedded val well: WellEntity,
    @Relation(parentColumn = "wellId", entityColumn = "ownerWellId")
    val measurements: List<MeasurementEntity>
)

@Dao
interface GeothermalDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWell(well: WellEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeasurement(item: MeasurementEntity)

    @Delete
    suspend fun deleteMeasurement(item: MeasurementEntity)

    @Query("SELECT * FROM wells ORDER BY wellId ASC")
    fun observeWells(): Flow<List<WellEntity>>

    @Transaction
    @Query("SELECT * FROM wells ORDER BY wellId ASC")
    fun observeWellsWithMeasurements(): Flow<List<WellWithMeasurements>>

    @Query("SELECT COUNT(*) FROM wells")
    suspend fun countWells(): Int

    @Query("SELECT * FROM measurements WHERE (:wellId = 0 OR ownerWellId = :wellId) ORDER BY powerMw DESC")
    fun observeFilteredByPowerDesc(wellId: Long): Flow<List<MeasurementEntity>>

    @Query("SELECT * FROM measurements WHERE (:wellId = 0 OR ownerWellId = :wellId) ORDER BY temperatureC DESC")
    fun observeFilteredByTempDesc(wellId: Long): Flow<List<MeasurementEntity>>
}

@Database(entities = [WellEntity::class, MeasurementEntity::class], version = 1, exportSchema = false)
abstract class GeothermalDatabase : RoomDatabase() {
    abstract fun dao(): GeothermalDao

    companion object {
        @Volatile private var INSTANCE: GeothermalDatabase? = null

        fun getInstance(context: Context): GeothermalDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GeothermalDatabase::class.java,
                    "geothermal_pw02.db"
                ).build().also { INSTANCE = it }
            }
    }
}
