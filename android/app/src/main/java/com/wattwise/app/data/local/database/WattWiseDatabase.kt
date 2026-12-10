package com.wattwise.app.data.local.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.wattwise.app.data.local.dao.BillDao
import com.wattwise.app.data.local.dao.ChatDao
import com.wattwise.app.data.local.dao.MeterReadingDao
import com.wattwise.app.data.local.dao.OwnerDao
import com.wattwise.app.data.local.dao.PaymentDao
import com.wattwise.app.data.local.dao.RoomDao
import com.wattwise.app.data.local.dao.SettingsDao
import com.wattwise.app.data.local.dao.TenantDao
import com.wattwise.app.data.local.entity.AppSettingsEntity
import com.wattwise.app.data.local.entity.BillEntity
import com.wattwise.app.data.local.entity.BoardingHouseEntity
import com.wattwise.app.data.local.entity.ChatMessageEntity
import com.wattwise.app.data.local.entity.ChatSessionEntity
import com.wattwise.app.data.local.entity.MeterReadingEntity
import com.wattwise.app.data.local.entity.OwnerEntity
import com.wattwise.app.data.local.entity.PaymentEntity
import com.wattwise.app.data.local.entity.RateHistoryEntity
import com.wattwise.app.data.local.entity.RoomEntity
import com.wattwise.app.data.local.entity.TenantEntity

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        OwnerEntity::class,
        BoardingHouseEntity::class,
        RoomEntity::class,
        TenantEntity::class,
        MeterReadingEntity::class,
        BillEntity::class,
        PaymentEntity::class,
        AppSettingsEntity::class,
        RateHistoryEntity::class,
        ChatSessionEntity::class,
        ChatMessageEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(WattWiseConverters::class)
abstract class WattWiseDatabase : RoomDatabase() {
    abstract fun ownerDao(): OwnerDao
    abstract fun roomDao(): RoomDao
    abstract fun tenantDao(): TenantDao
    abstract fun meterReadingDao(): MeterReadingDao
    abstract fun billDao(): BillDao
    abstract fun paymentDao(): PaymentDao
    abstract fun settingsDao(): SettingsDao
    abstract fun chatDao(): ChatDao

    companion object {
        @Volatile
        private var INSTANCE: WattWiseDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tenants ADD COLUMN houseId INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE rate_history ADD COLUMN ownerId INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE chat_sessions ADD COLUMN ownerId INTEGER NOT NULL DEFAULT 1")
            }
        }

        fun getInstance(context: Context): WattWiseDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    WattWiseDatabase::class.java,
                    "wattwise_local.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
