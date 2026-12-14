/*
 * Main author(s): Artiom (89%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.View.trip_review.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import com.example.rnd_transit_mtl.model.trip.Trip
import androidx.compose.ui.unit.dp
import com.example.rnd_transit_mtl.state.review.ReviewStep
import com.example.rnd_transit_mtl.ui.theme.TransitMain
import com.example.rnd_transit_mtl.ui.theme.TransitSelected
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import com.example.rnd_transit_mtl.ui.global_ui_ellements.ratings.StarRatingRow
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.*

/**
 * One stateless prompted question.
 *
 * Overall includes the optional comment. Other categories can be
 * cleared back to null after selection.
 */
@Composable
fun ReviewQuestionCard(
    step: ReviewStep,
    rating: Int?,
    comment: String,
    imageUrl: String,
    enabled: Boolean,
    onRatingChange: (Int) -> Unit,
    onClearRating: () -> Unit,
    onCommentChange: (String) -> Unit,
    onImageUrlChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val title = when (step) {
        ReviewStep.OVERALL -> stringResource(Res.string.review_overall)
        ReviewStep.QUALITY -> stringResource(Res.string.review_quality)
        ReviewStep.INTERESTING -> stringResource(Res.string.review_interesting)
        ReviewStep.FUN -> stringResource(Res.string.review_fun)
    }

    val question = when (step) {
        ReviewStep.OVERALL ->
            stringResource(Res.string.review_q_overall)
        ReviewStep.QUALITY ->
            stringResource(Res.string.review_q_quality)
        ReviewStep.INTERESTING ->
            stringResource(Res.string.review_q_interesting)
        ReviewStep.FUN ->
            stringResource(Res.string.review_q_fun)
    }

    val ratingDescription = when (rating) {
        null -> stringResource(Res.string.review_choose_rating)
        1 -> stringResource(Res.string.review_poor)
        2 -> stringResource(Res.string.review_fair)
        3 -> stringResource(Res.string.review_okay)
        4 -> stringResource(Res.string.review_good)
        5 -> stringResource(Res.string.review_excellent)
        else -> error("Unsupported rating.")
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    color = TransitMain,
                    shape = RoundedCornerShape(24.dp)
                )
                .padding(horizontal = 12.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = TransitWhite,
                modifier = Modifier.semantics {
                    heading()
                    liveRegion = LiveRegionMode.Polite
                }
            )

            Text(
                text = question,
                style = MaterialTheme.typography.bodyLarge,
                color = TransitWhite
            )

            Text(
                text = if (step == ReviewStep.OVERALL) {
                    stringResource(Res.string.review_required)
                } else {
                    stringResource(Res.string.review_optional_rating)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = TransitSelected
            )

            StarRatingRow(
                rating = rating,
                onRatingChange = onRatingChange,
                label = title,
                enabled = enabled,
                prominent = step == ReviewStep.OVERALL
            )

            Text(
                text = if (rating == null) {
                    ratingDescription
                } else {
                    "$ratingDescription · $rating out of 5"
                },
                style = MaterialTheme.typography.titleMedium,
                color = TransitWhite
            )
        }

        if (step != ReviewStep.OVERALL) {
            TextButton(
                onClick = onClearRating,
                enabled = enabled && rating != null,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(Res.string.review_clear_rating))
            }
        }

        if (step == ReviewStep.OVERALL) {
            val fieldColors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = TransitMain,
                unfocusedTextColor = TransitMain,
                errorTextColor = TransitMain,
                cursorColor = TransitMain,
                focusedLabelColor = TransitMain,
                unfocusedLabelColor = TransitMain,
                focusedSupportingTextColor = TransitMain,
                unfocusedSupportingTextColor = TransitMain,
                focusedBorderColor = TransitMain,
                unfocusedBorderColor = TransitMain,
                focusedContainerColor = TransitWhite,
                unfocusedContainerColor = TransitWhite,
                errorContainerColor = TransitWhite
            )
            val commentPrompt = when {
                rating == null -> stringResource(Res.string.review_tell_us)
                rating >= 4 -> stringResource(Res.string.review_enjoyed)
                rating <= 2 -> stringResource(Res.string.review_improve)
                else -> stringResource(Res.string.review_tell_us)
            }

            Text(
                text = commentPrompt,
                style = MaterialTheme.typography.titleMedium,
                color = TransitMain
            )

            OutlinedTextField(
                value = comment,
                onValueChange = onCommentChange,
                enabled = enabled,
                label = { Text(stringResource(Res.string.review_comment)) },
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
                minLines = 4,
                maxLines = 6,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = TransitMain
                ),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences
                )
            )

            val trimmedUrl = imageUrl.trim()
            val invalidUrl = trimmedUrl.isNotEmpty() &&
                !Trip.isSupportedImageUrl(trimmedUrl)
            OutlinedTextField(
                value = imageUrl,
                onValueChange = onImageUrlChange,
                enabled = enabled,
                label = { Text(stringResource(Res.string.review_image_link)) },
                colors = fieldColors,
                singleLine = true,
                isError = invalidUrl,
                supportingText = {
                    Text(stringResource(if (invalidUrl) Res.string.review_https_only else Res.string.review_photo_hint))
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
