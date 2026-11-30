package com.example.rnd_transit_mtl.data.trips

import com.example.rnd_transit_mtl.data.remote.dto.TripDto
import com.example.rnd_transit_mtl.data.remote.dto.toDomainOrNull
import com.example.rnd_transit_mtl.data.remote.dto.toDto
import com.example.rnd_transit_mtl.data.supabase.SupabaseBackend
import com.example.rnd_transit_mtl.data.remote.dto.TripReviewDto
import com.example.rnd_transit_mtl.model.review.TripReview
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonArray
import com.example.rnd_transit_mtl.model.ids.TripId
import com.example.rnd_transit_mtl.model.ids.UserId
import com.example.rnd_transit_mtl.model.trip.Trip
import com.example.rnd_transit_mtl.model.trip.TripStatus
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject

internal class SupabaseTripRepository(
    private val ownerId: UserId,
    private val client: SupabaseClient = SupabaseBackend.client,
) : TripRepository {
    private val finalStatuses = listOf("completed", "cancelled")
    private val historyColumns = Columns.raw(
        "*,review:reviews(overall,quality,interesting,fun,comment,image_url)"
    )
    private val writeJson = Json { encodeDefaults = true }
    // The shared database can add columns (such as group_trip_id) before this
    // client uses them. History and save read-back both select the full row.
    private val readJson = Json { ignoreUnknownKeys = true }

    override suspend fun importGuestTrips(transfer: GuestTripTransfer) {
        require(transfer.owner == ownerId.value)
        require(transfer.trips.all { it.ownerId == null })
        client.postgrest.rpc(
            "import_guest_trips",
            JsonObject(
                mapOf(
                    "p_owner" to JsonPrimitive(ownerId.value),
                    "p_transfer" to JsonPrimitive(transfer.token),
                    "p_trips" to writeJson.encodeToJsonElement(transfer.trips.map { it.toDto() }),
                )
            ),
        )
    }

    override suspend fun saveFinalTrip(trip: Trip): Trip {
        require(trip.status == TripStatus.Completed ||
                trip.status == TripStatus.Cancelled) {
            "Only completed or cancelled trips can be saved."
        }
        require(trip.ownerId == null || trip.ownerId == ownerId) {
            "The trip belongs to a different account."
        }

        val ownedTrip = trip.copy(ownerId = ownerId)
        val fields = writeJson.encodeToJsonElement(ownedTrip.toDto()).jsonObject

        // The DTO includes an embedded review for reads. Reviews are a separate table.
        val payload = JsonObject((fields - "review").filterNot { (name, value) ->
            name == "journey" && value == JsonNull
        })
        client.from("trips").upsert(payload) {
            onConflict = "id"
            ignoreDuplicates = true
        }

        val stored = checkNotNull(getTrip(trip.id)) {
            "The saved trip could not be read back."
        }
        // A prior insert may have succeeded before its response was lost. Remote edits
        // must not prevent acknowledging that insert; only record identity is stable.
        check(stored.id == ownedTrip.id &&
                stored.ownerId == ownedTrip.ownerId &&
                stored.createdAt == ownedTrip.createdAt) {
            "The trip ID is already associated with a different record."
        }
        return stored
    }

    override suspend fun listHistory(): List<Trip> =
        client.from("trips").select(historyColumns) {
            filter {
                eq("owner_id", ownerId.value)
                isIn("status", finalStatuses)
            }
        }.data.decodeTrips()
            .map { it.requireTrip() }
            .sortedByDescending { it.completedAt ?: it.cancelledAt ?: it.createdAt }

    override suspend fun listHistoryTitles(): List<String> = buildList {
        val pageSize = 500
        var offset = 0L
        do {
            val page = client.from("trips").select(Columns.list("title")) {
                filter {
                    eq("owner_id", ownerId.value)
                    isIn("status", finalStatuses)
                }
                order("id", Order.ASCENDING)
                range(offset until offset + pageSize)
            }.decodeList<TripTitle>()
            addAll(page.map(TripTitle::title))
            offset += pageSize
        } while (page.size == pageSize)
    }

    @Serializable
    private data class TripTitle(val title: String)

    override suspend fun getTrip(id: TripId): Trip? =
        client.from("trips").select(historyColumns) {
            filter {
                eq("owner_id", ownerId.value)
                eq("id", id.value)
                isIn("status", finalStatuses)
            }
        }.data.decodeTrips().singleOrNull()?.requireTrip()

    override suspend fun updateTrip(id: TripId, title: String, description: String): Boolean {
        require(title.isNotBlank() && description.isNotBlank())
        return client.from("trips").update({
            set("title", title.trim())
            set("description", description.trim())
        }) {
            filter {
                eq("owner_id", ownerId.value)
                eq("id", id.value)
                isIn("status", finalStatuses)
            }
            select(Columns.raw("id"))
        }.let { Json.parseToJsonElement(it.data).jsonArray.isNotEmpty() }
    }

    override suspend fun deleteTrip(id: TripId) {
        client.from("trips").delete {
            filter {
                eq("owner_id", ownerId.value)
                eq("id", id.value)
                isIn("status", finalStatuses)
            }
        }
    }

    override suspend fun saveReview(tripId: TripId, review: TripReview): TripReview {
        val fields = writeJson.encodeToJsonElement(
            TripReviewDto(review.overall, review.quality, review.interesting, review.`fun`, review.comment, review.imageUrl)
        ).jsonObject
        val stored = client.postgrest.rpc(
            "save_trip_review",
            JsonObject(mapOf("p_trip_id" to JsonPrimitive(tripId.value), "p_review" to fields)),
        ).decodeSingle<TripReviewDto>()
        return TripReview(stored.overall, stored.quality, stored.interesting, stored.funRating, stored.comment, stored.imageUrl)
    }

    override suspend fun deleteReview(tripId: TripId) {
        client.from("reviews").delete {
            filter { eq("trip_id", tripId.value) }
        }
    }

    private fun String.decodeTrips(): List<TripDto> =
        Json.parseToJsonElement(this).jsonArray.map { element ->
            val row = element.jsonObject
            // The reverse relationship can be represented as an array by PostgREST.
            val embeddedReview = row["review"]
            val normalized = if (embeddedReview is JsonArray) {
                check(embeddedReview.size <= 1) { "Multiple reviews for one trip." }
                JsonObject(row + ("review" to (embeddedReview.singleOrNull() ?: JsonNull)))
            } else {
                row
            }
            readJson.decodeFromJsonElement<TripDto>(normalized)
        }

    private fun TripDto.requireTrip(): Trip =
        checkNotNull(toDomainOrNull()) { "Invalid stored trip: $id" }
}
