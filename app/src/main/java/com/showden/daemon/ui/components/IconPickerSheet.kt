package com.showden.daemon.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.showden.daemon.ui.icons.DaemonIcon
import com.showden.daemon.ui.icons.DaemonIconCatalog
import com.showden.daemon.ui.theme.DaemonTheme
import java.util.Locale

@Composable
fun IconPickerContent(
    selectedIconKey: String,
    selectedCategory: String,
    onOpenCategoryPicker: () -> Unit,
    onSelect: (String) -> Unit
) {
    val palette = DaemonTheme.palette
    var query by remember { mutableStateOf("") }

    val icons = remember(query, selectedCategory) {
        DaemonIconCatalog.search(query, selectedCategory)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        CliInput(
            value = query,
            onValueChange = { query = it },
            placeholder = "search…",
            prompt = "/",
            modifier = Modifier.weight(1f)
        )
        CliButton(
            text = selectedCategory,
            onClick = onOpenCategoryPicker
        )
    }

    Spacer(modifier = Modifier.height(10.dp))
    Text(
        text = "${icons.size} lucide icons",
        style = MaterialTheme.typography.bodySmall,
        color = palette.dim
    )
    Spacer(modifier = Modifier.height(8.dp))

    if (icons.isEmpty()) {
        CliEmptyState(
            ascii = listOf("+-----------+", "| 0 icons   |", "+-----------+"),
            message = "no icons match '${query.trim().lowercase(Locale.ROOT)}'."
        )
    } else {
        LazyVerticalGrid(
            columns = GridCells.Fixed(5),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(icons, key = { it.key }) { spec ->
                val isSelected = spec.key == selectedIconKey
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .background(if (isSelected) palette.ink else palette.bg, RoundedCornerShape(2.dp))
                        .border(
                            width = 1.dp,
                            color = if (isSelected) palette.ink else palette.hairline,
                            shape = RoundedCornerShape(2.dp)
                        )
                        .clickable { onSelect(spec.key) }
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    DaemonIcon(
                        iconKey = spec.key,
                        tint = if (isSelected) palette.bg else palette.ink,
                        modifier = Modifier.size(22.dp),
                        contentDescription = spec.label
                    )
                }
            }
        }
    }
}

@Composable
fun IconPickerSheet(
    selectedIconKey: String,
    accentColor: Color = DaemonTheme.palette.ink,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf("all") }
    var pickingCategory by remember { mutableStateOf(false) }

    BackHandler(enabled = pickingCategory) {
        pickingCategory = false
    }

    CliBottomSheet(
        title = if (pickingCategory) "icon category" else "pick icon",
        onBack = if (pickingCategory) { { pickingCategory = false } } else null,
        onDismiss = onDismiss
    ) {
        if (pickingCategory) {
            CliPickerContent(
                items = DaemonIconCatalog.categories,
                selected = selectedCategory,
                itemLabel = { it },
                searchable = true,
                onSelect = {
                    selectedCategory = it
                    pickingCategory = false
                }
            )
        } else {
            IconPickerContent(
                selectedIconKey = selectedIconKey,
                selectedCategory = selectedCategory,
                onOpenCategoryPicker = { pickingCategory = true },
                onSelect = onSelect
            )
        }
    }
}
