package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CulinaryWorkshop
import com.example.ui.AtelierUiState
import com.example.ui.components.DifficultyBadge

@Composable
fun CarnetScreen(
    uiState: AtelierUiState,
    onOpenWorkshop: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onExploreAteliers: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val favoriteWorkshops = remember(uiState.allWorkshops, uiState.favoriteIds) {
        uiState.allWorkshops.filter { it.id in uiState.favoriteIds }
    }
    val completedWorkshops = remember(uiState.allWorkshops, uiState.completedIds) {
        uiState.allWorkshops.filter { it.id in uiState.completedIds }
    }
    val totalCount = uiState.allWorkshops.size.coerceAtLeast(1)
    val masteryProgress = uiState.completedIds.size.toFloat() / totalCount.toFloat()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("carnet_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column {
                Text(
                    text = "MON CARNET",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Ateliers suivis & favoris",
                    style = MaterialTheme.typography.headlineLarge,
                )
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 1.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Progression en cuisine",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "${uiState.completedIds.size} / ${uiState.allWorkshops.size} réalisés",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { masteryProgress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50)),
                        color = MaterialTheme.colorScheme.secondary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    )
                    Text(
                        text = if (uiState.completedIds.isEmpty()) {
                            "Lancez votre premier atelier guidé pour valider vos acquis culinaires."
                        } else {
                            "Continuez sur votre lancée : chaque atelier validé enrichit votre maîtrise."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (favoriteWorkshops.isEmpty() && completedWorkshops.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp),
                        )
                        Text(
                            text = "Votre carnet est encore vierge",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = "Enregistrez vos ateliers préférés avec le signet ou terminez une séance en mode guidé pour les retrouver ici.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = onExploreAteliers,
                            modifier = Modifier.testTag("carnet_explore_button"),
                        ) {
                            Text("Parcourir les ateliers")
                        }
                    }
                }
            }
        }

        if (favoriteWorkshops.isNotEmpty()) {
            item {
                Text(
                    text = "Ateliers enregistrés (${favoriteWorkshops.size})",
                    style = MaterialTheme.typography.titleLarge,
                )
            }
            items(favoriteWorkshops, key = { "fav_${it.id}" }) { workshop ->
                CompactCarnetWorkshopRow(
                    workshop = workshop,
                    isFavorite = true,
                    isCompleted = workshop.id in uiState.completedIds,
                    onOpen = { onOpenWorkshop(workshop.id) },
                    onToggleFavorite = { onToggleFavorite(workshop.id) },
                )
            }
        }

        if (completedWorkshops.isNotEmpty()) {
            item {
                Text(
                    text = "Ateliers accomplis (${completedWorkshops.size})",
                    style = MaterialTheme.typography.titleLarge,
                )
            }
            items(completedWorkshops, key = { "done_${it.id}" }) { workshop ->
                CompactCarnetWorkshopRow(
                    workshop = workshop,
                    isFavorite = workshop.id in uiState.favoriteIds,
                    isCompleted = true,
                    onOpen = { onOpenWorkshop(workshop.id) },
                    onToggleFavorite = { onToggleFavorite(workshop.id) },
                )
            }
        }
    }
}

@Composable
private fun CompactCarnetWorkshopRow(
    workshop: CulinaryWorkshop,
    isFavorite: Boolean,
    isCompleted: Boolean,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpen)
            .testTag("carnet_workshop_${workshop.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(id = workshop.imageRes),
                contentDescription = workshop.title,
                modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(14.dp)),
                contentScale = ContentScale.Crop,
            )
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    DifficultyBadge(difficulty = workshop.difficulty)
                    if (isCompleted) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Réalisé",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                Text(
                    text = workshop.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "${workshop.durationMinutes} min • ${workshop.chefName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                    contentDescription = if (isFavorite) "Retirer" else "Enregistrer",
                    tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
