package io.github.alarmanac.app.ui.info

import android.graphics.BitmapFactory
import android.os.VibrationEffect
import android.os.VibratorManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.alarmanac.app.R
import io.github.alarmanac.app.ui.options.BackButton
import io.github.alarmanac.app.ui.theme.AlarmanacTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Info: logo, name, version, "What's new", the link to the source code and the contact email. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InfoScreen(
    versionName: String,
    onWhatsNew: () -> Unit,
    onOpenRepository: () -> Unit,
    onContact: () -> Unit,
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
            TextButton(onClick = onContact, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.info_contact, Links.EMAIL))
            }
        }
    }
}

/**
 * The launcher icon, drawn from its two layers: the background color and the
 * foreground bitmap (Compose cannot draw an adaptive icon directly).
 */
@Composable
internal fun AppLogo(modifier: Modifier = Modifier, size: Dp = 144.dp) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(colorResource(R.color.ic_launcher_background)),
    ) {
        Image(
            painterResource(R.mipmap.ic_launcher_foreground),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/** "What's new": the changelog bundled in the app (CHANGELOG.md, copied at build time). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChangelogScreen(onBack: () -> Unit, onHome: () -> Unit, modifier: Modifier = Modifier) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val blocks = remember {
        parseChangelog(
            context.assets.open(CHANGELOG_ASSET).bufferedReader().use { it.readText() },
        )
    }
    // Read on first use only.
    val data = remember { lazy { ChangelogData.read(context.assets.open(ChangelogData.ASSET).use { it.readBytes() }) } }
    val locale = LocalConfiguration.current.locales[0]
    val taps = remember { ChangelogTaps() }
    var toast by remember { mutableStateOf<Toast?>(null) }
    var showSlides by remember { mutableStateOf(false) }
    val onTextTap = {
        val left = taps.tap()
        toast?.cancel()
        if (left == 0) {
            toast = null
            showSlides = true
        } else if (taps.showsCount(left)) {
            val text = data.value.countText(left, locale, ChangelogData.pluralCategory(left, locale))
            if (text != null) toast = Toast.makeText(context, text, Toast.LENGTH_SHORT).also { it.show() }
        }
    }
    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(R.string.info_whats_new)) },
                    navigationIcon = { BackButton(onBack) },
                )
            },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .pointerInput(Unit) { detectTapGestures { onTextTap() } }
                    .padding(16.dp),
            ) {
                blocks.forEachIndexed { index, block -> ChangelogBlockView(block, first = index == 0) }
            }
        }
        if (showSlides) SlideShow(data.value, onDone = onHome)
    }
}

/** Full-screen pictures shown one after the other, then [onDone]. */
@Composable
private fun SlideShow(data: ChangelogData, onDone: () -> Unit) {
    BackHandler(onBack = onDone)
    val context = LocalContext.current
    val currentOnDone by rememberUpdatedState(onDone)
    var position by remember { mutableStateOf(SlidePosition(0, 0f)) }
    var pictures by remember { mutableStateOf<List<ImageBitmap>>(emptyList()) }
    LaunchedEffect(Unit) {
        pictures = withContext(Dispatchers.Default) {
            PICTURES.mapNotNull { name ->
                data.bytes(name)?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
            }
        }
        if (pictures.isEmpty()) {
            currentOnDone()
            return@LaunchedEffect
        }
        val vibrator = context.getSystemService(VibratorManager::class.java).defaultVibrator
        val start = withFrameMillis { it }
        var shown = -1
        while (true) {
            val now = withFrameMillis { it }
            val next = slidePosition(now - start, pictures.size) ?: break
            if (next.index != shown) {
                shown = next.index
                vibrator.vibrate(VibrationEffect.createOneShot(40, VibrationEffect.DEFAULT_AMPLITUDE))
            }
            position = next
        }
        currentOnDone()
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            // Taps must not reach the screen underneath.
            .pointerInput(Unit) { detectTapGestures { } },
    ) {
        pictures.getOrNull(position.index)?.let { picture ->
            Image(
                bitmap = picture,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .graphicsLayer { alpha = position.alpha },
            )
        }
    }
}

private val PICTURES = listOf("1", "2", "3", "4")

@Composable
private fun ChangelogBlockView(block: ChangelogBlock, first: Boolean) {
    when (block) {
        is ChangelogBlock.Version -> Text(
            text = block.text,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = if (first) 0.dp else 24.dp, bottom = 8.dp),
        )
        is ChangelogBlock.Group -> Text(
            text = block.text,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
        )
        is ChangelogBlock.Paragraph -> Text(
            text = withCode(block.text),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(vertical = 4.dp),
        )
        is ChangelogBlock.Bullet -> Row(modifier = Modifier.padding(vertical = 3.dp)) {
            Text(
                text = "•",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(start = 4.dp, end = 8.dp),
            )
            Text(text = withCode(block.text), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** Shows `code` spans in a monospace font, without the backticks. */
private fun withCode(text: String): AnnotatedString = buildAnnotatedString {
    text.split('`').forEachIndexed { i, part ->
        if (i % 2 == 1) {
            withStyle(SpanStyle(fontFamily = FontFamily.Monospace)) { append(part) }
        } else {
            append(part)
        }
    }
}

private const val CHANGELOG_ASSET = "CHANGELOG.md"

@Preview(showBackground = true)
@Composable
private fun InfoScreenPreview() {
    AlarmanacTheme {
        InfoScreen(versionName = "1.0", onWhatsNew = {}, onOpenRepository = {}, onContact = {}, onBack = {})
    }
}
