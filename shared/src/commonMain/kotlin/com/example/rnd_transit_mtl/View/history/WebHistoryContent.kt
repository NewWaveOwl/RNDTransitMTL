package com.example.rnd_transit_mtl.View.history
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rnd_transit_mtl.model.trip.*
import com.example.rnd_transit_mtl.model.ids.TripId
import com.example.rnd_transit_mtl.ui.theme.*

@Composable
internal fun WebHistoryContent(trips: List<Trip>,filter: TripHistoryFilter,totalCount: Int,
    onFilter: (TripHistoryFilter) -> Unit,onDetails: ((TripId) -> Unit)?,onReview: ((TripId) -> Unit)?,
    onRemove: (TripId) -> Unit,enabled: Boolean,error: String?,loading: Boolean) {
    LazyColumn(Modifier.fillMaxSize().background(TransitWhite),verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Column(Modifier.padding(horizontal = 24.dp),verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("$totalCount saved trips",color = TransitComplementary,fontSize = 18.sp)
                Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TripHistoryFilter.entries.forEach { option -> FilterChip(filter == option,{ onFilter(option) },enabled = enabled,label = { Text(option.label) }) }
                }
                error?.let { Text(it,color = MaterialTheme.colorScheme.error) }
                if (loading) Text("Loading trips…")
                else if (trips.isEmpty()) Text("No trips to display",fontSize = 24.sp)
            }
        }
        if (trips.isNotEmpty()) item {
            Row(Modifier.fillMaxWidth().background(TransitComplementary).padding(24.dp)) {
                listOf("Destination","Completed","Time budget","Review").forEachIndexed { i,label -> Text(label,Modifier.weight(if(i==0) 2f else 1f),color = TransitWhite,fontWeight = FontWeight.Bold) }
            }
        }
        items(trips,key = { it.id.value }) { trip ->
            Column(Modifier.fillMaxWidth().padding(24.dp),verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(),horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(2f)) {
                        TextButton(onClick = { onDetails?.invoke(trip.id) },enabled = enabled && onDetails != null,contentPadding = PaddingValues(0.dp)) {
                            Text(trip.title,fontSize = 22.sp,fontWeight = FontWeight.Bold,color = TransitComplementary)
                        }
                        Text(tripTransportSummary(trip) + " · " + ((trip.distanceKm*10).toInt()/10.0) + " km",color = TransitComplementary)
                        trip.review?.comment?.takeIf { it.isNotBlank() }?.let { Text(it,color = TransitMain) }
                    }
                    Text(formatTripTimestampUtc(trip.completedAt ?: trip.cancelledAt ?: trip.createdAt),Modifier.weight(1f),fontSize = 14.sp)
                    Text("${trip.plannedMinutes} min",Modifier.weight(1f),fontWeight = FontWeight.Bold)
                    Column(Modifier.weight(1f)) {
                        val completed = trip.status == TripStatus.Completed
                        Button(onClick = { onReview?.invoke(trip.id) },enabled = enabled && completed && onReview != null,
                            colors = ButtonDefaults.buttonColors(containerColor = if (trip.review != null) TransitSelected else TransitComplementary)) {
                            Text(if (!completed) "Cancelled" else if (trip.review != null) "Reviewed" else "Review")
                        }
                        TextButton(onClick = { onRemove(trip.id) },enabled = enabled) { Text("Remove") }
                    }
                }
                HorizontalDivider()
            }
        }
    }
}
