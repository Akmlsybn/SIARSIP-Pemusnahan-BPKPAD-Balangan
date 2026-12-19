package com.bpkpad.siarsip.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bpkpad.siarsip.ui.theme.BorderGray
import com.bpkpad.siarsip.ui.theme.CardWhite
import com.bpkpad.siarsip.ui.theme.GreenPrimary
import com.bpkpad.siarsip.ui.theme.TextHead
import com.bpkpad.siarsip.ui.theme.TextHint
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Reusable read-only date field that opens a Material 3 DatePickerDialog when tapped.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PemusnahanDatePickerField(
    value: String,
    onDateSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    floatingLabel: String? = null,
    topLabel: String? = null,
    placeholder: String = "Pilih tanggal",
    datePattern: String = "d MMMM yyyy",
    locale: Locale = Locale.forLanguageTag("id-ID"),
    cornerRadius: Dp = 8.dp,
    minDate: LocalDate? = null,
    maxDate: LocalDate? = LocalDate.now()
) {
    var showPicker by remember { mutableStateOf(false) }

    val formatter = remember(datePattern, locale) {
        DateTimeFormatter.ofPattern(datePattern, locale)
    }

    val initialMillis = remember(value, formatter, minDate, maxDate) {
        val rawDate = if (value.isBlank()) {
            LocalDate.now()
        } else {
            try {
                LocalDate.parse(value.trim(), formatter)
            } catch (_: Exception) {
                LocalDate.now()
            }
        }
        val clampedDate = when {
            minDate != null && rawDate.isBefore(minDate) -> minDate
            maxDate != null && rawDate.isAfter(maxDate) -> maxDate
            else -> rawDate
        }
        clampedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }

    Column(modifier = modifier) {
        if (topLabel != null) {
            Text(
                text = topLabel,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = TextHint,
                letterSpacing = 0.7.sp
            )
            Spacer(Modifier.height(4.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showPicker = true }
        ) {
            OutlinedTextField(
                value = value,
                onValueChange = {},
                readOnly = true,
                enabled = false,
                singleLine = true,
                label = floatingLabel?.let { { Text(it) } },
                placeholder = { Text(placeholder, fontSize = 12.sp, color = TextHint) },
                trailingIcon = {
                    Icon(
                        imageVector = Icons.Filled.CalendarToday,
                        contentDescription = "Pilih tanggal",
                        tint = GreenPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                },
                shape = RoundedCornerShape(cornerRadius),
                colors = OutlinedTextFieldDefaults.colors(
                    disabledTextColor = TextHead,
                    disabledBorderColor = BorderGray,
                    disabledLabelColor = TextHint,
                    disabledPlaceholderColor = TextHint,
                    disabledTrailingIconColor = GreenPrimary,
                    disabledContainerColor = CardWhite
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (showPicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    val date = Instant.ofEpochMilli(utcTimeMillis)
                        .atZone(ZoneOffset.UTC)
                        .toLocalDate()
                    val afterMin = minDate == null || !date.isBefore(minDate)
                    val beforeMax = maxDate == null || !date.isAfter(maxDate)
                    return afterMin && beforeMax
                }

                override fun isSelectableYear(year: Int): Boolean {
                    val afterMinYear = minDate == null || year >= minDate.year
                    val beforeMaxYear = maxDate == null || year <= maxDate.year
                    return afterMinYear && beforeMaxYear
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            colors = DatePickerDefaults.colors(containerColor = CardWhite),
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val pickedDate = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                            onDateSelected(pickedDate.format(formatter))
                        }
                        showPicker = false
                    }
                ) {
                    Text("Pilih", color = GreenPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text("Batal", color = TextHint)
                }
            }
        ) {
            DatePicker(
                state = datePickerState,
                colors = DatePickerDefaults.colors(
                    containerColor = CardWhite,
                    selectedDayContainerColor = GreenPrimary,
                    selectedDayContentColor = Color.White,
                    todayDateBorderColor = GreenPrimary,
                    todayContentColor = GreenPrimary
                )
            )
        }
    }
}
