package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.MakerProject
import com.example.model.ProjectType
import com.example.model.UiState
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.ProjectListCard

@Composable
fun ExploreScreen(
    publicProjectsState: UiState<List<MakerProject>>,
    onOpenProject: (MakerProject) -> Unit,
    onShareProject: (MakerProject) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf<ProjectType?>(null) }

    val filtered by remember(publicProjectsState, query, selectedFilter) {
        derivedStateOf {
            val list = (publicProjectsState as? UiState.Success)?.data ?: emptyList()
            val q = query.trim().lowercase()
            list.filter { p ->
                val matchesType = selectedFilter == null || p.projectType == selectedFilter
                val matchesQuery = q.isEmpty() ||
                    p.title.lowercase().contains(q) ||
                    p.authorName.lowercase().contains(q) ||
                    p.shareCode.lowercase().contains(q)
                matchesType && matchesQuery
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 600.dp),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Kashf etish",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Boshqa ijodkorlar yaratgan o'yin va do'konlarni sinab ko'ring.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Nom, muallif yoki kod bo'yicha qidirish") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.cd_close)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedBorderColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("explore_search_input")
            )
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilterChip(
                    selected = selectedFilter == null,
                    onClick = { selectedFilter = null },
                    label = { Text("Barchasi") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.testTag("filter_all_chip")
                )
                FilterChip(
                    selected = selectedFilter == ProjectType.QUIZ,
                    onClick = { selectedFilter = ProjectType.QUIZ },
                    label = { Text("Viktorina") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.testTag("filter_quiz_chip")
                )
                FilterChip(
                    selected = selectedFilter == ProjectType.SHOP,
                    onClick = { selectedFilter = ProjectType.SHOP },
                    label = { Text("Mini do'kon") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    modifier = Modifier.testTag("filter_shop_chip")
                )
            }
        }

        when (publicProjectsState) {
            is UiState.Loading -> {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Yuklanmoqda...")
                    }
                }
            }
            is UiState.Error -> {
                item {
                    EmptyStateBox(
                        emoji = "⚠️",
                        title = "Xatolik yuz berdi",
                        subtitle = publicProjectsState.message
                    )
                }
            }
            is UiState.Success -> {
                if (filtered.isEmpty()) {
                    item {
                        EmptyStateBox(
                            emoji = "🔍",
                            title = "Loyiha topilmadi",
                            subtitle = if (query.isNotBlank()) {
                                "Boshqa kalit so'z bilan urinib ko'ring."
                            } else {
                                "Birinchi bo'lib o'zingizning loyihangizni nashr qiling!"
                            }
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { project ->
                        ProjectListCard(
                            project = project,
                            onOpen = { onOpenProject(project) },
                            onShare = { onShareProject(project) }
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
