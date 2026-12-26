package com.boardradar.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.boardradar.app.ui.theme.AccentBlue
import com.boardradar.app.ui.theme.AccentMint
import com.boardradar.app.ui.theme.CharcoalElevated
import com.boardradar.app.ui.theme.GlassBorderSubtle
import com.boardradar.app.ui.theme.GlassBorderTop
import com.boardradar.app.ui.theme.GlassFillLow
import com.boardradar.app.ui.theme.TextOnAccent
import com.boardradar.app.ui.theme.TextPrimary
import com.boardradar.app.ui.theme.TextSecondary

/**
 * Shown when the user returns to BoardRadar after clicking "Apply / Visit Official Website".
 * Never marks a competition as Applied automatically.
 */
@Composable
fun ApplyConfirmationDialog(
    competitionTitle: String,
    onResponse: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(CharcoalElevated)
                .border(0.9.dp, GlassBorderTop, RoundedCornerShape(24.dp))
                .padding(20.dp)
        ) {
            Text(
                text = "Did you apply for this competition?",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = competitionTitle,
                style = MaterialTheme.typography.titleMedium,
                color = AccentBlue
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "BoardRadar never marks you as applied just for opening the link. Confirm below to start milestone tracking and suggested project tasks.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Spacer(Modifier.height(16.dp))

            Button(
                onClick = { onResponse("APPLIED") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AccentMint, contentColor = TextOnAccent)
            ) {
                Text("Yes, I applied", fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(8.dp))

            SecondaryChoice("Not yet", onClick = { onResponse("NOT_YET") })
            Spacer(Modifier.height(6.dp))
            SecondaryChoice("I decided not to apply", onClick = { onResponse("DECIDED_NOT_TO") })
            Spacer(Modifier.height(6.dp))
            SecondaryChoice("Remind me later", onClick = { onResponse("REMIND_LATER") })
        }
    }
}

@Composable
private fun SecondaryChoice(label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(GlassFillLow)
            .border(0.75.dp, GlassBorderSubtle, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = TextPrimary
        )
    }
}
