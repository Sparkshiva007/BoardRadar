package com.boardradar.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.boardradar.app.core.DateTimeUtils
import com.boardradar.app.data.local.OpportunityEntity
import com.boardradar.app.data.local.TrackerRecordEntity
import com.boardradar.app.domain.HardwareSupportType
import com.boardradar.app.domain.LifecycleStage
import com.boardradar.app.domain.VerificationStatus
import com.boardradar.app.ui.theme.AccentCyan
import com.boardradar.app.ui.theme.AccentMint
import com.boardradar.app.ui.theme.GlassBorderTop
import com.boardradar.app.ui.theme.GlassFillHigh
import com.boardradar.app.ui.theme.StatusDanger
import com.boardradar.app.ui.theme.StatusExpired
import com.boardradar.app.ui.theme.StatusPartial
import com.boardradar.app.ui.theme.StatusReview
import com.boardradar.app.ui.theme.StatusVerified
import com.boardradar.app.ui.theme.StatusWinner
import com.boardradar.app.ui.theme.TextPrimary
import com.boardradar.app.ui.theme.TextSecondary
import com.boardradar.app.ui.theme.TextTertiary

@Composable
fun StatusPill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(100.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(color.copy(alpha = 0.16f))
            .border(0.65.dp, color.copy(alpha = 0.45f), shape)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 1
        )
    }
}

@Composable
fun VerificationBadge(statusRaw: String, modifier: Modifier = Modifier) {
    val status = VerificationStatus.from(statusRaw)
    val color = when (status) {
        VerificationStatus.VERIFIED -> StatusVerified
        VerificationStatus.PARTIALLY_VERIFIED -> StatusPartial
        VerificationStatus.NEEDS_REVIEW -> StatusReview
        VerificationStatus.EXPIRED -> StatusExpired
    }
    StatusPill(text = status.label, color = color, modifier = modifier)
}

@Composable
fun HardwareBadge(supportTypeRaw: String, modifier: Modifier = Modifier) {
    val type = HardwareSupportType.from(supportTypeRaw)
    if (!type.isHardwareListing) return
    val color = when (type) {
        HardwareSupportType.DIRECT_FREE -> AccentMint
        HardwareSupportType.FREE_AFTER_SELECTION -> AccentCyan
        HardwareSupportType.PURCHASE_REBATE -> StatusPartial
        HardwareSupportType.WAITLIST -> StatusReview
        else -> TextSecondary
    }
    StatusPill(text = type.shortLabel, color = color, modifier = modifier)
}

/**
 * Minimal, breathable iOS Liquid Glass competition card.
 * Strictly limited to 3 calm rows so the feed never feels congested:
 *   1. Organiser badge + name + verified dot + save toggle
 *   2. Crisp title (max 2 lines)
 *   3. Single quiet highlight + 1 countdown pill
 */
@Composable
fun OpportunityCard(
    opportunity: OpportunityEntity,
    tracker: TrackerRecordEntity?,
    matchPercent: Int? = null,
    matchReason: String? = null,
    onClick: () -> Unit,
    onBookmarkToggle: () -> Unit,
    onMoreLikeThis: (() -> Unit)? = null,
    onNotInterested: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val hwType = HardwareSupportType.from(opportunity.hardwareSupportType)
    val stage = tracker?.let { LifecycleStage.from(it.status) }
    val days = DateTimeUtils.daysRemaining(opportunity.applicationDeadlineEpoch)
    val accentForCard = when {
        stage == LifecycleStage.WON -> StatusWinner
        days != null && days in 0..7 -> StatusDanger
        hwType == HardwareSupportType.FREE_AFTER_SELECTION || hwType == HardwareSupportType.DIRECT_FREE -> AccentCyan
        else -> null
    }

    val highlight = buildList {
        if (hwType.isHardwareListing && hwType != HardwareSupportType.HARDWARE_PRIZE_ONLY) {
            add(hwType.shortLabel)
        } else {
            add(opportunity.category)
        }
        opportunity.prizes?.takeIf { it.isNotBlank() }?.let {
            add(it.substringBefore(" (").substringBefore(" ·").take(22))
        }
    }.joinToString(" · ")

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 24.dp,
        accentTint = accentForCard,
        onClick = onClick,
        contentPadding = 18.dp
    ) {
        // Row 1: organiser + save
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(GlassFillHigh.copy(alpha = 0.14f))
                    .border(0.6.dp, GlassBorderTop.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (!opportunity.logoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = opportunity.logoUrl,
                        contentDescription = opportunity.organiser,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                } else {
                    Text(
                        text = opportunity.organiser.take(2).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = AccentCyan
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = opportunity.organiser,
                style = MaterialTheme.typography.labelLarge,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (opportunity.verificationStatus == "VERIFIED") {
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Rounded.Verified,
                    contentDescription = "Verified",
                    tint = AccentMint,
                    modifier = Modifier.size(14.dp)
                )
            }
            Spacer(Modifier.weight(1f))
            Icon(
                imageVector = if (tracker?.isBookmarked == true) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                contentDescription = "Save",
                tint = if (tracker?.isBookmarked == true) AccentCyan else TextTertiary,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onBookmarkToggle)
                    .padding(4.dp)
                    .size(20.dp)
            )
        }

        Spacer(Modifier.height(12.dp))

        // Row 2: crisp title
        Text(
            text = opportunity.title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(Modifier.height(12.dp))

        // Row 3: single clean metadata summary + single countdown pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = highlight,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 10.dp)
            )
            StatusPill(
                text = when {
                    stage != null && stage != LifecycleStage.DISCOVERED -> stage.label
                    days != null && days < 0 -> "Closed"
                    days != null && days == 0L -> "Today"
                    days != null -> "${days}d left"
                    else -> "TBA"
                },
                color = when {
                    stage == LifecycleStage.WON -> StatusWinner
                    stage != null && stage.isAppliedOrLater -> AccentMint
                    days != null && days in 0..7 -> StatusDanger
                    days != null && days < 0 -> StatusExpired
                    else -> AccentCyan
                }
            )
        }
    }
}
