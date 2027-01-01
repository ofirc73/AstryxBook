// Astryxbook, 2027
package com.astryx.book.ui.screens

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.astryx.book.utils.NewVersion
import com.eepiemi.materialbook.R
import com.eepiemi.materialbook.data.local.SettingsDataStore
import kotlinx.coroutines.launch

/**
 * The "new version" notice, a bar at the bottom of the page: looks for a new release as the app
 * comes on screen ([NewVersion.askIfDue]) while its switch is [on], and shows a newer one where
 * [canShow], with a button that opens it ([onView], given the release's address). Opening it
 * closes the bar too: each release is announced once.
 */
@Composable
internal fun NewVersionNotice(on: Boolean, canShow: Boolean, onView: (String) -> Unit) {
    val context = LocalContext.current
    val settings = remember { SettingsDataStore(context.applicationContext) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(on) {
        if (on) lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { NewVersion.askIfDue(settings) }
    }
    val newVersion by remember { settings.newVersionToAnnounce }.collectAsState(null)
    val scope = rememberCoroutineScope()
    val version = newVersion?.takeIf { on && canShow } ?: return
    fun close() {
        scope.launch { settings.setNewVersionClosed(version) }
    }
    Surface(
        modifier = Modifier.fillMaxWidth().padding(8.dp),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 4.dp,
    ) {
        Row(modifier = Modifier.padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.new_version_out, version),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f).padding(vertical = 8.dp)
            )
            TextButton(onClick = {
                close()
                onView(NewVersion.releaseUrl(version))
            }) { Text(stringResource(R.string.posting_view)) }
            IconButton(onClick = ::close) {
                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.native_share_close))
            }
        }
    }
}
