package com.example.ui.home

import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import com.example.ui.theme.premiumHero
import com.example.ui.theme.IsometricArt
import com.example.ui.theme.SemanticIllustration
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import com.example.R
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ContextRouteActionButton

/**
 * Reusable container for wizard steps.
 * Provides:
 * - Top step progress indicator ("Step X of 5" + progress bar)
 * - Step header (Title and Subtitle/Instructions)
 * - Standardized layout area for selection chips / content
 * - Standard bottom action bar with Back and Primary CTA buttons
 */
@Composable
fun WizardStepContainer(
    currentStep: Int,
    totalSteps: Int = 5,
    title: String,
    subtitle: String,
    primaryButtonText: String,
    onPrimaryClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPrimaryEnabled: Boolean = true,
    primaryButtonTag: String = "wizard_primary_button",
    onBackClick: (() -> Unit)? = null,
    backButtonTag: String = "wizard_back_button",
    showStepIndicatorHeader: Boolean = true,
    headerExtraContent: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val action: @Composable () -> Unit = {
        WizardBottomActionBar(
            primaryButtonText = primaryButtonText,
            onPrimaryClick = onPrimaryClick,
            isPrimaryEnabled = isPrimaryEnabled,
            primaryButtonTag = primaryButtonTag,
            onBackClick = onBackClick,
            backButtonTag = backButtonTag
        )
    }
    Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        if (showStepIndicatorHeader) {
            WizardStepProgressHeader(currentStep = currentStep, totalSteps = totalSteps,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        }
        JourneyVisualHeader(step = currentStep, title = title, subtitle = subtitle, integrated = true)

        // The white form flows directly into the hero, as in the approved reference.
        // The coloured strip behind its rounded corners is decorative, not another card.
        Box(Modifier.weight(1f).fillMaxWidth()) {
            // The hero already feathers to the page colour; no hard navy strip.
            if (currentStep == 1) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 0.dp)) {
                    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (headerExtraContent != null) headerExtraContent()
                            content()
                            action()
                        }
                    }
                }
            } else {
                Surface(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    shadowElevation = 2.dp
                ) {
                    Column(Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 8.dp)) {
                        if (headerExtraContent != null) headerExtraContent()
                        Column(Modifier.weight(1f).fillMaxWidth(), content = content)
                    }
                }
            }
        }
        if (currentStep != 1) {
            Surface(color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()) {
                Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { action() }
            }
        }
    }
}

/**
 * Top progress indicator showing "Step X of Total" badge and linear progress indicator.
 */
@Composable
fun WizardStepProgressHeader(
    currentStep: Int,
    totalSteps: Int = 5,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.testTag("wizard_step_badge")
            ) {
                Text(
                    text = "Step $currentStep of $totalSteps",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
            Text(
                text = "${((currentStep.toFloat() / totalSteps.toFloat()) * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        LinearProgressIndicator(
            progress = { currentStep / totalSteps.toFloat() },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .testTag("wizard_progress_indicator"),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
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
        verticalArrangement = Arrangement.spacedBy(8.dp),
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
    isMultiSelect: Boolean = false,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val selectionFill by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.surface,
        animationSpec = tween(180), label = "selection_fill")
    val selectionBorder by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        animationSpec = tween(180), label = "selection_border")
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .selectable(selected = selected, role = if (isMultiSelect) Role.Checkbox else Role.RadioButton, onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = selectionFill,
        border = BorderStroke(
            width = if (selected) 2.dp else 0.8.dp,
            color = selectionBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                SemanticIllustration(icon, Modifier.size(width = 72.dp, height = 50.dp), label)
                Spacer(Modifier.width(8.dp))
                Box(Modifier.fillMaxHeight().width(1.dp).background(selectionBorder.copy(alpha = 0.68f)))
                Spacer(Modifier.width(10.dp))
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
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
                        .size(20.dp)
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
            } else {
                Box(
                    modifier = Modifier
                        .size(20.dp)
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
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBackClick != null) {
            OutlinedButton(
                onClick = onBackClick,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                modifier = Modifier
                    .weight(0.55f)
                    .heightIn(min = 48.dp)
                    .testTag(backButtonTag)
            ) {
                Text(
                    text = "Back",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        ContextRouteActionButton(
            label = primaryButtonText,
            onClick = onPrimaryClick,
            enabled = isPrimaryEnabled,
            modifier = Modifier.weight(if (onBackClick != null) 1.2f else 1f).testTag(primaryButtonTag)
        )
    }
}

/** Compact illustrative header. Assets are original decorative artwork, not live map data. */
@Composable
fun JourneyVisualHeader(
    step: Int,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    integrated: Boolean = false
) {
    val keys = listOf("location", "context", "vehicle", "road", "route")
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = if (integrated) androidx.compose.ui.graphics.RectangleShape else RoundedCornerShape(22.dp),
        color = Color.Transparent
    ) {
        Box(Modifier.fillMaxWidth().premiumHero()) {
            Row(Modifier.fillMaxWidth().heightIn(min = 136.dp)
                .padding(start = 16.dp, end = 10.dp, top = 8.dp, bottom = 28.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(title, style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold, color = Color.White)
                    if (subtitle.isNotBlank()) Text(subtitle,
                        style = MaterialTheme.typography.bodyMedium, color = Color(0xFFEAF3FF))
                }
                IsometricArt(keys[(step - 1).coerceIn(0, 4)],
                    Modifier.size(width = 118.dp, height = 90.dp))
            }
        }
    }
}
