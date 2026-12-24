package com.example.ui.home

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
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
        }
        JourneyVisualHeader(step = currentStep, title = title, subtitle = subtitle, integrated = true)

        // The white form flows directly into the hero, as in the approved reference.
        // The coloured strip behind its rounded corners is decorative, not another card.
        Box(Modifier.weight(1f).fillMaxWidth()) {
            Box(Modifier.fillMaxWidth().height(24.dp).background(
                Brush.horizontalGradient(listOf(Color(0xFF092C64), Color(0xFF005BDB)))))
            if (currentStep == 1) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 0.dp)) {
                    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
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
                Box(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) { action() }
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
        verticalArrangement = Arrangement.spacedBy(6.dp)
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
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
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
        verticalArrangement = Arrangement.spacedBy(5.dp),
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
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = selectionFill,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 0.5.dp,
            color = selectionBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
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
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyLarge,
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
            } else if (isMultiSelect) {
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
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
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

        Button(
            onClick = onPrimaryClick,
            enabled = isPrimaryEnabled,
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .weight(if (onBackClick != null) 1.2f else 1f)
                .heightIn(min = 48.dp)
                .testTag(primaryButtonTag)
        ) {
            Text(
                text = primaryButtonText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
        }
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
    val illustration = when (step) {
        1 -> R.drawable.journey_location_approved
        2 -> R.drawable.journey_context
        3 -> R.drawable.journey_vehicle
        4 -> R.drawable.journey_road
        else -> R.drawable.journey_priority_approved
    }
    val navy = Color(0xFF092C64)
    val blue = Color(0xFF005BDB)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = if (integrated) androidx.compose.ui.graphics.RectangleShape else RoundedCornerShape(20.dp),
        color = navy
    ) {
        Box(Modifier.fillMaxWidth().heightIn(min = if (step == 1) 144.dp else 104.dp)
            .background(Brush.horizontalGradient(listOf(navy, blue)))) {
            if (step == 1 || step == 5) {
                Image(painter = painterResource(illustration), contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.align(Alignment.CenterEnd).fillMaxWidth(0.55f).height(if (step == 1) 144.dp else 104.dp))
                Box(Modifier.align(Alignment.CenterEnd).fillMaxWidth(0.55f).height(if (step == 1) 144.dp else 104.dp)
                    .background(Brush.horizontalGradient(listOf(Color(0xFF10458F), Color.Transparent))))
            } else {
                Image(painter = painterResource(illustration), contentDescription = null,
                    modifier = Modifier.align(Alignment.CenterEnd).padding(end = 8.dp).size(104.dp))
            }
            Column(Modifier.align(Alignment.CenterStart).fillMaxWidth(if (step == 1 || step == 5) 0.51f else 0.65f)
                .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(title, style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold, color = Color.White)
                if (subtitle.isNotBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFEAF3FF))
                }
            }
        }
    }
}
