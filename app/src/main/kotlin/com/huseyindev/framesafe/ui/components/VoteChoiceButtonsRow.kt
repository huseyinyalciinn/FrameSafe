package com.huseyindev.framesafe.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.huseyindev.framesafe.R
import com.huseyindev.framesafe.data.voting.VoteChoice
import com.huseyindev.framesafe.ui.theme.FrameSafeColors

/**
 * Shared 1-tap stability vote bar (`Runs Smooth` / `Ran Hot`) used in both
 * GameProfileScreen and the EXP-05 Post-Session Thermal Summary Card.
 */
@Composable
fun VoteChoiceButtonsRow(
    selectedVote: VoteChoice?,
    onVote: (VoteChoice) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val options = listOf(
        Triple(VoteChoice.STABLE, FrameSafeColors.Success, R.string.community_vote_btn_stable),
        Triple(VoteChoice.HEATED, FrameSafeColors.Warning, R.string.community_vote_btn_heated)
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        options.forEach { (choice, accent, labelRes) ->
            val isSelected = selectedVote == choice
            OutlinedButton(
                onClick = { onVote(choice) },
                enabled = enabled,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) accent else FrameSafeColors.OutlineSubtle
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (isSelected) accent.copy(alpha = 0.18f) else Color.Transparent,
                    contentColor = if (isSelected) accent else MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
            ) {
                if (choice == VoteChoice.STABLE) {
                    Icon(
                        imageVector = Icons.Rounded.ThumbUp,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Icon(
                        painter = painterResource(R.drawable.ic_ui_whatshot),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(labelRes),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
