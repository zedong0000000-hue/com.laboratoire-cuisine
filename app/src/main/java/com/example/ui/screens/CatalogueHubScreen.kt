package com.example.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.DifficultyLevel
import com.example.model.WorkshopCategory
import com.example.ui.AtelierUiState

private enum class CatalogueSubTab(val label: String) {
    GESTES("Techniques & Gestes"),
    ATELIERS("Fiches du catalogue"),
}

@Composable
fun CatalogueHubScreen(
    uiState: AtelierUiState,
    onSearchQueryChange: (String) -> Unit,
    onCategorySelected: (WorkshopCategory) -> Unit,
    onDifficultySelected: (DifficultyLevel?) -> Unit,
    onTechniqueCategorySelected: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenWorkshop: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeSubTab by rememberSaveable { mutableStateOf(CatalogueSubTab.GESTES) }

    Column(modifier = modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("catalogue_subtab_row"),
        ) {
            CatalogueSubTab.entries.forEachIndexed { index, subTab ->
                SegmentedButton(
                    selected = activeSubTab == subTab,
                    onClick = { activeSubTab = subTab },
                    shape = SegmentedButtonDefaults.itemShape(index, CatalogueSubTab.entries.size),
                    modifier = Modifier.testTag("catalogue_subtab_${subTab.name.lowercase()}"),
                ) {
                    Text(subTab.label)
                }
            }
        }

        when (activeSubTab) {
            CatalogueSubTab.GESTES -> TechniquesScreen(
                uiState = uiState,
                onCategorySelected = onTechniqueCategorySelected,
                modifier = Modifier.weight(1f),
            )

            CatalogueSubTab.ATELIERS -> AteliersHomeScreen(
                uiState = uiState,
                onSearchQueryChange = onSearchQueryChange,
                onCategorySelected = onCategorySelected,
                onDifficultySelected = onDifficultySelected,
                onToggleFavorite = onToggleFavorite,
                onOpenWorkshop = onOpenWorkshop,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
