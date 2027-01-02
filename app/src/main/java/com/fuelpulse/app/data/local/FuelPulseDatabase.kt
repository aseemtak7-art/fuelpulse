package com.fuelpulse.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        VehicleEntity::class,
        FuelLogEntity::class,
        ServiceLogEntity::class,
        TripLogEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class FuelPulseDatabase : RoomDatabase() {
    abstract fun vehicleDao(): VehicleDao
    abstract fun fuelLogDao(): FuelLogDao
    abstract fun serviceLogDao(): ServiceLogDao
    abstract fun tripLogDao(): TripLogDao

    companion object {
        @Volatile
        private var INSTANCE: FuelPulseDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `reserveWarningKm` REAL NOT NULL DEFAULT 10.0")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `manualMileageKmpl` REAL")
            }
        }

        fun getInstance(context: Context): FuelPulseDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(appContext: Context): FuelPulseDatabase {
            return Room.databaseBuilder(
                appContext,
                FuelPulseDatabase::class.java,
                "fuelpulse.db"
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(Dispatchers.IO).launch {
                            seedDefaults(getInstance(appContext))
                        }
                    }
                })
                .fallbackToDestructiveMigration(dropAllTables = true)
                .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
                .build()
        }

        suspend fun seedDefaults(db: FuelPulseDatabase) {
            if (db.vehicleDao().count() > 0) return

            val day = 86_400_000L
            val now = System.currentTimeMillis()

            val vehicles = listOf(
                VehicleEntity(
                    id = "my_scooter",
                    name = "My Scooter",
                    type = "SCOOTER",
                    tankCapacityLiters = 5.0,
                    reserveWarningLiters = 1.0,
                    defaultPricePerLiter = 104.2,
                    estimatedDailyKm = 22.0,
                    fallbackMileageKmpl = 46.0,
                    serviceIntervalKm = 3_500.0,
                    serviceIntervalMonths = 4,
                    currentOdometerKm = 12_480.0
                ),
                VehicleEntity(
                    id = "my_bike",
                    name = "My Bike",
                    type = "BIKE",
                    tankCapacityLiters = 10.0,
                    reserveWarningLiters = 1.5,
                    defaultPricePerLiter = 104.2,
                    estimatedDailyKm = 30.0,
                    fallbackMileageKmpl = 55.0,
                    serviceIntervalKm = 4_000.0,
                    serviceIntervalMonths = 5,
                    currentOdometerKm = 18_550.0
                ),
                VehicleEntity(
                    id = "my_car",
                    name = "My Car",
                    type = "CAR",
                    tankCapacityLiters = 35.0,
                    reserveWarningLiters = 5.0,
                    defaultPricePerLiter = 104.2,
                    estimatedDailyKm = 35.0,
                    fallbackMileageKmpl = 16.0,
                    serviceIntervalKm = 10_000.0,
                    serviceIntervalMonths = 12,
                    currentOdometerKm = 24_200.0
                )
            )
            db.vehicleDao().upsertAll(vehicles)

            db.fuelLogDao().upsertAll(
                listOf(
                    FuelLogEntity("seed_f1", "my_scooter", now - 20 * day, 12_100.0, 4.10, 427.0, true, "City Petrol Pump"),
                    FuelLogEntity("seed_f2", "my_scooter", now - 12 * day, 12_290.0, 4.15, 432.0, true, "Main Road Pump"),
                    FuelLogEntity("seed_f3", "my_scooter", now - 3 * day, 12_480.0, 4.05, 422.0, true, "Station Refill"),
                    FuelLogEntity("seed_f4", "my_bike", now - 18 * day, 18_050.0, 8.20, 854.0, true, "Highway Pump"),
                    FuelLogEntity("seed_f5", "my_bike", now - 5 * day, 18_550.0, 8.05, 839.0, true, "City Pump")
                )
            )

            db.serviceLogDao().upsertAll(
                listOf(
                    ServiceLogEntity(
                        id = "seed_s1",
                        vehicleId = "my_scooter",
                        timestampMs = now - 78 * day,
                        odometerKm = 10_350.0,
                        costInr = 1_150.0,
                        notes = "Engine oil, air filter clean, brake check"
                    ),
                    ServiceLogEntity(
                        id = "seed_s2",
                        vehicleId = "my_bike",
                        timestampMs = now - 95 * day,
                        odometerKm = 16_100.0,
                        costInr = 890.0,
                        notes = "Oil change, chain lube, clutch adjustment"
                    )
                )
            )
        }
    }
}
