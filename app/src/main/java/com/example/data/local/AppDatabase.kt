package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities =
    [
      NewsEntity::class,
      WatchlistEntity::class,
      SourceStatusEntity::class,
      CustomSourceEntity::class,
    ],
  version = 3,
  exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
  abstract fun newsDao(): NewsDao
  abstract fun watchlistDao(): WatchlistDao
  abstract fun sourceStatusDao(): SourceStatusDao
  abstract fun customSourceDao(): CustomSourceDao

  companion object {
    @Volatile private var INSTANCE: AppDatabase? = null

    private val MIGRATION_2_3 =
      object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `custom_sources` (
              `id` TEXT NOT NULL,
              `nameFa` TEXT NOT NULL,
              `url` TEXT NOT NULL,
              `tierName` TEXT NOT NULL,
              `protocolName` TEXT NOT NULL,
              `isEnabled` INTEGER NOT NULL,
              `addedAtMillis` INTEGER NOT NULL,
              PRIMARY KEY(`id`)
            )
            """.trimIndent()
          )
        }
      }

    fun getInstance(context: Context): AppDatabase {
      return INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "listing_radar.db",
              )
              .addMigrations(MIGRATION_2_3)
              .fallbackToDestructiveMigration(dropAllTables = true)
              .build()
              .also { INSTANCE = it }
        }
    }
  }
}
