package com.clothingfinder.app.data.checklist

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * S-15: Device-local checklist database using plain SQLite (consistent with OfflineCacheStore).
 *
 * Kept as a separate database file from OfflineCacheStore to avoid migration risk on
 * existing user data. Independently versioned starting at v1.
 *
 * OQ-24 (checklist lifecycle after logout/account deletion) is open and NOT implemented here.
 * The table has no user_id column; device-local data is shared across accounts on the same device.
 */
class ChecklistSqliteStore(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_CHECKLIST (
                outfit_id TEXT NOT NULL,
                listing_id TEXT NOT NULL,
                is_purchased INTEGER NOT NULL DEFAULT 0,
                PRIMARY KEY (outfit_id, listing_id)
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_CHECKLIST")
        onCreate(db)
    }

    // -------------------------------------------------------------------------
    // Write operations
    // -------------------------------------------------------------------------

    /** Insert or replace a row, setting purchase status explicitly. */
    fun upsert(outfitId: String, listingId: String, isPurchased: Boolean) {
        val values = ContentValues().apply {
            put("outfit_id", outfitId)
            put("listing_id", listingId)
            put("is_purchased", if (isPurchased) 1 else 0)
        }
        writableDatabase.insertWithOnConflict(TABLE_CHECKLIST, null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    /** Insert a row only if one does not already exist (preserves existing purchase status). */
    fun insertIfAbsent(outfitId: String, listingId: String) {
        val values = ContentValues().apply {
            put("outfit_id", outfitId)
            put("listing_id", listingId)
            put("is_purchased", 0)
        }
        writableDatabase.insertWithOnConflict(TABLE_CHECKLIST, null, values, SQLiteDatabase.CONFLICT_IGNORE)
    }

    /** Delete a single checklist row. */
    fun delete(outfitId: String, listingId: String) {
        writableDatabase.delete(
            TABLE_CHECKLIST,
            "outfit_id = ? AND listing_id = ?",
            arrayOf(outfitId, listingId),
        )
    }

    // -------------------------------------------------------------------------
    // Read operations
    // -------------------------------------------------------------------------

    /** Return all checklist rows for the given outfit. */
    fun getForOutfit(outfitId: String): List<ChecklistEntity> {
        val results = mutableListOf<ChecklistEntity>()
        readableDatabase.query(
            TABLE_CHECKLIST,
            arrayOf("outfit_id", "listing_id", "is_purchased"),
            "outfit_id = ?",
            arrayOf(outfitId),
            null, null, "listing_id ASC",
        ).use { cursor ->
            while (cursor.moveToNext()) {
                results.add(
                    ChecklistEntity(
                        outfitId = cursor.getString(0),
                        listingId = cursor.getString(1),
                        isPurchased = cursor.getInt(2) != 0,
                    )
                )
            }
        }
        return results
    }

    /** Return listing IDs currently stored for this outfit. */
    fun getListingIdsForOutfit(outfitId: String): List<String> {
        val results = mutableListOf<String>()
        readableDatabase.query(
            TABLE_CHECKLIST,
            arrayOf("listing_id"),
            "outfit_id = ?",
            arrayOf(outfitId),
            null, null, null,
        ).use { cursor ->
            while (cursor.moveToNext()) results.add(cursor.getString(0))
        }
        return results
    }

    companion object {
        private const val DB_NAME = "clothing_checklist.db"
        private const val DB_VERSION = 1
        private const val TABLE_CHECKLIST = "checklist_items"
    }
}

/**
 * S-15: ChecklistDataSource interface.
 *
 * All operations are device-local (SQLite only). No backend storage.
 * Status changes NEVER alter outfit composition (AC-19.4).
 * Independent per-item status (AC-19.5).
 */
interface ChecklistDataSource {
    /** Observe all checklist items for a given outfit as a cold Flow. */
    fun checklistForOutfit(outfitId: String): Flow<List<ChecklistEntity>>

    /**
     * Toggle the purchase status of a single item.
     * Does NOT affect any other item (AC-19.5).
     * Does NOT affect outfit composition (AC-19.4).
     */
    suspend fun setStatus(outfitId: String, listingId: String, isPurchased: Boolean)

    /**
     * Ensure checklist rows exist for every listing in [listingIds].
     * Rows that already exist are left untouched (preserving status).
     * New rows start as NOT_PURCHASED (AC-19.1 initial state).
     */
    suspend fun ensureItems(outfitId: String, listingIds: List<String>)

    /**
     * Reconcile checklist with the current outfit item set:
     * - Rows for listing IDs no longer in the outfit are deleted.
     * - New listing IDs get inserted as NOT_PURCHASED.
     * This is called after outfit add/remove/replace but NEVER modifies outfit composition.
     */
    suspend fun reconcile(outfitId: String, currentListingIds: List<String>)
}

/**
 * SQLite-backed implementation of [ChecklistDataSource].
 *
 * Uses [MutableStateFlow] to allow coroutine collectors to observe updates.
 * Each write operation updates the flow for the affected outfitId.
 */
class ChecklistRoomRepository(private val db: ChecklistSqliteStore) : ChecklistDataSource {

    // Per-outfit hot flows; created lazily.
    private val flows = mutableMapOf<String, MutableStateFlow<List<ChecklistEntity>>>()

    private fun flowFor(outfitId: String): MutableStateFlow<List<ChecklistEntity>> =
        flows.getOrPut(outfitId) { MutableStateFlow(db.getForOutfit(outfitId)) }

    override fun checklistForOutfit(outfitId: String): Flow<List<ChecklistEntity>> = flowFor(outfitId)

    override suspend fun setStatus(outfitId: String, listingId: String, isPurchased: Boolean) {
        db.upsert(outfitId, listingId, isPurchased)
        flowFor(outfitId).value = db.getForOutfit(outfitId)
    }

    override suspend fun ensureItems(outfitId: String, listingIds: List<String>) {
        listingIds.forEach { lid -> db.insertIfAbsent(outfitId, lid) }
        flowFor(outfitId).value = db.getForOutfit(outfitId)
    }

    override suspend fun reconcile(outfitId: String, currentListingIds: List<String>) {
        val existing = db.getListingIdsForOutfit(outfitId).toSet()
        val current = currentListingIds.toSet()
        (existing - current).forEach { removed -> db.delete(outfitId, removed) }
        (current - existing).forEach { added -> db.insertIfAbsent(outfitId, added) }
        flowFor(outfitId).value = db.getForOutfit(outfitId)
    }
}
