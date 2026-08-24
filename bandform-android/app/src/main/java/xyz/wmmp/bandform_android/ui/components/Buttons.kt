package xyz.wmmp.bandform_android.ui.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

// Squared button variants matching the web app (M3 buttons default to a fully
// rounded pill regardless of the theme's Shapes, so shape is set here). Params
// are limited to what the app actually uses.

@Composable
fun BfButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) = Button(onClick, modifier, enabled = enabled, shape = MaterialTheme.shapes.small, content = content)

@Composable
fun BfOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) = OutlinedButton(onClick, modifier, enabled = enabled, shape = MaterialTheme.shapes.small, content = content)

@Composable
fun BfTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) = TextButton(onClick, modifier, enabled = enabled, shape = MaterialTheme.shapes.small, content = content)

@Composable
fun BfFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) = FloatingActionButton(onClick, modifier, shape = MaterialTheme.shapes.small, content = content)

@Composable
fun BfExtendedFab(
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    text: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) = ExtendedFloatingActionButton(onClick = onClick, icon = icon, text = text, modifier = modifier, shape = MaterialTheme.shapes.small)
