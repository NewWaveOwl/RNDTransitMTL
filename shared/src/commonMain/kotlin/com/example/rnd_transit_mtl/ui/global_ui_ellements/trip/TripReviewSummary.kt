/*
 * Main author(s): Artiom (91%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.ui.global_ui_ellements.trip

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.rnd_transit_mtl.model.review.TripReview
import com.example.rnd_transit_mtl.ui.theme.TransitMain
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import com.example.rnd_transit_mtl.ui.global_ui_ellements.media.ReviewImage
import com.example.rnd_transit_mtl.ui.global_ui_ellements.media.ReviewImageLink
import com.example.rnd_transit_mtl.ui.global_ui_ellements.ratings.RatingStarsDisplay
import org.jetbrains.compose.resources.stringResource
import rnd_transit_mtl.shared.generated.resources.*

/**
 * Stateless saved-feedback presentation for expanded cards and details.
 */
@Composable
fun TripReviewSummary(
    review: TripReview?,
    modifier: Modifier = Modifier,
    includeOverall: Boolean = true,
    linksEnabled: Boolean = true
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                color = TransitMain,
                shape = RoundedCornerShape(18.dp)
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (review == null) {
            Text(
                text = stringResource(Res.string.history_not_reviewed),
                style = MaterialTheme.typography.titleMedium,
                color = TransitWhite
            )

            Text(
                text = stringResource(Res.string.summary_no_feedback),
                style = MaterialTheme.typography.bodyMedium,
                color = TransitWhite
            )
        } else {
            if (includeOverall) {
                RatingStarsDisplay(
                    label = stringResource(Res.string.review_overall),
                    rating = review.overall,
                    prominent = true
                )
            }

            RatingStarsDisplay(
                label = stringResource(Res.string.review_quality),
                rating = review.quality
            )

            RatingStarsDisplay(
                label = stringResource(Res.string.review_interesting),
                rating = review.interesting
            )

            RatingStarsDisplay(
                label = stringResource(Res.string.review_fun),
                rating = review.`fun`
            )

            Text(
                text = stringResource(Res.string.summary_comment),
                style = MaterialTheme.typography.labelLarge,
                color = TransitWhite
            )

            Text(
                text = if (review.comment.isBlank()) {
                    stringResource(Res.string.summary_no_comment)
                } else {
                    "“${review.comment}”"
                },
                style = MaterialTheme.typography.bodyLarge,
                color = TransitWhite
            )

            if (review.imageUrl.isNotBlank()) {
                Text(
                    text = stringResource(Res.string.summary_review_photo),
                    style = MaterialTheme.typography.labelLarge,
                    color = TransitWhite
                )
                ReviewImage(imageUrl = review.imageUrl, enabled = linksEnabled)
                ReviewImageLink(
                    imageUrl = review.imageUrl,
                    contentColor = TransitWhite,
                    enabled = linksEnabled
                )
            }
        }
    }
}
