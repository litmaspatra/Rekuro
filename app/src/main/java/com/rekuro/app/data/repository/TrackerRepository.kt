package com.rekuro.app.data.repository

import com.rekuro.app.data.local.dao.OccurrenceDao
import com.rekuro.app.data.local.dao.ReasonDefDao
import com.rekuro.app.data.local.dao.StatusDefDao
import com.rekuro.app.data.local.dao.TrackerDao
import com.rekuro.app.data.local.entity.Occurrence
import com.rekuro.app.data.local.entity.ReasonDef
import com.rekuro.app.data.local.entity.StatusDef
import com.rekuro.app.data.local.entity.Tracker
import com.rekuro.app.data.local.entity.TrackerWithDetails
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.Clock

class TrackerRepository(
    private val trackerDao: TrackerDao,
    private val occurrenceDao: OccurrenceDao,
    private val statusDefDao: StatusDefDao,
    private val reasonDefDao: ReasonDefDao
) {

    fun observeActiveTrackers(): Flow<List<TrackerWithDetails>> =
        trackerDao.observeActiveWithDetails()

    fun observeArchivedTrackers(): Flow<List<TrackerWithDetails>> =
        trackerDao.observeArchivedWithDetails()

    fun observeTracker(trackerId: Long): Flow<TrackerWithDetails?> =
        trackerDao.observeWithDetails(trackerId)

    fun observeActiveTrackerCount(): Flow<Int> = trackerDao.observeActiveTrackerCount()

    suspend fun archiveTracker(trackerId: Long) = trackerDao.archive(trackerId)

    suspend fun unarchiveTracker(trackerId: Long) = trackerDao.unarchive(trackerId)

    suspend fun deleteTracker(tracker: Tracker) = trackerDao.delete(tracker)

    /**
     * Creates a tracker along with its occurrences, statuses, and reasons in one
     * call, so the tracker-creation wizard (Part 2) can submit everything at
     * once without the UI needing to know about insert ordering / FK dependency.
     *
     * Statuses/reasons are provided by the caller (built from either a template
     * like "Milk" or a fully custom setup) rather than hardcoded here, so this
     * repository doesn't need to know about product-level tracker templates.
     */
    suspend fun createTracker(
        tracker: Tracker,
        occurrences: List<Occurrence>,
        statuses: List<StatusDef>,
        reasons: List<ReasonDef>
    ): Long {
        require(statuses.any { it.isDefault }) {
            "A tracker must have exactly one default status before it can be created."
        }
        val trackerId = trackerDao.insert(tracker.copy(createdAt = Clock.System.now()))

        occurrenceDao.insertAll(occurrences.map { it.copy(trackerId = trackerId) })
        statusDefDao.insertAll(statuses.map { it.copy(trackerId = trackerId) })
        if (reasons.isNotEmpty()) {
            reasonDefDao.insertAll(reasons.map { it.copy(trackerId = trackerId) })
        }
        return trackerId
    }

    suspend fun updateTracker(tracker: Tracker) = trackerDao.update(tracker)

    suspend fun addOccurrence(occurrence: Occurrence) = occurrenceDao.insert(occurrence)
    suspend fun updateOccurrence(occurrence: Occurrence) = occurrenceDao.update(occurrence)
    suspend fun deleteOccurrence(occurrence: Occurrence) = occurrenceDao.delete(occurrence)

    suspend fun addStatus(status: StatusDef) = statusDefDao.insert(status)
    suspend fun updateStatus(status: StatusDef) = statusDefDao.update(status)
    suspend fun deleteStatus(status: StatusDef) = statusDefDao.delete(status)

    suspend fun addReason(reason: ReasonDef) = reasonDefDao.insert(reason)
    suspend fun deleteReason(reason: ReasonDef) = reasonDefDao.delete(reason)

    /** Persists a new order for a tracker's reasons -- pass the full list in
     *  the order you want them stored in; sortOrder is rewritten to match. */
    suspend fun reorderReasons(reasonsInNewOrder: List<ReasonDef>) {
        val changed = reasonsInNewOrder.mapIndexedNotNull { index, reason ->
            reason.copy(sortOrder = index).takeIf { reason.sortOrder != index }
        }
        if (changed.isNotEmpty()) reasonDefDao.updateAll(changed)
    }
}
