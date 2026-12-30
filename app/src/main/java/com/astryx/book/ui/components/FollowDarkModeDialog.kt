// Astryxbook, 2026
package com.astryx.book.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.DialogProperties
import com.eepiemi.materialbook.R

/**
 * Asked once, the first time the phone is dark and Facebook's page light, or the other way round:
 * whether to show Facebook's pages like the phone. A tap beside it doesn't answer; Back is No.
 */
@Composable
fun FollowDarkModeDialog(onAnswer: (Boolean) -> Unit) {
    AlertDialog(
        onDismissRequest = { onAnswer(false) },
        properties = DialogProperties(dismissOnClickOutside = false),
        title = { Text(stringResource(R.string.follow_dark_mode_ask_title)) },
        text = { Text(stringResource(R.string.follow_dark_mode_ask_text)) },
        confirmButton = {
            TextButton(onClick = { onAnswer(true) }) { Text(stringResource(R.string.follow_dark_mode_yes)) }
        },
        dismissButton = {
            TextButton(onClick = { onAnswer(false) }) { Text(stringResource(R.string.follow_dark_mode_no)) }
        }
    )
}
