package io.github.alarmanac.app.ui.info

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.alarmanac.app.R
import io.github.alarmanac.app.ui.options.BackButton
import io.github.alarmanac.app.ui.theme.AlarmanacTheme

/** Info: logo, name, version, "What's new" and the link to the source code. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InfoScreen(
    versionName: String,
    onWhatsNew: () -> Unit,
    onOpenRepository: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.info_title)) },
                navigationIcon = { BackButton(onBack) },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AppLogo()
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
            Text(
                text = stringResource(R.string.info_version, versionName),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.info_description),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
            Button(onClick = onWhatsNew, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.info_whats_new))
            }
            OutlinedButton(onClick = onOpenRepository, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.info_source_code))
            }
        }
    }
}

/**
 * The launcher icon, drawn from its two layers (Compose cannot draw an adaptive icon
 * directly). Placeholder until the original logo exists.
 */
@Composable
private fun AppLogo() {
    Box(modifier = Modifier.size(96.dp).clip(CircleShape)) {
        Image(painterResource(R.drawable.ic_launcher_background), contentDescription = null)
        Image(painterResource(R.drawable.ic_launcher_foreground), contentDescription = null)
    }
}

/** "What's new": the changelog bundled in the app (CHANGELOG.md, copied at build time). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChangelogScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val text = remember {
        withoutEmptySections(
            context.assets.open(CHANGELOG_ASSET).bufferedReader().use { it.readText() },
        )
    }
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.info_whats_new)) },
                navigationIcon = { BackButton(onBack) },
            )
        },
    ) { innerPadding ->
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        )
    }
}

private const val CHANGELOG_ASSET = "CHANGELOG.md"

@Preview(showBackground = true)
@Composable
private fun InfoScreenPreview() {
    AlarmanacTheme {
        InfoScreen(versionName = "1.0", onWhatsNew = {}, onOpenRepository = {}, onBack = {})
    }
}
