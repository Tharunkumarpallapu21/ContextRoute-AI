package com.example.ui.travel

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AssistanceRequirement
import com.example.data.model.HazardReport
import com.example.data.model.TravelPreferencesState
import com.example.data.model.TravelPurpose
import com.example.data.model.TravellingWithOption

@Composable
fun TravelContextScreen(
    uiState: TravelPreferencesState,
    onBackClick: () -> Unit,
    onPurposeClick: (TravelPurpose) -> Unit,
    onTravellingWithClick: (TravellingWithOption) -> Unit,
    onAssistanceClick: (AssistanceRequirement) -> Unit,
    onClearClick: () -> Unit,
    onNextVehicleClick: () -> Unit,
    onDoneClick: () -> Unit,
    routeHazards: List<HazardReport> = emptyList(),
    modifier: Modifier = Modifier
) {
    val hasAnySelection = uiState.selectedPurpose != null ||
        uiState.travellingWith.isNotEmpty() ||
        uiState.assistanceRequirements.isNotEmpty()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
        ) {
            val metadata = buildList {
                uiState.selectedPurpose?.let { add(it.label) }
                if (uiState.travellingWith.isNotEmpty()) {
                    add(uiState.travellingWith.joinToString { it.label })
                }
                if (uiState.assistanceRequirements.isNotEmpty()) {
                    add("${uiState.assistanceRequirements.size} support needs")
                }
            }.joinToString(" • ").ifBlank { "Choose preferences to personalize your route" }

            TravelContextSummaryHeader(
                title = uiState.selectedPurpose?.label ?: "Travel context",
                metadata = metadata,
                onBack = onBackClick,
                onClear = onClearClick,
                canClear = hasAnySelection
            )

            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("travel_context_list"),
                contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "purpose") {
                    TravelContextSection(
                        selectedPurpose = uiState.selectedPurpose,
                        onPurposeClick = onPurposeClick
                    )
                }

                item(key = "travelling_with") {
                    TravellingWithSection(
                        selectedOptions = uiState.travellingWith,
                        onOptionClick = onTravellingWithClick
                    )
                }

                item(key = "assistance") {
                    AssistanceOptionsSection(
                        selectedOptions = uiState.assistanceRequirements,
                        onOptionClick = onAssistanceClick
                    )
                }
                item(key = "route_hazards") {
                    TravelContextHazardRows(hazards = routeHazards)
                }
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 6.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDoneClick,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("travel_context_done_button")
                        ) {
                            Text("Save")
                        }
                        Button(
                            onClick = onNextVehicleClick,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("travel_context_next_vehicle_button")
                        ) {
                            Text("Vehicle")
                        }
                    }
                }
            }
        }
    }
}
