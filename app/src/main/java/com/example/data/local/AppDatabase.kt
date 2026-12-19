package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Room
import androidx.room.RoomDatabase

@Entity(tableName = "saved_declarations")
data class SavedDeclarationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val currencyCode: String,
    val exchangeRateToRwf: Double,
    val itemCount: Int,
    val totalCifRwf: Long,
    val totalTaxesRwf: Long,
    val grandLandedCostRwf: Long,
    val payloadJson: String,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "cached_fx_rates")
data class CachedFxRateEntity(
    @PrimaryKey val currencyCode: String,
    val rateToRwf: Double,
    val updatedAtMillis: Long
)

@Entity(tableName = "app_preferences")
data class AppPreferenceEntity(
    @PrimaryKey val key: String,
    val value: String
)

@Database(
    entities = [
        SavedDeclarationEntity::class,
        CachedFxRateEntity::class,
        AppPreferenceEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun declarationDao(): DeclarationDao
    abstract fun fxRateDao(): FxRateDao
    abstract fun preferenceDao(): PreferenceDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "dutycalc_local.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
