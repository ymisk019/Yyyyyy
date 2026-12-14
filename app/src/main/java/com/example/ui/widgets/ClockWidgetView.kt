package com.example.ui.widgets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.i18n.LocalLauncherStrings
import com.example.model.ClockWidgetStyle
import com.example.model.CustomFontInfo
import com.example.model.HomeItem
import com.example.model.PresetFont
import com.example.model.WeatherCondition
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.ui.theme.SlateSurfaceTranslucent
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TajawalFontFamily
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ClockWidgetView(
  clock: HomeItem.ClockWidgetItem,
  fontFamily: FontFamily,
  isEditMode: Boolean,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalLauncherStrings.current
  var now by remember { mutableStateOf(LocalDateTime.now()) }

  LaunchedEffect(clock.showSeconds) {
    while (true) {
      val current = LocalDateTime.now()
      now = current
      val delayMs = if (clock.showSeconds) {
        1000L - (current.nano / 1_000_000L)
      } else {
        ((60 - current.second) * 1000L) - (current.nano / 1_000_000L)
      }.coerceIn(250L, 60_000L)
      delay(delayMs)
    }
  }

  val locale = remember(strings.isRtl) {
    if (strings.isRtl) Locale("ar") else Locale.getDefault()
  }
  val timePattern = remember(clock.is24Hour, clock.showSeconds) {
    when {
      clock.is24Hour && clock.showSeconds -> "HH:mm:ss"
      clock.is24Hour -> "HH:mm"
      clock.showSeconds -> "hh:mm:ss a"
      else -> "hh:mm a"
    }
  }
  val timeText = remember(now, timePattern, locale) {
    now.format(DateTimeFormatter.ofPattern(timePattern, locale))
  }
  val dateText = remember(now.toLocalDate(), locale) {
    now.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", locale))
  }
  val dayOfWeekText = remember(now.toLocalDate(), locale) {
    now.format(DateTimeFormatter.ofPattern("EEEE", locale))
  }
  val fullDateText = remember(now.toLocalDate(), locale) {
    now.format(DateTimeFormatter.ofPattern("d MMMM yyyy", locale))
  }

  val tintColor = remember(clock.colorArgb) { Color(clock.colorArgb) }
  val secondaryColor = remember(tintColor) { tintColor.copy(alpha = 0.78f) }
  val cardShape = RoundedCornerShape(22.dp)

  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .clip(cardShape)
      .then(
        if (clock.showCardBackground) {
          Modifier
            .background(SlateSurfaceTranslucent.copy(alpha = 0.72f))
            .border(1.dp, tintColor.copy(alpha = 0.2f), cardShape)
        } else {
          Modifier
        }
      )
      .combinedClickable(
        onClick = onClick,
        onLongClick = onLongClick,
      )
      .padding(horizontal = 14.dp, vertical = 10.dp)
      .testTag("clock_widget_${clock.id}"),
    contentAlignment = Alignment.Center,
  ) {
    val boxMaxHeight = maxHeight
    val boxMaxWidth = maxWidth
    val compactHeight = boxMaxHeight < 92.dp
    val compactWidth = boxMaxWidth < 190.dp

    when (clock.style) {
      ClockWidgetStyle.DIGITAL -> {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          Text(
            text = timeText,
            color = tintColor,
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = when {
              compactWidth || compactHeight -> 24.sp
              boxMaxHeight > 150.dp -> 44.sp
              else -> 34.sp
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (clock.showDate) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = dateText,
              color = secondaryColor,
              fontFamily = fontFamily,
              fontWeight = FontWeight.Medium,
              fontSize = if (compactHeight) 11.sp else 14.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      ClockWidgetStyle.ANALOG -> {
        val dialSize = (minOf(maxWidth, maxHeight) * if (clock.showDate && !compactWidth) 0.75f else 0.86f)
          .coerceIn(48.dp, 180.dp)
        if (clock.showDate && maxWidth > maxHeight * 1.4f) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            AnalogDial(
              now = now,
              showSeconds = clock.showSeconds,
              color = tintColor,
              modifier = Modifier.size(dialSize),
            )
            Column {
              Text(
                text = dayOfWeekText,
                color = tintColor,
                fontFamily = fontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = fullDateText,
                color = secondaryColor,
                fontFamily = fontFamily,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        } else {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            AnalogDial(
              now = now,
              showSeconds = clock.showSeconds,
              color = tintColor,
              modifier = Modifier.size(dialSize),
            )
            if (clock.showDate && !compactHeight) {
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = dateText,
                color = secondaryColor,
                fontFamily = fontFamily,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }

      ClockWidgetStyle.DATE_FOCUS -> {
        Column(
          horizontalAlignment = Alignment.Start,
          verticalArrangement = Arrangement.Center,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = dayOfWeekText,
            color = tintColor,
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (compactHeight) 18.sp else 24.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = fullDateText,
            color = secondaryColor,
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = if (compactHeight) 12.sp else 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = timeText,
            color = tintColor.copy(alpha = 0.9f),
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = if (compactHeight) 14.sp else 18.sp,
            maxLines = 1,
          )
        }
      }

      ClockWidgetStyle.WEATHER_CLOCK -> {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = timeText,
              color = tintColor,
              fontFamily = fontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = if (compactWidth || compactHeight) 22.sp else 32.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (clock.showDate) {
              Text(
                text = dateText,
                color = secondaryColor,
                fontFamily = fontFamily,
                fontSize = if (compactHeight) 11.sp else 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          if (!compactWidth) {
            Spacer(modifier = Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = iconForWeather(clock.weatherCondition),
                  contentDescription = null,
                  tint = tintColor,
                  modifier = Modifier.size(if (compactHeight) 20.dp else 26.dp),
                )
                Text(
                  text = clock.weatherTemp.ifBlank { "--°" },
                  color = tintColor,
                  fontFamily = fontFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = if (compactHeight) 16.sp else 22.sp,
                )
              }
              val subtitle = clock.weatherCity.ifBlank {
                if (isEditMode || clock.weatherTemp.isBlank()) strings.weatherPromptTapToSet else ""
              }
              if (subtitle.isNotBlank()) {
                Text(
                  text = subtitle,
                  color = secondaryColor,
                  fontFamily = fontFamily,
                  fontSize = 11.sp,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AnalogDial(
  now: LocalDateTime,
  showSeconds: Boolean,
  color: Color,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    val radius = size.minDimension / 2f
    val center = Offset(size.width / 2f, size.height / 2f)

    drawCircle(
      color = color.copy(alpha = 0.25f),
      radius = radius,
      center = center,
      style = Stroke(width = 2.dp.toPx()),
    )

    // 12 hour markers
    for (i in 0 until 12) {
      val angle = (i * 30.0 - 90.0) * PI / 180.0
      val innerR = radius * if (i % 3 == 0) 0.78f else 0.86f
      val outerR = radius * 0.94f
      drawLine(
        color = color.copy(alpha = if (i % 3 == 0) 0.85f else 0.45f),
        start = Offset(center.x + (innerR * cos(angle)).toFloat(), center.y + (innerR * sin(angle)).toFloat()),
        end = Offset(center.x + (outerR * cos(angle)).toFloat(), center.y + (outerR * sin(angle)).toFloat()),
        strokeWidth = if (i % 3 == 0) 2.dp.toPx() else 1.2.dp.toPx(),
        cap = StrokeCap.Round,
      )
    }

    val hour = (now.hour % 12) + now.minute / 60f
    val minute = now.minute + now.second / 60f
    val hourAngle = (hour * 30.0 - 90.0) * PI / 180.0
    val minAngle = (minute * 6.0 - 90.0) * PI / 180.0

    drawLine(
      color = color,
      start = center,
      end = Offset(
        center.x + (radius * 0.52f * cos(hourAngle)).toFloat(),
        center.y + (radius * 0.52f * sin(hourAngle)).toFloat(),
      ),
      strokeWidth = 3.5.dp.toPx(),
      cap = StrokeCap.Round,
    )

    drawLine(
      color = color,
      start = center,
      end = Offset(
        center.x + (radius * 0.74f * cos(minAngle)).toFloat(),
        center.y + (radius * 0.74f * sin(minAngle)).toFloat(),
      ),
      strokeWidth = 2.4.dp.toPx(),
      cap = StrokeCap.Round,
    )

    if (showSeconds) {
      val secAngle = (now.second * 6.0 - 90.0) * PI / 180.0
      drawLine(
        color = color.copy(alpha = 0.8f),
        start = center,
        end = Offset(
          center.x + (radius * 0.82f * cos(secAngle)).toFloat(),
          center.y + (radius * 0.82f * sin(secAngle)).toFloat(),
        ),
        strokeWidth = 1.4.dp.toPx(),
        cap = StrokeCap.Round,
      )
    }

    drawCircle(color = color, radius = 3.dp.toPx(), center = center)
  }
}

private fun iconForWeather(condition: WeatherCondition): ImageVector {
  return when (condition) {
    WeatherCondition.SUNNY -> Icons.Rounded.WbSunny
    WeatherCondition.PARTLY_CLOUDY -> Icons.Rounded.WbCloudy
    WeatherCondition.CLOUDY -> Icons.Rounded.Cloud
    WeatherCondition.RAINY -> Icons.Rounded.Umbrella
    WeatherCondition.CLEAR_NIGHT -> Icons.Rounded.NightsStay
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClockEditorDialog(
  clock: HomeItem.ClockWidgetItem,
  maxCols: Int,
  maxRows: Int,
  importedFonts: List<CustomFontInfo>,
  onUpdateClock: (HomeItem.ClockWidgetItem) -> Unit,
  onResizeClock: (colSpan: Int, rowSpan: Int) -> Boolean,
  onDismiss: () -> Unit,
) {
  val strings = LocalLauncherStrings.current
  var draft by remember(clock.id) { mutableStateOf(clock) }

  val colorSwatches = remember {
    listOf(
      0xFFFFFFFFL,
      0xFF38BDF8L,
      0xFF2DD4BFL,
      0xFFFBBF24L,
      0xFFFB7185L,
      0xFFC084FCL,
      0xFF0F172AL,
    )
  }

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp,
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 600.dp),
    ) {
      Column(
        modifier = Modifier
          .verticalScroll(rememberScrollState())
          .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(strings.clockWidgetTitle, style = MaterialTheme.typography.titleLarge)
          TextButton(onClick = onDismiss) { Text(strings.done) }
        }

        // Style selector
        Text(strings.clockStyleLabel, style = MaterialTheme.typography.titleMedium)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          listOf(
            ClockWidgetStyle.DIGITAL to strings.clockStyleDigital,
            ClockWidgetStyle.ANALOG to strings.clockStyleAnalog,
            ClockWidgetStyle.DATE_FOCUS to strings.clockStyleDateFocus,
            ClockWidgetStyle.WEATHER_CLOCK to strings.clockStyleWeather,
          ).forEach { (style, label) ->
            FilterChip(
              selected = draft.style == style,
              onClick = {
                draft = draft.copy(style = style)
                onUpdateClock(draft)
              },
              label = { Text(label) },
              modifier = Modifier.testTag("clock_style_${style.name.lowercase()}"),
            )
          }
        }

        HorizontalDivider()

        // Size controls
        Text(strings.resizeItemTitle, style = MaterialTheme.typography.titleMedium)
        SpanStepperRow(
          label = strings.widthColumnsLabel,
          value = draft.colSpan,
          range = 1..maxCols,
          onStep = { nextCols ->
            if (onResizeClock(nextCols, draft.rowSpan)) {
              draft = draft.copy(colSpan = nextCols)
            }
          },
        )
        SpanStepperRow(
          label = strings.heightRowsLabel,
          value = draft.rowSpan,
          range = 1..maxRows,
          onStep = { nextRows ->
            if (onResizeClock(draft.colSpan, nextRows)) {
              draft = draft.copy(rowSpan = nextRows)
            }
          },
        )

        HorizontalDivider()

        // Color picker
        Text(strings.clockColorLabel, style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          colorSwatches.forEach { argb ->
            val selected = draft.colorArgb == argb
            Box(
              modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(Color(argb))
                .border(
                  width = if (selected) 3.dp else 1.dp,
                  color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                  shape = CircleShape,
                )
                .clickable {
                  draft = draft.copy(colorArgb = argb)
                  onUpdateClock(draft)
                },
              contentAlignment = Alignment.Center,
            ) {
              if (selected) {
                Icon(
                  imageVector = Icons.Rounded.Check,
                  contentDescription = null,
                  tint = if (argb == 0xFFFFFFFFL || argb == 0xFFFBBF24L) Color.Black else Color.White,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }

        HorizontalDivider()

        // Font selector
        Text(strings.clockFontLabel, style = MaterialTheme.typography.titleMedium)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          listOf(
            Triple(PresetFont.AUTO, strings.fontAuto, if (strings.isRtl) CairoFontFamily else PlusJakartaFontFamily),
            Triple(PresetFont.CAIRO, "Cairo", CairoFontFamily),
            Triple(PresetFont.TAJAWAL, "Tajawal", TajawalFontFamily),
            Triple(PresetFont.AMIRI, "Amiri", AmiriFontFamily),
            Triple(PresetFont.PLUS_JAKARTA, "Plus Jakarta", PlusJakartaFontFamily),
            Triple(PresetFont.SPACE_GROTESK, "Space Grotesk", SpaceGroteskFontFamily),
            Triple(PresetFont.JETBRAINS_MONO, "JetBrains Mono", JetBrainsMonoFontFamily),
          ).forEach { (preset, label, previewFamily) ->
            FilterChip(
              selected = draft.fontPreset == preset,
              onClick = {
                draft = draft.copy(fontPreset = preset, customFontId = null)
                onUpdateClock(draft)
              },
              label = { Text(label, fontFamily = previewFamily) },
            )
          }

          importedFonts.forEach { customFont ->
            FilterChip(
              selected = draft.fontPreset == PresetFont.CUSTOM_FILE && draft.customFontId == customFont.id,
              onClick = {
                draft = draft.copy(fontPreset = PresetFont.CUSTOM_FILE, customFontId = customFont.id)
                onUpdateClock(draft)
              },
              label = { Text(customFont.displayName) },
            )
          }
        }

        HorizontalDivider()

        // Switches
        ClockToggleRow(
          label = strings.clock24Hour,
          checked = draft.is24Hour,
          onCheckedChange = {
            draft = draft.copy(is24Hour = it)
            onUpdateClock(draft)
          },
        )
        ClockToggleRow(
          label = strings.clockShowSeconds,
          checked = draft.showSeconds,
          onCheckedChange = {
            draft = draft.copy(showSeconds = it)
            onUpdateClock(draft)
          },
        )
        ClockToggleRow(
          label = strings.clockShowDate,
          checked = draft.showDate,
          onCheckedChange = {
            draft = draft.copy(showDate = it)
            onUpdateClock(draft)
          },
        )
        ClockToggleRow(
          label = strings.clockShowCardBg,
          checked = draft.showCardBackground,
          onCheckedChange = {
            draft = draft.copy(showCardBackground = it)
            onUpdateClock(draft)
          },
        )

        if (draft.style == ClockWidgetStyle.WEATHER_CLOCK) {
          HorizontalDivider()
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = draft.weatherCity,
              onValueChange = {
                draft = draft.copy(weatherCity = it)
                onUpdateClock(draft)
              },
              label = { Text(strings.weatherCityHint) },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = draft.weatherTemp,
              onValueChange = {
                draft = draft.copy(weatherTemp = it)
                onUpdateClock(draft)
              },
              label = { Text(strings.weatherTempHint) },
              singleLine = true,
              modifier = Modifier.weight(0.75f),
            )
          }
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WeatherCondition.entries.forEach { cond ->
              FilterChip(
                selected = draft.weatherCondition == cond,
                onClick = {
                  draft = draft.copy(weatherCondition = cond)
                  onUpdateClock(draft)
                },
                label = {
                  Icon(iconForWeather(cond), contentDescription = cond.name, modifier = Modifier.size(18.dp))
                },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun SpanStepperRow(
  label: String,
  value: Int,
  range: IntRange,
  onStep: (Int) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(label, style = MaterialTheme.typography.bodyLarge)
    Row(verticalAlignment = Alignment.CenterVertically) {
      IconButton(
        onClick = { if (value > range.first) onStep(value - 1) },
        enabled = value > range.first,
      ) {
        Icon(Icons.Rounded.Remove, contentDescription = null)
      }
      Text(
        text = "$value",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 8.dp),
      )
      IconButton(
        onClick = { if (value < range.last) onStep(value + 1) },
        enabled = value < range.last,
      ) {
        Icon(Icons.Rounded.Add, contentDescription = null)
      }
    }
  }
}

@Composable
private fun ClockToggleRow(
  label: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable { onCheckedChange(!checked) }
      .padding(vertical = 2.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(label, style = MaterialTheme.typography.bodyLarge)
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}
