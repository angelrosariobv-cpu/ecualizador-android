package com.ecualizador.global.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ecualizador.global.EqualizerViewModel
import com.ecualizador.global.R
import com.ecualizador.global.data.BAND_COUNT
import com.ecualizador.global.data.BAND_DESCRIPTIONS
import com.ecualizador.global.data.BAND_LABELS
import com.ecualizador.global.data.MAX_BOOST_DB
import com.ecualizador.global.data.MAX_DB
import com.ecualizador.global.data.MIN_DB
import kotlin.math.roundToInt

@Composable
fun EqualizerScreen(viewModel: EqualizerViewModel = viewModel()) {
    val scheme = MaterialTheme.colorScheme
    val state by viewModel.state.collectAsState()
    val locked by viewModel.locked.collectAsState()
    val engineError by viewModel.engineError.collectAsState()
    val context = LocalContext.current

    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background)
    ) {
        // Fondo sutil con el acento de la paleta activa.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to scheme.primary.copy(alpha = 0.16f),
                        0.32f to scheme.secondary.copy(alpha = 0.07f),
                        0.7f to Color.Transparent,
                        1f to Color.Transparent
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(scheme.secondary.copy(alpha = 0.10f), Color.Transparent),
                        radius = 900f,
                        center = androidx.compose.ui.geometry.Offset(900f, 120f)
                    )
                )
        )
        Scaffold(containerColor = Color.Transparent) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(top = 20.dp, bottom = 32.dp)
            ) {
            item {
                HeaderCard(
                    enabled = state.enabled,
                    locked = locked,
                    onToggle = viewModel::setEnabled,
                    onToggleLock = { viewModel.setLocked(!locked) },
                    onPalette = viewModel::randomizePalette,
                    onReset = viewModel::reset
                )
            }
            item {
                BoostCard(boostDb = state.boostDb, locked = locked, onChange = viewModel::setBoost)
            }
            item {
                BatteryCard()
            }
            item {
                UpdateSection()
            }
            if (engineError) {
                item {
                    SectionCard {
                        Text(
                            text = "Este dispositivo no permitió aplicar el ecualizador global.",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, start = 4.dp, end = 4.dp)
                ) {
                    Text(
                        text = "Bandas",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "10 bandas",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            item {
                SectionCard {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        state.bands.forEachIndexed { index, value ->
                            BandRow(
                                index = index,
                                value = value,
                                locked = locked,
                                onChange = { viewModel.setBand(index, it) }
                            )
                            if (index < BAND_COUNT - 1) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun HeaderCard(
    enabled: Boolean,
    locked: Boolean,
    onToggle: (Boolean) -> Unit,
    onToggleLock: () -> Unit,
    onPalette: () -> Unit,
    onReset: () -> Unit
) {
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Ecualizador",
                    style = MaterialTheme.typography.headlineSmall
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                if (enabled) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                            )
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = if (enabled) "Activo" else "Apagado (bypass)",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (enabled) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(
                onClick = onPalette,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                        shape = CircleShape
                    ),
                colors = IconButtonDefaults.iconButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_palette),
                    contentDescription = "Cambiar paleta de colores",
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(6.dp))
            Switch(
                checked = enabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                    uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                    uncheckedBorderColor = MaterialTheme.colorScheme.outline
                )
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            IconButton(
                onClick = onToggleLock,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .border(
                        width = 1.dp,
                        color = if (locked) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                        else MaterialTheme.colorScheme.outline,
                        shape = CircleShape
                    ),
                colors = IconButtonDefaults.iconButtonColors(
                    contentColor = if (locked) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                Icon(
                    painter = painterResource(
                        if (locked) R.drawable.ic_lock else R.drawable.ic_lock_open
                    ),
                    contentDescription = if (locked) "Desbloquear sliders" else "Bloquear sliders",
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = if (locked) "Sliders bloqueados" else "Sliders desbloqueados",
                style = MaterialTheme.typography.bodySmall,
                color = if (locked) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = onReset,
                shape = MaterialTheme.shapes.small,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text("Reset", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun BoostCard(boostDb: Int, locked: Boolean, onChange: (Int) -> Unit) {
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Refuerzo de volumen",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = formatDb(boostDb),
                style = MaterialTheme.typography.titleMedium,
                color = if (boostDb > 0) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Slider(
            value = boostDb.toFloat(),
            onValueChange = { onChange(it.roundToInt()) },
            enabled = !locked,
            valueRange = 0f..MAX_BOOST_DB.toFloat(),
            steps = MAX_BOOST_DB - 1,
            colors = eqSliderColors()
        )
        Text(
            text = "Aumenta la ganancia global. Valores altos pueden causar distorsión.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun BatteryCard() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var ignoringBattery by remember { mutableStateOf(isIgnoringBatteryOptimizations(context)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                ignoringBattery = isIgnoringBatteryOptimizations(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    SectionCard {
        Text(
            text = "Segundo plano",
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            text = if (ignoringBattery) {
                "Optimización de batería desactivada: el ecualizador seguirá activo."
            } else {
                "Android puede detener el ecualizador al cambiar de app. Desactiva la optimización de batería para evitarlo."
            },
            style = MaterialTheme.typography.bodySmall,
            color = if (ignoringBattery) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (!ignoringBattery) {
            Button(
                onClick = {
                    context.startActivity(
                        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Abrir ajustes de batería")
            }
        }
    }
}

@Composable
private fun BandRow(
    index: Int,
    value: Int,
    locked: Boolean,
    onChange: (Int) -> Unit
) {
    var expanded by rememberSaveable(index) { mutableStateOf(false) }

    Column {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = BAND_LABELS[index],
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (locked) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.width(42.dp)
            )
            Slider(
                value = value.toFloat(),
                onValueChange = { onChange(it.roundToInt()) },
                enabled = !locked,
                valueRange = MIN_DB.toFloat()..MAX_DB.toFloat(),
                steps = MAX_DB - MIN_DB - 1,
                colors = eqSliderColors(),
                modifier = Modifier.weight(1f)
            )
            Text(
                text = formatDb(value),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.End,
                color = if (value != 0 && !locked) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(58.dp)
            )
            TextButton(
                onClick = { expanded = !expanded },
                modifier = Modifier.size(32.dp),
                contentPadding = PaddingValues(0.dp)
            ) {
                Text(
                    text = "?",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        AnimatedVisibility(visible = expanded) {
            Text(
                text = BAND_DESCRIPTIONS[index],
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp, bottom = 8.dp, end = 40.dp)
            )
        }
    }
}

@Composable
private fun eqSliderColors() = SliderDefaults.colors(
    thumbColor = MaterialTheme.colorScheme.primary,
    activeTrackColor = MaterialTheme.colorScheme.primary,
    inactiveTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
    disabledThumbColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
    disabledActiveTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
    disabledInactiveTrackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
)

private fun formatDb(value: Int): String = if (value > 0) "+$value dB" else "$value dB"

private fun isIgnoringBatteryOptimizations(context: Context): Boolean {
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
    return powerManager.isIgnoringBatteryOptimizations(context.packageName)
}
