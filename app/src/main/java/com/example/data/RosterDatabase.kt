package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

private const val FIELD_SEP = "\u001F"

@Entity(tableName = "roster_meta")
data class RosterMetaEntity(
    @PrimaryKey val id: Int = 1,
    val updatedAt: Long
)

@Entity(tableName = "roster_staff")
data class StaffEntity(
    @PrimaryKey val row: Int,
    val sortOrder: Int,
    val section: String, // "MAIN" or "CCS_TL"
    val groupName: String,
    val name: String,
    val daysPacked: String,
    val statsPacked: String
)

@Entity(tableName = "roster_comments")
data class CommentEntity(
    @PrimaryKey val coord: String,
    val author: String,
    val staff: String,
    val text: String
)

@Entity(tableName = "roster_ot")
data class OtEntity(
    @PrimaryKey val coord: String,
    val timeRange: String,
    val hours: Double,
    val updatedBy: String,
    val note: String
)

@Entity(tableName = "floor_managers")
data class FloorManagerEntity(
    @PrimaryKey val sortOrder: Int,
    val label: String,
    val daysPacked: String
)

@Entity(tableName = "admin_change_logs")
data class ChangeLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestamp: Long,
    val timeText: String,
    val type: String,
    val staff: String,
    val unit: String,
    val date: String,
    val fromShift: String,
    val toShift: String,
    val detail: String
)

@Dao
interface RosterDao {
    @Query("SELECT * FROM roster_meta WHERE id = 1 LIMIT 1")
    fun observeMeta(): Flow<RosterMetaEntity?>

    @Query("SELECT * FROM roster_staff ORDER BY sortOrder ASC")
    fun observeStaff(): Flow<List<StaffEntity>>

    @Query("SELECT * FROM roster_comments")
    fun observeComments(): Flow<List<CommentEntity>>

    @Query("SELECT * FROM roster_ot")
    fun observeOtEntries(): Flow<List<OtEntity>>

    @Query("SELECT * FROM floor_managers ORDER BY sortOrder ASC")
    fun observeFloorManagers(): Flow<List<FloorManagerEntity>>

    @Query("SELECT * FROM admin_change_logs ORDER BY id ASC")
    fun observeLogs(): Flow<List<ChangeLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeta(meta: RosterMetaEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStaff(items: List<StaffEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComments(items: List<CommentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOtEntries(items: List<OtEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFloorManagers(items: List<FloorManagerEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLogs(items: List<ChangeLogEntity>)

    @Query("DELETE FROM roster_meta")
    suspend fun clearMeta()

    @Query("DELETE FROM roster_staff")
    suspend fun clearStaff()

    @Query("DELETE FROM roster_comments")
    suspend fun clearComments()

    @Query("DELETE FROM roster_ot")
    suspend fun clearOtEntries()

    @Query("DELETE FROM floor_managers")
    suspend fun clearFloorManagers()

    @Query("DELETE FROM admin_change_logs")
    suspend fun clearLogs()

    @Transaction
    suspend fun replaceAll(
        meta: RosterMetaEntity,
        staff: List<StaffEntity>,
        comments: List<CommentEntity>,
        otEntries: List<OtEntity>,
        floorManagers: List<FloorManagerEntity>,
        logs: List<ChangeLogEntity>
    ) {
        clearStaff()
        clearComments()
        clearOtEntries()
        clearFloorManagers()
        clearLogs()
        insertMeta(meta)
        insertStaff(staff)
        insertComments(comments)
        insertOtEntries(otEntries)
        insertFloorManagers(floorManagers)
        insertLogs(logs)
    }

    @Transaction
    suspend fun clearAll() {
        clearMeta()
        clearStaff()
        clearComments()
        clearOtEntries()
        clearFloorManagers()
        clearLogs()
    }
}

@Database(
    entities = [
        RosterMetaEntity::class,
        StaffEntity::class,
        CommentEntity::class,
        OtEntity::class,
        FloorManagerEntity::class,
        ChangeLogEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class RosterDatabase : RoomDatabase() {
    abstract fun rosterDao(): RosterDao

    companion object {
        @Volatile
        private var INSTANCE: RosterDatabase? = null

        fun getInstance(context: Context): RosterDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RosterDatabase::class.java,
                    "agroroster_db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

class RosterRepository(private val dao: RosterDao) {

    private data class BaseDbRows(
        val meta: RosterMetaEntity?,
        val staffEntities: List<StaffEntity>,
        val commentEntities: List<CommentEntity>,
        val fmEntities: List<FloorManagerEntity>,
        val logEntities: List<ChangeLogEntity>
    )

    val snapshotFlow: Flow<RosterSnapshot> = combine(
        combine(
            dao.observeMeta(),
            dao.observeStaff(),
            dao.observeComments(),
            dao.observeFloorManagers(),
            dao.observeLogs()
        ) { meta, staffEntities, commentEntities, fmEntities, logEntities ->
            BaseDbRows(meta, staffEntities, commentEntities, fmEntities, logEntities)
        },
        dao.observeOtEntries()
    ) { base, otEntities ->
        if (base.meta == null || base.staffEntities.isEmpty()) {
            DefaultRosterData.defaultSnapshot()
        } else {
            val mainRows = base.staffEntities
                .filter { it.section == "MAIN" }
                .map { it.toModel() }
            val ccsTlRows = base.staffEntities
                .filter { it.section == "CCS_TL" }
                .map { it.toModel() }
            val comments = linkedMapOf<String, RosterComment>().apply {
                base.commentEntities.forEach { c ->
                    put(c.coord, RosterComment(author = c.author, staff = c.staff, text = c.text))
                }
            }
            val otMap = linkedMapOf<String, OtEntry>().apply {
                otEntities.forEach { ot ->
                    put(
                        ot.coord,
                        OtEntry(
                            timeRange = ot.timeRange,
                            hours = ot.hours,
                            updatedBy = ot.updatedBy,
                            note = ot.note
                        )
                    )
                }
            }
            val floorManagerRows = base.fmEntities.map { fm ->
                FloorManagerRow(
                    label = fm.label,
                    days = fm.daysPacked.split(FIELD_SEP).let { list ->
                        List(31) { idx -> list.getOrElse(idx) { "" } }
                    }
                )
            }
            val logs = base.logEntities.map { l ->
                AdminChangeLog(
                    timestamp = l.timestamp,
                    timeText = l.timeText,
                    type = l.type,
                    staff = l.staff,
                    unit = l.unit,
                    date = l.date,
                    from = l.fromShift,
                    to = l.toShift,
                    detail = l.detail
                )
            }
            RosterSnapshot(
                updatedAt = base.meta.updatedAt,
                comments = comments,
                otEntries = otMap,
                mainRows = mainRows,
                ccsTlRows = ccsTlRows,
                floorManagerRows = floorManagerRows,
                changeLogs = logs
            )
        }
    }.flowOn(Dispatchers.Default)

    suspend fun saveSnapshot(snapshot: RosterSnapshot) {
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val staffEntities = buildList {
                var order = 0
                snapshot.mainRows.forEach { s ->
                    add(s.toEntity(sortOrder = order++, section = "MAIN"))
                }
                snapshot.ccsTlRows.forEach { s ->
                    add(s.toEntity(sortOrder = order++, section = "CCS_TL"))
                }
            }
            val commentEntities = snapshot.comments.map { (coord, c) ->
                CommentEntity(coord = coord, author = c.author, staff = c.staff, text = c.text)
            }
            val otEntities = snapshot.otEntries.map { (coord, ot) ->
                OtEntity(
                    coord = coord,
                    timeRange = ot.timeRange,
                    hours = ot.hours,
                    updatedBy = ot.updatedBy,
                    note = ot.note
                )
            }
            val fmEntities = snapshot.floorManagerRows.mapIndexed { idx, fm ->
                FloorManagerEntity(
                    sortOrder = idx,
                    label = fm.label,
                    daysPacked = fm.days.joinToString(FIELD_SEP)
                )
            }
            val logEntities = snapshot.changeLogs.map { l ->
                ChangeLogEntity(
                    timestamp = l.timestamp,
                    timeText = l.timeText,
                    type = l.type,
                    staff = l.staff,
                    unit = l.unit,
                    date = l.date,
                    fromShift = l.from,
                    toShift = l.to,
                    detail = l.detail
                )
            }
            dao.replaceAll(
                meta = RosterMetaEntity(id = 1, updatedAt = now),
                staff = staffEntities,
                comments = commentEntities,
                otEntries = otEntities,
                floorManagers = fmEntities,
                logs = logEntities
            )
        }
    }

    suspend fun resetToDefault() {
        withContext(Dispatchers.IO) {
            dao.clearAll()
        }
    }

    private fun StaffRow.toEntity(sortOrder: Int, section: String): StaffEntity =
        StaffEntity(
            row = row,
            sortOrder = sortOrder,
            section = section,
            groupName = group,
            name = name,
            daysPacked = days.joinToString(FIELD_SEP),
            statsPacked = stats.joinToString(",")
        )

    private fun StaffEntity.toModel(): StaffRow {
        val daysList = daysPacked.split(FIELD_SEP)
        val statsList = statsPacked.split(",").mapNotNull { it.toIntOrNull() }
        return StaffRow(
            row = row,
            group = groupName,
            name = name,
            days = List(31) { idx -> daysList.getOrElse(idx) { "OFF" } },
            stats = List(maxOf(21, statsList.size)) { idx -> statsList.getOrElse(idx) { 0 } }
        )
    }
}
