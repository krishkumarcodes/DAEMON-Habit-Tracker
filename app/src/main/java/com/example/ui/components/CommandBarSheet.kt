package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.domain.CommandParser
import com.example.ui.theme.DaemonTheme

@Composable
fun CommandBarSheet(
    outputMessage: String?,
    onExecute: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = DaemonTheme.palette
    var input by remember { mutableStateOf("") }
    val suggestions = remember(input) { CommandParser.autocomplete(input) }

    CliBottomSheet(title = "command", onDismiss = onDismiss) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CliInput(
                value = input,
                onValueChange = { input = it },
                placeholder = "add \"read\" 20 pages daily",
                prompt = ">",
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    if (input.isNotBlank()) {
                        onExecute(input)
                        input = ""
                    }
                }),
                modifier = Modifier.weight(1f),
                testTag = "command_bar_input"
            )
            Spacer(modifier = Modifier.width(8.dp))
            CliButton(
                text = "run",
                primary = true,
                onClick = {
                    if (input.isNotBlank()) {
                        onExecute(input)
                        input = ""
                    }
                },
                testTag = "command_bar_send"
            )
        }

        if (!outputMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, palette.hairline, RoundedCornerShape(2.dp))
                    .background(palette.surface)
                    .padding(12.dp)
            ) {
                Text(
                    text = outputMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.ink
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text("commands", style = MaterialTheme.typography.bodySmall, color = palette.dim)
        Spacer(modifier = Modifier.height(6.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 220.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            items(suggestions) { chip ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable {
                            if (chip.endsWith(" ")) {
                                input = chip
                            } else {
                                onExecute(chip)
                                input = ""
                            }
                        }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("> ", style = MaterialTheme.typography.bodyMedium, color = palette.dim)
                    Text(chip, style = MaterialTheme.typography.bodyMedium, color = palette.ink)
                }
                CliHairline()
            }
        }
    }
}
