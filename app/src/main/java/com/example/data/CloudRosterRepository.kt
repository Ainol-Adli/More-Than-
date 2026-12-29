package com.example.data

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

const val ACTIVE_ROSTER_DOC_ID = "jan_2027"
const val BOOTSTRAPPED_ADMIN_EMAIL = "payjackers@gmail.com"
private const val MAX_CLOUD_CHANGE_LOGS = 100

@Keep
@IgnoreExtraProperties
data class CloudRosterState(
    val exists: Boolean = false,
    val snapshot: RosterSnapshot? = null,
    val updatedBy: String = "",
    val updatedAt: Timestamp? = null,
    val createdAt: Timestamp? = null,
    val ownerId: String = ""
)

@Keep
@IgnoreExtraProperties
data class CloudUserPreferences(
    val userId: String = "",
    val pinnedStaffRow: Long? = null,
    val rememberDefaultFilters: Boolean = false,
    val defaultGroupFilter: String = "all",
    val defaultShiftFilter: String = "all",
    val defaultCompactDaily: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

class CloudRosterRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    suspend fun checkIsAdmin(
        userId: String,
        email: String?,
        emailVerified: Boolean
    ): Boolean {
        if (userId.isBlank()) return false
        if (emailVerified && email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = false)) {
            return true
        }
        val path = "admins/$userId"
        return try {
            val doc = db.collection("admins").document(userId).get().await()
            doc.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            false
        }
    }

    fun observeRoster(userId: String, rosterId: String = ACTIVE_ROSTER_DOC_ID): Flow<CloudRosterState> = flow {
        require(userId.isNotBlank()) { "Authenticated UID is required before observing roster." }
        val path = "rosters/$rosterId"
        emitAll(
            db.collection("rosters").document(rosterId)
                .snapshots()
                .map { doc -> doc.toCloudRosterState() }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveRoster(
        snapshot: RosterSnapshot,
        updatedBy: String,
        existingMeta: CloudRosterState?,
        rosterId: String = ACTIVE_ROSTER_DOC_ID
    ): Result<Unit> {
        val path = "rosters/$rosterId"
        return try {
            val uid = requireUserId()
            val safeUpdatedBy = updatedBy.trim().ifEmpty { uid.take(12) }.take(120)
            val docRef = db.collection("rosters").document(rosterId)

            val mainRowsPayload = snapshot.mainRows.take(60).map { it.toCloudMap() }
            val ccsTlRowsPayload = snapshot.ccsTlRows.take(40).map { it.toCloudMap() }
            val fmRowsPayload = snapshot.floorManagerRows.take(10).map { it.toCloudMap() }
            val commentsPayload = snapshot.comments.entries.take(500).associate { (coord, c) ->
                coord to mapOf(
                    "author" to c.author.take(120),
                    "staff" to c.staff.take(120),
                    "text" to c.text.take(500)
                )
            }
            val otPayload = snapshot.otEntries.entries.take(500).associate { (coord, ot) ->
                coord to mapOf(
                    "timeRange" to ot.timeRange.take(80),
                    "hours" to ot.hours,
                    "updatedBy" to ot.updatedBy.take(120),
                    "note" to ot.note.take(300)
                )
            }
            val logsPayload = snapshot.changeLogs.take(MAX_CLOUD_CHANGE_LOGS).map { l ->
                mapOf(
                    "timestamp" to l.timestamp,
                    "timeText" to l.timeText.take(60),
                    "type" to l.type.take(24),
                    "staff" to l.staff.take(120),
                    "unit" to l.unit.take(40),
                    "date" to l.date.take(60),
                    "from" to l.from.take(40),
                    "to" to l.to.take(40),
                    "detail" to l.detail.take(300)
                )
            }

            val knownExists = existingMeta?.exists == true || docRef.get().await().exists()
            if (!knownExists) {
                val createPayload = mapOf(
                    "monthKey" to rosterId,
                    "ownerId" to uid,
                    "mainRows" to mainRowsPayload,
                    "ccsTlRows" to ccsTlRowsPayload,
                    "floorManagerRows" to fmRowsPayload,
                    "comments" to commentsPayload,
                    "otEntries" to otPayload,
                    "changeLogs" to logsPayload,
                    "updatedBy" to safeUpdatedBy,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            } else {
                val updatePayload = mapOf(
                    "mainRows" to mainRowsPayload,
                    "ccsTlRows" to ccsTlRowsPayload,
                    "floorManagerRows" to fmRowsPayload,
                    "comments" to commentsPayload,
                    "otEntries" to otPayload,
                    "changeLogs" to logsPayload,
                    "updatedBy" to safeUpdatedBy,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeUserPreferences(userId: String): Flow<CloudUserPreferences?> = flow {
        require(userId.isNotBlank()) { "Authenticated UID is required before observing preferences." }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { doc ->
                    if (!doc.exists()) {
                        null
                    } else {
                        val data = doc.data ?: return@map null
                        val tsCreated = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        val tsUpdated = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        CloudUserPreferences(
                            userId = data["userId"] as? String ?: userId,
                            pinnedStaffRow = (data["pinnedStaffRow"] as? Number)?.toLong(),
                            rememberDefaultFilters = data["rememberDefaultFilters"] as? Boolean ?: false,
                            defaultGroupFilter = data["defaultGroupFilter"] as? String ?: "all",
                            defaultShiftFilter = data["defaultShiftFilter"] as? String ?: "all",
                            defaultCompactDaily = data["defaultCompactDaily"] as? Boolean ?: false,
                            createdAt = tsCreated,
                            updatedAt = tsUpdated
                        )
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveUserPreferences(prefs: UserPreferences): Result<Unit> {
        val uidOrPlaceholder = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uidOrPlaceholder"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            val exists = docRef.get().await().exists()
            val pinned = prefs.pinnedStaffRow?.takeIf { it in 1..500 }?.toLong()

            if (!exists) {
                val payload = mapOf(
                    "userId" to uid,
                    "pinnedStaffRow" to pinned,
                    "rememberDefaultFilters" to prefs.rememberDefaultFilters,
                    "defaultGroupFilter" to prefs.defaultGroupFilter.take(40),
                    "defaultShiftFilter" to prefs.defaultShiftFilter.take(40),
                    "defaultCompactDaily" to prefs.defaultCompactDaily,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updatePayload = mutableMapOf<String, Any>(
                    "rememberDefaultFilters" to prefs.rememberDefaultFilters,
                    "defaultGroupFilter" to prefs.defaultGroupFilter.take(40),
                    "defaultShiftFilter" to prefs.defaultShiftFilter.take(40),
                    "defaultCompactDaily" to prefs.defaultCompactDaily,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                updatePayload["pinnedStaffRow"] = pinned ?: FieldValue.delete()
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun StaffRow.toCloudMap(): Map<String, Any> = mapOf(
        "row" to row.toLong(),
        "group" to group.take(40),
        "name" to name.take(120),
        "days" to days.take(31).map { it.take(20) },
        "stats" to stats.take(25).map { it.toLong() }
    )

    private fun FloorManagerRow.toCloudMap(): Map<String, Any> = mapOf(
        "label" to label.take(80),
        "days" to days.take(31).map { it.take(40) }
    )

    private fun DocumentSnapshot.toCloudRosterState(): CloudRosterState {
        if (!exists()) return CloudRosterState(exists = false)
        val data = data ?: return CloudRosterState(exists = false)

        val updatedTs = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val createdTs = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val updatedBy = data["updatedBy"] as? String ?: ""
        val ownerId = data["ownerId"] as? String ?: ""

        val mainRows = parseStaffList(data["mainRows"])
        val ccsTlRows = parseStaffList(data["ccsTlRows"])
        val fmRows = parseFmList(data["floorManagerRows"])
        val comments = parseComments(data["comments"])
        val otEntries = parseOtEntries(data["otEntries"])
        val logs = parseLogs(data["changeLogs"])

        val fallback = DefaultRosterData.defaultSnapshot()
        val snap = RosterSnapshot(
            updatedAt = updatedTs?.toDate()?.time ?: System.currentTimeMillis(),
            comments = comments,
            otEntries = otEntries,
            mainRows = if (mainRows.isNotEmpty()) mainRows else fallback.mainRows,
            ccsTlRows = if (ccsTlRows.isNotEmpty()) ccsTlRows else fallback.ccsTlRows,
            floorManagerRows = if (fmRows.isNotEmpty()) fmRows else fallback.floorManagerRows,
            changeLogs = logs
        )

        return CloudRosterState(
            exists = true,
            snapshot = snap,
            updatedBy = updatedBy,
            updatedAt = updatedTs,
            createdAt = createdTs,
            ownerId = ownerId
        )
    }

    private fun parseStaffList(raw: Any?): List<StaffRow> {
        val list = raw as? List<*> ?: return emptyList()
        return list.mapNotNull { entry ->
            val m = entry as? Map<*, *> ?: return@mapNotNull null
            val row = (m["row"] as? Number)?.toInt() ?: return@mapNotNull null
            val group = m["group"] as? String ?: return@mapNotNull null
            val name = m["name"] as? String ?: return@mapNotNull null
            val rawDays = (m["days"] as? List<*>)?.map { it as? String ?: "OFF" } ?: emptyList()
            val rawStats = (m["stats"] as? List<*>)?.map { (it as? Number)?.toInt() ?: 0 } ?: emptyList()
            StaffRow(
                row = row,
                group = group,
                name = name,
                days = List(31) { idx -> rawDays.getOrElse(idx) { "OFF" } },
                stats = List(maxOf(21, rawStats.size)) { idx -> rawStats.getOrElse(idx) { 0 } }
            )
        }
    }

    private fun parseFmList(raw: Any?): List<FloorManagerRow> {
        val list = raw as? List<*> ?: return emptyList()
        return list.mapNotNull { entry ->
            val m = entry as? Map<*, *> ?: return@mapNotNull null
            val label = m["label"] as? String ?: return@mapNotNull null
            val rawDays = (m["days"] as? List<*>)?.map { it as? String ?: "" } ?: emptyList()
            FloorManagerRow(
                label = label,
                days = List(31) { idx -> rawDays.getOrElse(idx) { "" } }
            )
        }
    }

    private fun parseComments(raw: Any?): Map<String, RosterComment> {
        val map = raw as? Map<*, *> ?: return emptyMap()
        val out = linkedMapOf<String, RosterComment>()
        map.forEach { (k, v) ->
            val key = k as? String ?: return@forEach
            val m = v as? Map<*, *> ?: return@forEach
            val text = m["text"] as? String ?: return@forEach
            out[key] = RosterComment(
                author = m["author"] as? String ?: RosterLogic.DEFAULT_AUTHOR,
                staff = m["staff"] as? String ?: "",
                text = text
            )
        }
        return out
    }

    private fun parseOtEntries(raw: Any?): Map<String, OtEntry> {
        val map = raw as? Map<*, *> ?: return emptyMap()
        val out = linkedMapOf<String, OtEntry>()
        map.forEach { (k, v) ->
            val key = k as? String ?: return@forEach
            val m = v as? Map<*, *> ?: return@forEach
            val timeRange = m["timeRange"] as? String ?: return@forEach
            out[key] = OtEntry(
                timeRange = timeRange,
                hours = (m["hours"] as? Number)?.toDouble() ?: 0.0,
                updatedBy = m["updatedBy"] as? String ?: RosterLogic.DEFAULT_AUTHOR,
                note = m["note"] as? String ?: ""
            )
        }
        return out
    }

    private fun parseLogs(raw: Any?): List<AdminChangeLog> {
        val list = raw as? List<*> ?: return emptyList()
        return list.mapNotNull { entry ->
            val m = entry as? Map<*, *> ?: return@mapNotNull null
            AdminChangeLog(
                timestamp = (m["timestamp"] as? Number)?.toLong() ?: 0L,
                timeText = m["timeText"] as? String ?: "",
                type = m["type"] as? String ?: "SHIFT",
                staff = m["staff"] as? String ?: "",
                unit = m["unit"] as? String ?: "",
                date = m["date"] as? String ?: "",
                from = m["from"] as? String ?: "",
                to = m["to"] as? String ?: "",
                detail = m["detail"] as? String ?: ""
            )
        }
    }
}
