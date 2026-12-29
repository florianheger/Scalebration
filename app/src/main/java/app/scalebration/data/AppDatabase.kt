package app.scalebration.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Upsert
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.LocalDate
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

/** Every change of the tables needs a new version and a migration; the user's data must survive. */
@Database(entities = [Coffee::class, Method::class, Grinder::class], version = 1)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun entryDao(): EntryDao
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

class Converters {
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
}
