package app.scalebration.data

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Update
import androidx.room.Upsert
import app.scalebration.backup.BackupDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.Instant
import java.time.LocalDate
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

/** Every change of the tables needs a new version and a migration; the user's data must survive. */
@Database(
    entities = [Coffee::class, Method::class, Grinder::class, Brew::class, Curve::class],
    version = 4,
    autoMigrations = [AutoMigration(1, 2), AutoMigration(2, 3), AutoMigration(3, 4)],
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun entryDao(): EntryDao
    abstract fun brewDao(): BrewDao
    abstract fun backupDao(): BackupDao
}

@Dao
interface EntryDao {
    @Query("SELECT * FROM coffees")
    fun coffees(): Flow<List<Coffee>>

    @Query("SELECT * FROM methods")
    fun methods(): Flow<List<Method>>

    @Query("SELECT * FROM grinders")
    fun grinders(): Flow<List<Grinder>>

    @Upsert
    suspend fun save(coffee: Coffee)

    @Upsert
    suspend fun save(method: Method)

    @Upsert
    suspend fun save(grinder: Grinder)

    @Delete
    suspend fun delete(coffee: Coffee)

    @Delete
    suspend fun delete(method: Method)

    @Delete
    suspend fun delete(grinder: Grinder)
}

@Dao
interface BrewDao {
    /** Newest first. */
    @Query("SELECT * FROM brews ORDER BY startedAt DESC, id DESC")
    fun brews(): Flow<List<Brew>>

    @Query("SELECT * FROM brews WHERE id = :id")
    suspend fun brew(id: Long): Brew?

    @Insert
    suspend fun insert(brew: Brew): Long

    @Update
    suspend fun update(brew: Brew)

    @Upsert
    suspend fun saveCurve(curve: Curve)

    @Query("SELECT * FROM curves WHERE brewId = :brewId")
    fun curve(brewId: Long): Flow<Curve?>

    /** Also deletes its curve. */
    @Query("DELETE FROM brews WHERE id = :id")
    suspend fun delete(id: Long)
}

class Converters {
    @TypeConverter
    fun toText(points: List<CurvePoint>): String = CurveText.write(points)

    @TypeConverter
    fun toPoints(text: String): List<CurvePoint> = CurveText.read(text)

    @TypeConverter
    fun toMillis(time: Instant): Long = time.toEpochMilli()

    @TypeConverter
    fun toInstant(millis: Long): Instant = Instant.ofEpochMilli(millis)

    @TypeConverter
    fun toEpochDay(date: LocalDate?): Long? = date?.toEpochDay()

    @TypeConverter
    fun toDate(epochDay: Long?): LocalDate? = epochDay?.let(LocalDate::ofEpochDay)
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, "scalebration.db").build()

    @Provides
    fun entryDao(database: AppDatabase): EntryDao = database.entryDao()

    @Provides
    fun brewDao(database: AppDatabase): BrewDao = database.brewDao()
}
