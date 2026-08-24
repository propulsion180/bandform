package xyz.wmmp.bandform_android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp

/**
 * Chip-style tag entry mirroring the web's components/TagInput.tsx: type a value
 * and press Enter (or comma) to turn it into a removable chip; Backspace on an
 * empty field removes the last chip; leaving the field commits a pending value.
 * Duplicates are ignored.
 */
@Composable
fun TagInput(
    label: String,
    values: List<String>,
    onChange: (List<String>) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
) {
    var draft by remember { mutableStateOf("") }

    fun commit(raw: String) {
        val tag = raw.trim()
        if (tag.isNotEmpty() && tag !in values) onChange(values + tag)
    }
    fun commitDraft() {
        commit(draft)
        draft = ""
    }

    Column(modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        if (values.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            ) {
                values.forEach { tag ->
                    InputChip(
                        selected = false,
                        onClick = { onChange(values - tag) },
                        label = { Text(tag) },
                        trailingIcon = {
                            Icon(Icons.Filled.Close, contentDescription = "Remove $tag", modifier = Modifier.size(18.dp))
                        },
                    )
                }
            }
        }
        OutlinedTextField(
            value = draft,
            onValueChange = { input ->
                // A comma commits everything before it (handles hardware ',' and paste).
                if (input.contains(",")) {
                    val parts = input.split(",")
                    parts.dropLast(1).forEach { commit(it) }
                    draft = parts.last()
                } else {
                    draft = input
                }
            },
            placeholder = { if (placeholder.isNotEmpty()) Text(placeholder) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { if (!it.isFocused && draft.isNotBlank()) commitDraft() }
                .onPreviewKeyEvent { e ->
                    if (e.type == KeyEventType.KeyDown && e.key == Key.Backspace &&
                        draft.isEmpty() && values.isNotEmpty()
                    ) {
                        onChange(values.dropLast(1))
                        true
                    } else {
                        false
                    }
                },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { commitDraft() }),
        )
    }
}
