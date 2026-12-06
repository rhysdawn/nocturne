package io.github.rhysdawn.nocturne.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [TaskEntity::class, CheckInEntity::class, TemplateEntity::class, ReviewEntity::class],
    version = 1,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class NocturneDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun checkInDao(): CheckInDao
    abstract fun templateDao(): TemplateDao

    companion object {
        fun create(context: Context): NocturneDatabase =
            Room.databaseBuilder(context, NocturneDatabase::class.java, "nocturne.db").build()
    }
}
