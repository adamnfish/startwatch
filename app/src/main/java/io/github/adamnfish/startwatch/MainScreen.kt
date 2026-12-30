package io.github.adamnfish.startwatch

import androidx.annotation.DrawableRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay

typealias Update = (AppState.(Moment) -> AppState) -> Unit

@Composable
fun StartwatchTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val colors = if (isSystemInDarkTheme()) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    MaterialTheme(colorScheme = colors, content = content)
}

@Composable
fun MainScreen(state: AppState, now: () -> Moment, update: Update) {
    var highlighted by remember { mutableStateOf<String?>(null) }
    var addingName by rememberSaveable { mutableStateOf(false) }
    val list = rememberLazyListState()
    // Once started, a saved name is shown by its stopwatch instead.
    val idleNames = state.savedNames.filter { state.findByName(it) == null }
    // The stopwatches come after the "Saved" heading, the names and a gap.
    val firstStopwatch = idleNames.size + 2

    LaunchedEffect(highlighted) {
        val index = state.stopwatches.indexOfFirst { it.id == highlighted }
        if (index >= 0) {
            list.reveal(firstStopwatch + index)
            delay(1500)
        }
        highlighted = null
    }

    // A new stopwatch goes first, which may be out of view.
    val count = state.stopwatches.size
    var previousCount by remember { mutableIntStateOf(count) }
    LaunchedEffect(count) {
        val added = count > previousCount
        previousCount = count
        if (added) list.reveal(firstStopwatch)
    }

    Surface(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .wrapContentWidth()
                .widthIn(max = 640.dp)
                .padding(horizontal = 16.dp),
        ) {
            QuickStart(onStart = { label ->
                highlighted = state.findByName(label)?.id
                update { start(label, it) }
            })
            LazyColumn(
                Modifier.fillMaxSize(),
                state = list,
                // The list scrolls behind the navigation bar, but can end above it.
                contentPadding = PaddingValues(
                    bottom = 16.dp + WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding(),
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "saved") {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Saved", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = { addingName = true }) { Text("Add name") }
                    }
                    if (state.savedNames.isEmpty()) {
                        Text(
                            "Save the names you use often to start them with one tap.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                items(idleNames, key = { "saved:$it" }) { SavedRow(it, update) }
                item(key = "gap") { Spacer(Modifier.height(8.dp)) }
                items(state.stopwatches, key = { it.id }) {
                    StopwatchCard(it, state.isSaved(it.name), it.id == highlighted, now, update)
                }
            }
        }
    }
    if (addingName) {
        AddNameDialog(onAdd = { name -> update { save(name) } }, onDismiss = { addingName = false })
    }
}

/** Scrolls to an item, unless all of it is already in view. */
private suspend fun LazyListState.reveal(index: Int) {
    withFrameNanos { } // Let the list lay out any change first.
    val visible = layoutInfo.visibleItemsInfo.any {
        it.index == index &&
            it.offset >= 0 &&
            it.offset + it.size <= layoutInfo.viewportEndOffset - layoutInfo.afterContentPadding
    }
    if (!visible) animateScrollToItem(index)
}

@Composable
private fun QuickStart(onStart: (label: String) -> Unit) {
    var label by rememberSaveable { mutableStateOf("") }
    val focus = LocalFocusManager.current
    val start = {
        onStart(label)
        label = ""
        focus.clearFocus()
    }
    Row(
        Modifier.fillMaxWidth().padding(vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = label,
            onValueChange = { label = limitName(it) },
            modifier = Modifier.weight(1f),
            placeholder = { Text("Label (optional)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences, imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { start() }),
        )
        Button(onClick = start, Modifier.heightIn(min = 56.dp)) { Text("Start") }
    }
}

@Composable
private fun StopwatchCard(
    stopwatch: Stopwatch,
    isSaved: Boolean,
    isHighlighted: Boolean,
    now: () -> Moment,
    update: Update,
) {
    val colors = MaterialTheme.colorScheme
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isHighlighted) colors.primaryContainer else colors.surfaceContainerHigh,
        ),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row {
                Column(Modifier.weight(1f)) {
                    Text(
                        stopwatch.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    ElapsedTime(stopwatch, now, MaterialTheme.typography.displaySmall)
                }
                if (stopwatch.isLabelled) {
                    IconButton(onClick = {
                        update { if (isSaved) unsave(stopwatch.name) else save(stopwatch.name) }
                    }) {
                        if (isSaved) {
                            Symbol(R.drawable.ic_star, "Remove ${stopwatch.name} from saved")
                        } else {
                            Symbol(R.drawable.ic_star_outline, "Save ${stopwatch.name}")
                        }
                    }
                }
            }
            if (stopwatch.laps.isNotEmpty()) Laps(stopwatch.laps)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (stopwatch.isRunning) {
                    FilledTonalButton(onClick = { update { toggle(stopwatch.id, it) } }) { Text("Pause") }
                    OutlinedButton(onClick = { update { lap(stopwatch.id, it) } }) { Text("Lap") }
                } else {
                    FilledTonalButton(onClick = { update { toggle(stopwatch.id, it) } }) { Text("Resume") }
                    OutlinedButton(onClick = { update { clear(stopwatch.id) } }) { Text("Clear") }
                }
            }
        }
    }
}

/** Newest first, each with the time since the previous lap and the total. */
@Composable
private fun Laps(laps: List<Long>) {
    var showAll by rememberSaveable { mutableStateOf(false) }
    val style = MaterialTheme.typography.bodyMedium.tabular()
    Column {
        laps.indices.reversed().take(if (showAll) laps.size else RECENT_LAPS).forEach { i ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val time = style.copy(textAlign = TextAlign.End)
                Text("Lap ${i + 1}", Modifier.weight(1f), style = style)
                Text("+${formatElapsed(laps[i] - (laps.getOrNull(i - 1) ?: 0))}", Modifier.weight(1f), style = time)
                Text(formatElapsed(laps[i]), Modifier.weight(1f), style = time)
            }
        }
        if (laps.size > RECENT_LAPS) {
            TextButton(onClick = { showAll = !showAll }) {
                Text(if (showAll) "Show fewer laps" else "Show all ${laps.size} laps")
            }
        }
    }
}

private const val RECENT_LAPS = 3

@Composable
private fun SavedRow(name: String, update: Update) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilledTonalIconButton(onClick = { update { start(name, it) } }) {
            Symbol(R.drawable.ic_play, "Start $name")
        }
        Text(name, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        IconButton(onClick = { update { unsave(name) } }) {
            Symbol(R.drawable.ic_close, "Remove $name from saved")
        }
    }
}

@Composable
private fun AddNameDialog(onAdd: (String) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    val add = {
        onAdd(name)
        onDismiss()
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add name") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = limitName(it) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { if (name.isNotBlank()) add() }),
            )
        },
        confirmButton = { TextButton(onClick = add, enabled = name.isNotBlank()) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** Redraws once a second, as the displayed second changes, and only while on screen. */
@Composable
private fun ElapsedTime(stopwatch: Stopwatch, now: () -> Moment, style: TextStyle) {
    var elapsed by remember(stopwatch) { mutableLongStateOf(stopwatch.elapsedMs(now())) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(stopwatch, lifecycle) {
        if (stopwatch.isRunning) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    elapsed = stopwatch.elapsedMs(now())
                    delay(1000 - elapsed % 1000)
                }
            }
        }
    }
    val colors = MaterialTheme.colorScheme
    Text(
        formatElapsed(elapsed),
        style = style.tabular(),
        color = if (stopwatch.isRunning) colors.onSurface else colors.onSurfaceVariant,
    )
}

/** Equal-width digits, so the time doesn't jitter as it changes. */
private fun TextStyle.tabular() = copy(fontFeatureSettings = "tnum")

@Composable
private fun Symbol(@DrawableRes icon: Int, description: String) = Icon(painterResource(icon), description)
