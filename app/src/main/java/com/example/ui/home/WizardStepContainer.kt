package com.example.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.assets.PremiumAsset
import com.example.ui.assets.PremiumImage
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RouteBlueDark
import com.example.ui.theme.RouteHeader

private val journeyStages = listOf(
    "Location" to PremiumAsset.PLAN_JOURNEY,
    "Context" to PremiumAsset.DAILY_COMMUTE,
    "Vehicle" to PremiumAsset.VEHICLES_HERO,
    "Road" to PremiumAsset.ROAD_PREFERENCES_HERO,
    "Route" to PremiumAsset.ROUTE_ALTERNATIVES
)

@Composable
fun WizardStepContainer(
    currentStep: Int,
    title: String,
    subtitle: String,
    primaryButtonText: String,
    onPrimaryClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPrimaryEnabled: Boolean = true,
    primaryButtonTag: String = "wizard_primary_button",
    onBackClick: (() -> Unit)? = null,
    backButtonTag: String = "wizard_back_button",
    content: @Composable ColumnScope.() -> Unit
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val compact = maxHeight < 550.dp || androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.35f
        Column(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxWidth().background(RouteHeader).padding(horizontal = 16.dp, vertical = 8.dp)) {
                if (!compact) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        journeyStages.forEachIndexed { index, (label, asset) ->
                            val active = index + 1 == currentStep
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                PremiumImage(
                                    asset,
                                    Modifier.size(54.dp)
                                        .background(if (active) PureWhite else PureWhite.copy(alpha = 0.12f), CircleShape)
                                        .padding(4.dp),
                                    contentDescription = null
                                )
                                Text(label, style = MaterialTheme.typography.labelSmall, color = PureWhite)
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                        if (!compact) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                    }
                    if (!compact) {
                        PremiumImage(journeyStages[currentStep - 1].second, Modifier.size(114.dp), contentDescription = null)
                    }
                }
            }
            val scroll = if (currentStep == 1) Modifier.verticalScroll(rememberScrollState()) else Modifier
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).then(scroll),
                content = content
            )
            Box(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(horizontal = 16.dp, vertical = 8.dp)) {
                WizardBottomActionBar(
                    primaryButtonText = primaryButtonText,
                    onPrimaryClick = onPrimaryClick,
                    isPrimaryEnabled = isPrimaryEnabled,
                    primaryButtonTag = primaryButtonTag,
                    onBackClick = onBackClick,
                    backButtonTag = backButtonTag
                )
            }
        }
    }
}

/**
 * Standard scrollable layout for step-specific selection chips.
 * Ensures consistent padding, vertical spacing (10.dp), and fill behavior.
 */
@Composable
fun WizardSelectionChipsLayout(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(vertical = 4.dp),
    content: LazyListScope.() -> Unit
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = contentPadding,
        content = content
    )
}

/**
 * Clean, box-free Material 3 selection chip with consistent styling.
 */
@Composable
fun WizardSelectableChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    description: String? = null,
    icon: ImageVector? = null,
    premiumAsset: PremiumAsset? = null,
    isMultiSelect: Boolean = false,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 17.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (premiumAsset != null) {
                PremiumImage(premiumAsset, Modifier.size(60.dp), contentDescription = null)
                Spacer(modifier = Modifier.width(14.dp))
            } else if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!description.isNullOrBlank()) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .background(
                            color = MaterialTheme.colorScheme.primary,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Selected",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            } else if (isMultiSelect) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .background(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = CircleShape
                        )
                )
            }
        }
    }
}

/**
 * Standard bottom action bar with Back and Primary CTA buttons.
 */
@Composable
fun WizardBottomActionBar(
    primaryButtonText: String,
    onPrimaryClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPrimaryEnabled: Boolean = true,
    primaryButtonTag: String = "wizard_primary_button",
    onBackClick: (() -> Unit)? = null,
    backButtonTag: String = "wizard_back_button"
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBackClick != null) {
            OutlinedButton(
                onClick = onBackClick,
                contentPadding = PaddingValues(horizontal = 8.dp),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag(backButtonTag)
            ) {
                Text(
                    text = "Back",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }

        Button(
            onClick = onPrimaryClick,
            enabled = isPrimaryEnabled,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = RouteBlueDark,
                contentColor = PureWhite,
                disabledContainerColor = androidx.compose.ui.graphics.Color(0xFFCBD5E1),
                disabledContentColor = androidx.compose.ui.graphics.Color(0xFF526174)
            ),
            modifier = Modifier
                .weight(if (onBackClick != null) 2.3f else 1f)
                .height(52.dp)
                .testTag(primaryButtonTag)
        ) {
            Text(
                text = primaryButtonText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
