package com.clothingfinder.app.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.clothingfinder.app.data.api.ListingDto
import com.clothingfinder.app.data.wardrobe.api.FavouriteDto
import com.google.gson.Gson

interface OfflineCacheStore {
    fun saveListings(accountId: String, listings: List<ListingDto>)
    fun saveListingDetail(accountId: String, listing: ListingDto)
    fun getListings(accountId: String): List<ListingDto>
    fun getListing(accountId: String, listingId: String): ListingDto?
    fun saveFavourites(accountId: String, favourites: List<FavouriteDto>)
    fun getFavourites(accountId: String): List<FavouriteDto>
    /**
     * Permanently removes all cached listings and favourites for [accountId].
     *
     * Called by S-07 (account deletion) after the backend confirms deletion so
     * that no cached data for the deleted account survives on the device.
     * Account isolation is preserved: other accounts' rows are unaffected.
     *
     * S-08 coordination note: S-08 must call this method (or observe its effect)
     * before replaying any pending synchronisation operation for the same
     * account to prevent recreating deleted-account records.
     */
    fun clearAccount(accountId: String)
}

class SqliteOfflineCacheStore(
    context: Context,
    private val gson: Gson = Gson(),
) : SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION), OfflineCacheStore {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_LISTINGS (
                account_id TEXT NOT NULL,
                listing_id TEXT NOT NULL,
                json_payload TEXT NOT NULL,
                cached_at_ms INTEGER NOT NULL,
                is_detail INTEGER NOT NULL DEFAULT 0,
                PRIMARY KEY (account_id, listing_id)
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE $TABLE_FAVOURITES (
                account_id TEXT NOT NULL,
                favourite_id TEXT NOT NULL,
                listing_id TEXT NOT NULL,
                json_payload TEXT NOT NULL,
                cached_at_ms INTEGER NOT NULL,
                PRIMARY KEY (account_id, favourite_id)
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    override fun saveListings(accountId: String, listings: List<ListingDto>) {
        runCatching {
            val db = writableDatabase
            val now = System.currentTimeMillis()
            db.beginTransaction()
            try {
                for (listing in listings) {
                    val existingDetail = readListingDetailFlag(db, accountId, listing.id)
                    val merged = if (existingDetail != null && existingDetail.isDetail) {
                        listing.copy(
                            description = listing.description ?: existingDetail.dto.description,
                            lastUpdatedDate = listing.lastUpdatedDate ?: existingDetail.dto.lastUpdatedDate,
                        )
                    } else {
                        listing
                    }
                    upsertListingRow(
                        db = db,
                        accountId = accountId,
                        listing = merged,
                        now = now,
                        isDetail = existingDetail?.isDetail == true,
                    )
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }

    override fun saveListingDetail(accountId: String, listing: ListingDto) {
        runCatching {
            val db = writableDatabase
            upsertListingRow(
                db = db,
                accountId = accountId,
                listing = listing,
                now = System.currentTimeMillis(),
                isDetail = true,
            )
        }
    }

    override fun getListings(accountId: String): List<ListingDto> =
        runCatching {
            val db = readableDatabase
            val results = mutableListOf<ListingDto>()
            db.query(
                TABLE_LISTINGS,
                arrayOf("json_payload"),
                "account_id = ?",
                arrayOf(accountId),
                null,
                null,
                "cached_at_ms DESC",
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val json = cursor.getString(0)
                    runCatching { gson.fromJson(json, ListingDto::class.java) }
                        .getOrNull()
                        ?.let(results::add)
                }
            }
            results
        }.getOrDefault(emptyList())

    override fun getListing(accountId: String, listingId: String): ListingDto? =
        runCatching {
            val db = readableDatabase
            db.query(
                TABLE_LISTINGS,
                arrayOf("json_payload"),
                "account_id = ? AND listing_id = ?",
                arrayOf(accountId, listingId),
                null,
                null,
                null,
            ).use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                gson.fromJson(cursor.getString(0), ListingDto::class.java)
            }
        }.getOrNull()

    override fun saveFavourites(accountId: String, favourites: List<FavouriteDto>) {
        runCatching {
            val db = writableDatabase
            val now = System.currentTimeMillis()
            db.beginTransaction()
            try {
                db.delete(TABLE_FAVOURITES, "account_id = ?", arrayOf(accountId))
                for (favourite in favourites) {
                    val values = ContentValues().apply {
                        put("account_id", accountId)
                        put("favourite_id", favourite.id)
                        put("listing_id", favourite.listingId)
                        put("json_payload", gson.toJson(favourite))
                        put("cached_at_ms", now)
                    }
                    db.insertWithOnConflict(TABLE_FAVOURITES, null, values, SQLiteDatabase.CONFLICT_REPLACE)

                    val existingDetail = readListingDetailFlag(db, accountId, favourite.listing.id)
                    val merged = if (existingDetail != null && existingDetail.isDetail) {
                        favourite.listing.copy(
                            description = favourite.listing.description ?: existingDetail.dto.description,
                            lastUpdatedDate = favourite.listing.lastUpdatedDate ?: existingDetail.dto.lastUpdatedDate,
                        )
                    } else {
                        favourite.listing
                    }
                    upsertListingRow(
                        db = db,
                        accountId = accountId,
                        listing = merged,
                        now = now,
                        isDetail = existingDetail?.isDetail == true,
                    )
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }

    override fun getFavourites(accountId: String): List<FavouriteDto> =
        runCatching {
            val db = readableDatabase
            val results = mutableListOf<FavouriteDto>()
            db.query(
                TABLE_FAVOURITES,
                arrayOf("json_payload"),
                "account_id = ?",
                arrayOf(accountId),
                null,
                null,
                "cached_at_ms DESC",
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val json = cursor.getString(0)
                    runCatching { gson.fromJson(json, FavouriteDto::class.java) }
                        .getOrNull()
                        ?.let(results::add)
                }
            }
            results
        }.getOrDefault(emptyList())

    override fun clearAccount(accountId: String) {
        runCatching {
            val db = writableDatabase
            db.beginTransaction()
            try {
                db.delete(TABLE_LISTINGS, "account_id = ?", arrayOf(accountId))
                db.delete(TABLE_FAVOURITES, "account_id = ?", arrayOf(accountId))
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }

    private fun upsertListingRow(
        db: SQLiteDatabase,
        accountId: String,
        listing: ListingDto,
        now: Long,
        isDetail: Boolean,
    ) {
        val values = ContentValues().apply {
            put("account_id", accountId)
            put("listing_id", listing.id)
            put("json_payload", gson.toJson(listing))
            put("cached_at_ms", now)
            put("is_detail", if (isDetail) 1 else 0)
        }
        db.insertWithOnConflict(TABLE_LISTINGS, null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    private data class ExistingListingRecord(val dto: ListingDto, val isDetail: Boolean)

    private fun readListingDetailFlag(
        db: SQLiteDatabase,
        accountId: String,
        listingId: String,
    ): ExistingListingRecord? =
        db.query(
            TABLE_LISTINGS,
            arrayOf("json_payload", "is_detail"),
            "account_id = ? AND listing_id = ?",
            arrayOf(accountId, listingId),
            null,
            null,
            null,
        ).use { cursor ->
            if (!cursor.moveToFirst()) return@use null
            val dto = runCatching { gson.fromJson(cursor.getString(0), ListingDto::class.java) }.getOrNull()
                ?: return@use null
            ExistingListingRecord(dto = dto, isDetail = cursor.getInt(1) == 1)
        }

    private companion object {
        const val DB_NAME = "clothing_finder_cache.db"
        const val DB_VERSION = 1
        const val TABLE_LISTINGS = "cached_listings"
        const val TABLE_FAVOURITES = "cached_favourites"
    }
}
