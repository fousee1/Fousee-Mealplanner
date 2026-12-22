package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.LunchDining
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.SetMeal
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.R
import com.example.model.AiTaskState
import com.example.model.Meal
import com.example.model.ProteinType
import com.example.ui.theme.BeefTileBg
import com.example.ui.theme.BeefTileFg
import com.example.ui.theme.ChickenTileBg
import com.example.ui.theme.ChickenTileFg
import com.example.ui.theme.FishTileBg
import com.example.ui.theme.FishTileFg
import com.example.ui.theme.GoldenContainer
import com.example.ui.theme.GoldenStar
import com.example.ui.theme.OnGoldenContainer
import com.example.ui.theme.OtherTileBg
import com.example.ui.theme.OtherTileFg
import com.example.ui.theme.PorkTileBg
import com.example.ui.theme.PorkTileFg
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

fun proteinColors(proteinRaw: String): Pair<Color, Color> = when (ProteinType.fromName(proteinRaw)) {
    ProteinType.CHICKEN -> ChickenTileBg to ChickenTileFg
    ProteinType.BEEF -> BeefTileBg to BeefTileFg
    ProteinType.PORK -> PorkTileBg to PorkTileFg
    ProteinType.FISH -> FishTileBg to FishTileFg
    ProteinType.OTHER -> OtherTileBg to OtherTileFg
}

fun proteinIcon(proteinRaw: String): ImageVector = when (ProteinType.fromName(proteinRaw)) {
    ProteinType.CHICKEN -> Icons.Rounded.Restaurant
    ProteinType.BEEF -> Icons.Rounded.LunchDining
    ProteinType.PORK -> Icons.Rounded.Restaurant
    ProteinType.FISH -> Icons.Rounded.SetMeal
    ProteinType.OTHER -> Icons.Rounded.Eco
}

@Composable
fun MealThumbnail(
    meal: Meal?,
    size: Dp,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
    showBeanoBadge: Boolean = true
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(modifier = modifier.size(size)) {
        val drawableRes = when (meal?.drawableKey) {
            "salad" -> R.drawable.img_meal_salad
            "bowl" -> R.drawable.img_meal_bowl
            "pasta" -> R.drawable.img_meal_pasta
            else -> null
        }

        var remoteImageFailed by remember(meal?.photoUrl) { mutableStateOf(false) }

        if (!meal?.photoUrl.isNullOrBlank() && !remoteImageFailed) {
            AsyncImage(
                model = meal?.photoUrl,
                contentDescription = meal?.name ?: "Meal photo",
                contentScale = ContentScale.Crop,
                onError = { remoteImageFailed = true },
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
        } else if (drawableRes != null) {
            Image(
                painter = painterResource(drawableRes),
                contentDescription = meal?.name ?: "Meal photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
            )
        } else {
            val (bg, fg) = proteinColors(meal?.protein ?: ProteinType.OTHER.name)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = proteinIcon(meal?.protein ?: ProteinType.OTHER.name),
                    contentDescription = meal?.name ?: "Meal",
                    tint = fg,
                    modifier = Modifier.size((size.value * 0.42f).dp)
                )
            }
        }

        if (showBeanoBadge && meal?.needsBeano == true) {
            val badgeSize = if (size >= 140.dp) 34.dp else 24.dp
            val emojiSize = if (size >= 140.dp) 18.sp else 12.sp
            Surface(
                shape = CircleShape,
                color = GoldenContainer,
                shadowElevation = 2.dp,
                border = BorderStroke(1.dp, GoldenStar),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(if (size >= 140.dp) 10.dp else 4.dp)
                    .size(badgeSize)
                    .semantics { contentDescription = "Needs Beano" }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "💨",
                        fontSize = emojiSize
                    )
                }
            }
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = containerColor,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun FodmapGarlicBanner(
    warning: String,
    modifier: Modifier = Modifier
) {
    if (warning.isBlank()) return
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = "Low FODMAP warning",
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = warning,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
fun AiTaskStatusCard(
    aiState: AiTaskState,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (aiState) {
        AiTaskState.Idle -> Unit
        is AiTaskState.Loading -> {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.5.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = aiState.label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
        is AiTaskState.Success -> {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = modifier
                    .fillMaxWidth()
                    .clickable { onDismiss() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = aiState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("OK")
                    }
                }
            }
        }
        is AiTaskState.Error -> {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = aiState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("Close")
                    }
                }
            }
        }
    }
}

private fun energyCaption(energy: Int): String = when (energy) {
    in 0..2 -> "Keep it super easy — takeout, sandwiches, or leftovers are totally fine."
    in 3..4 -> "Low-effort week — short prep and cozy one-pot dinners."
    in 5..7 -> "Steady energy — a good mix of easy weeknights and fresh meals."
    else -> "Great energy! Room for fuller meals and extra prep."
}

/**
 * Custom 0–10 circular drag wheel pop-up requested in the handoff spec (explicitly NOT a slider).
 */
@Composable
fun EnergyDragWheelDialog(
    initialEnergy: Int,
    onSave: (Int) -> Unit,
    onSkip: () -> Unit
) {
    var selectedEnergy by remember(initialEnergy) { mutableIntStateOf(initialEnergy.coerceIn(0, 10)) }
    val primaryColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val surfaceColor = MaterialTheme.colorScheme.surface

    val density = LocalDensity.current
    val strokePx = with(density) { 22.dp.toPx() }
    val knobRadiusPx = with(density) { 18.dp.toPx() }

    fun energyFromPoint(pt: Offset, center: Offset): Int {
        val dx = pt.x - center.x
        val dy = pt.y - center.y
        var angleDeg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
        // Map arc starting at 135° (bottom-left) clockwise sweeping 270° to 45° (bottom-right)
        var rel = (angleDeg - 135f + 360f) % 360f
        if (rel > 315f) rel = 0f
        else if (rel > 270f) rel = 270f
        return ((rel / 270f) * 10f).roundToInt().coerceIn(0, 10)
    }

    Dialog(onDismissRequest = onSkip) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = surfaceColor,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("energy_wheel_dialog")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "How's your energy this week?",
                    style = MaterialTheme.typography.headlineSmall,
                    color = onSurface,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Spin the wheel from 0 to 10 so meal suggestions match your week.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(18.dp))

                Box(
                    modifier = Modifier
                        .size(230.dp)
                        .testTag("energy_wheel_canvas"),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectTapGestures { offset ->
                                    val center = Offset(size.width / 2f, size.height / 2f)
                                    selectedEnergy = energyFromPoint(offset, center)
                                }
                            }
                            .pointerInput(Unit) {
                                detectDragGestures { change, _ ->
                                    change.consume()
                                    val center = Offset(size.width / 2f, size.height / 2f)
                                    selectedEnergy = energyFromPoint(change.position, center)
                                }
                            }
                    ) {
                        val diameter = size.minDimension - strokePx - knobRadiusPx
                        val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                        val arcSize = Size(diameter, diameter)
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val radius = diameter / 2f

                        // Background track
                        drawArc(
                            color = trackColor,
                            startAngle = 135f,
                            sweepAngle = 270f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )

                        // Active filled arc
                        val activeColor = if (selectedEnergy <= 3) secondaryColor else primaryColor
                        val sweep = (selectedEnergy / 10f) * 270f
                        drawArc(
                            color = activeColor,
                            startAngle = 135f,
                            sweepAngle = sweep.coerceAtLeast(1f),
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )

                        // Tick dots 0..10
                        for (i in 0..10) {
                            val angleRad = ((135f + (i / 10f) * 270f) * PI / 180.0).toFloat()
                            val tx = center.x + radius * cos(angleRad)
                            val ty = center.y + radius * sin(angleRad)
                            drawCircle(
                                color = if (i <= selectedEnergy) surfaceColor.copy(alpha = 0.75f)
                                else onSurface.copy(alpha = 0.22f),
                                radius = if (i == 0 || i == 5 || i == 10) 4.dp.toPx() else 2.5.dp.toPx(),
                                center = Offset(tx, ty)
                            )
                        }

                        // Draggable handle knob
                        val knobAngle = ((135f + sweep) * PI / 180.0).toFloat()
                        val kx = center.x + radius * cos(knobAngle)
                        val ky = center.y + radius * sin(knobAngle)
                        drawCircle(
                            color = activeColor,
                            radius = knobRadiusPx,
                            center = Offset(kx, ky)
                        )
                        drawCircle(
                            color = surfaceColor,
                            radius = knobRadiusPx * 0.48f,
                            center = Offset(kx, ky)
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = selectedEnergy.toString(),
                            style = MaterialTheme.typography.displayMedium,
                            color = if (selectedEnergy <= 3) secondaryColor else primaryColor
                        )
                        Text(
                            text = "out of 10",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Quick tap row for precision / accessibility
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf(0, 2, 5, 7, 10).forEach { value ->
                        val isSelected = selectedEnergy == value
                        Surface(
                            shape = CircleShape,
                            color = if (isSelected) primaryColor else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { selectedEnergy = value }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "$value",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    text = energyCaption(selectedEnergy),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onSkip,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("energy_wheel_skip_button")
                    ) {
                        Text("Skip")
                    }
                    Button(
                        onClick = { onSave(selectedEnergy) },
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("energy_wheel_save_button")
                    ) {
                        Text("Set energy")
                    }
                }
            }
        }
    }
}

@Composable
fun QuantityAdjustDialog(
    itemName: String,
    initialQty: Double,
    unit: String,
    onConfirm: (Double) -> Unit,
    onDismiss: () -> Unit
) {
    var qtyText by remember(initialQty) {
        mutableStateOf(
            if (initialQty % 1.0 == 0.0) initialQty.toInt().toString()
            else initialQty.toString()
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Bought $itemName") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Adjust the amount you bought so your Pantry stays exact.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it },
                    label = { Text(if (unit.isBlank()) "Quantity bought" else "Quantity ($unit)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qty_adjust_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = qtyText.toDoubleOrNull()?.coerceAtLeast(0.1) ?: initialQty
                    onConfirm(parsed)
                },
                modifier = Modifier
                    .height(48.dp)
                    .testTag("qty_adjust_confirm_button")
            ) {
                Text("Add to Pantry")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.height(48.dp)
            ) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpiryDatePickerDialog(
    initialIsoDate: String,
    onDateSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val initialMillis = remember(initialIsoDate) {
        val parts = initialIsoDate.trim().split("-")
        if (parts.size == 3) {
            val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
            cal.set(
                parts[0].toIntOrNull() ?: 2026,
                (parts[1].toIntOrNull() ?: 1) - 1,
                parts[2].toIntOrNull() ?: 1,
                12, 0, 0
            )
            cal.timeInMillis
        } else {
            System.currentTimeMillis()
        }
    }
    val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = pickerState.selectedDateMillis
                    if (millis != null) {
                        val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
                        cal.timeInMillis = millis
                        val iso = String.format(
                            java.util.Locale.ROOT,
                            "%04d-%02d-%02d",
                            cal.get(java.util.Calendar.YEAR),
                            cal.get(java.util.Calendar.MONTH) + 1,
                            cal.get(java.util.Calendar.DAY_OF_MONTH)
                        )
                        onDateSelected(iso)
                    }
                    onDismiss()
                },
                modifier = Modifier.height(48.dp)
            ) {
                Text("Set date")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.height(48.dp)
            ) {
                Text("Cancel")
            }
        }
    ) {
        DatePicker(state = pickerState)
    }
}
