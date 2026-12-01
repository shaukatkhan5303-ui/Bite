package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.CartItemEntity
import com.example.data.model.MenuItemEntity
import com.example.data.model.OrderTicketEntity
import com.example.data.model.ShopkeeperAccountEntity

@Database(
    entities = [
        MenuItemEntity::class,
        CartItemEntity::class,
        OrderTicketEntity::class,
        ShopkeeperAccountEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class BiteQrDatabase : RoomDatabase() {
    abstract fun biteQrDao(): BiteQrDao

    companion object {
        @Volatile
        private var INSTANCE: BiteQrDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE menu_items ADD COLUMN isAvailable INTEGER NOT NULL DEFAULT 1"
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `shopkeeper_account` (
                        `id` INTEGER NOT NULL,
                        `shopName` TEXT NOT NULL,
                        `ownerName` TEXT NOT NULL,
                        `phoneNumber` TEXT NOT NULL,
                        `identityNumber` TEXT NOT NULL,
                        `email` TEXT NOT NULL,
                        `address` TEXT NOT NULL,
                        `profilePhotoPath` TEXT NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE menu_items ADD COLUMN imagePath TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE shopkeeper_account ADD COLUMN foodCartPhotoPath TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE shopkeeper_account ADD COLUMN currencyCode TEXT NOT NULL DEFAULT 'INR'")
                db.execSQL("ALTER TABLE shopkeeper_account ADD COLUMN foodCartTagline TEXT NOT NULL DEFAULT ''")
                db.execSQL("UPDATE menu_items SET priceCents = ((priceCents * 21) / 100) * 100 WHERE priceCents < 2500")
                db.execSQL("UPDATE cart_items SET unitPriceCents = ((unitPriceCents * 21) / 100) * 100 WHERE unitPriceCents < 2500")
            }
        }

        fun getInstance(context: Context): BiteQrDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BiteQrDatabase::class.java,
                    "biteqr_fastfood.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
