package app.scalebration.backup

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import app.scalebration.data.Brew
import app.scalebration.data.Coffee
import app.scalebration.data.Curve
import app.scalebration.data.Grinder
import app.scalebration.data.Method
import app.scalebration.settings.Settings
import java.time.Instant

/** Reads and replaces all tables at once. */
@Dao
abstract class BackupDao {

    @Transaction
    open suspend fun readAll(time: Instant, settings: Settings) = BackupData(
        exportedAt = time,
        coffees = coffees(),
        methods = methods(),
        grinders = grinders(),
        brews = brews(),
        curves = curves(),
        settings = settings,
    )

    @Transaction
    open suspend fun replaceAll(data: BackupData) {
        // Brews first, because they refer to the others; their curves are deleted with them.
        deleteBrews()
        deleteCoffees()
        deleteMethods()
        deleteGrinders()
        insertCoffees(data.coffees)
        insertMethods(data.methods)
        insertGrinders(data.grinders)
        insertBrews(data.brews)
        insertCurves(data.curves)
    }

    @Query("SELECT * FROM coffees ORDER BY id")
    protected abstract suspend fun coffees(): List<Coffee>

    @Query("SELECT * FROM methods ORDER BY id")
    protected abstract suspend fun methods(): List<Method>

    @Query("SELECT * FROM grinders ORDER BY id")
    protected abstract suspend fun grinders(): List<Grinder>

    @Query("SELECT * FROM brews ORDER BY id")
    protected abstract suspend fun brews(): List<Brew>

    @Query("SELECT * FROM curves ORDER BY brewId")
    protected abstract suspend fun curves(): List<Curve>

    @Query("DELETE FROM brews")
    protected abstract suspend fun deleteBrews()

    @Query("DELETE FROM coffees")
    protected abstract suspend fun deleteCoffees()

    @Query("DELETE FROM methods")
    protected abstract suspend fun deleteMethods()

    @Query("DELETE FROM grinders")
    protected abstract suspend fun deleteGrinders()

    @Insert
    protected abstract suspend fun insertCoffees(coffees: List<Coffee>)

    @Insert
    protected abstract suspend fun insertMethods(methods: List<Method>)

    @Insert
    protected abstract suspend fun insertGrinders(grinders: List<Grinder>)

    @Insert
    protected abstract suspend fun insertBrews(brews: List<Brew>)

    @Insert
    protected abstract suspend fun insertCurves(curves: List<Curve>)
}
