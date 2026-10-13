package com.barkosku.app.screen

import android.content.res.Configuration
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DisplayMode
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.password
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.barkosku.app.model.Region
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SignupInputField(
    labelText: String,
    inputText: String,
    value: String,
    isPassword: Boolean = false,
    enabled: Boolean = true,
    errorText: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    imeAction: ImeAction = ImeAction.Next,
    modifier: Modifier = Modifier,
    onNext: (() -> Unit)? = null,
    onValueChange: (String) -> Unit
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    Text(
        text = labelText,
        style = MaterialTheme.typography.bodySmall,
    )
    OutlinedTextField(
        value = value,
        placeholder = {
            Text(
                text = inputText,
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        onValueChange = { onValueChange(if (keyboardType == KeyboardType.Phone) it.filter(Char::isDigit) else it) },
        enabled = enabled,
        isError = errorText != null,
        supportingText = errorText?.let { { Text(text = it) } },
        singleLine = true,
        visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(
            capitalization = capitalization,
            keyboardType = if (isPassword) KeyboardType.Password else keyboardType,
            imeAction = imeAction
        ),
        keyboardActions = KeyboardActions(
            onNext = { onNext?.invoke() ?: focusManager.moveFocus(FocusDirection.Down) },
            onDone = {
                keyboardController?.hide()
                focusManager.clearFocus()
            }
        ),
        shape = shapes.medium,
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp)
            .semantics {
                contentDescription = labelText
                if (isPassword) password()
            }
    )
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
fun DropdownInput2() {
    Column() {
        DropdownInput("Nama", "Isi nama mu")
    }
}

@Composable
fun DropdownInput(
    label: String,
    placeholder: String,
    initialValue: String = "",
    onValueChange: (String) -> Unit = {}
) {
    var isExpanded by remember { mutableStateOf(false) }
    var gender by remember { mutableStateOf(initialValue) }

    Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
    )
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        ExposedDropdownMenuBox(
            expanded = isExpanded,
            onExpandedChange = { isExpanded = it }
        ) {
            OutlinedTextField(
                value = gender,
                placeholder = {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                },
                trailingIcon = {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = isExpanded)
                },
                onValueChange = { },
                readOnly = true,
                shape = shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor()
                    .padding(bottom = 16.dp)
            )
            ExposedDropdownMenu(
                expanded = isExpanded,
                onDismissRequest = { isExpanded = false }
            ) {
                DropdownMenuItem(
                    text = {
                        Text(text = "Laki-laki" )
                    },
                    onClick = {
                        gender = "Laki-laki"
                        onValueChange(gender)
                        isExpanded = false
                    }
                )
                DropdownMenuItem(
                    text = {
                        Text(text = "Perempuan" )
                    },
                    onClick = {
                        gender = "Perempuan"
                        onValueChange(gender)
                        isExpanded = false
                    }
                )
                DropdownMenuItem(
                    text = {
                        Text(text = "Lainnya" )
                    },
                    onClick = {
                        gender = "Lainnya"
                        onValueChange(gender)
                        isExpanded = false
                    }
                )
            }

        }
    }
}

@Composable
fun RegionDropdownInput(
    label: String,
    placeholder: String,
    options: List<Region>,
    selected: Region?,
    enabled: Boolean = true,
    onSelect: (Region) -> Unit
) {
    var isExpanded by remember { mutableStateOf(false) }

    Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
    )
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        ExposedDropdownMenuBox(
            expanded = isExpanded && enabled,
            onExpandedChange = { if (enabled) isExpanded = it }
        ) {
            OutlinedTextField(
                value = selected?.name ?: "",
                enabled = enabled,
                placeholder = {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                },
                trailingIcon = {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = isExpanded && enabled)
                },
                onValueChange = { },
                readOnly = true,
                shape = shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor()
                    .padding(bottom = 16.dp)
            )
            ExposedDropdownMenu(
                expanded = isExpanded && enabled,
                onDismissRequest = { isExpanded = false }
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(text = option.name) },
                        onClick = {
                            onSelect(option)
                            isExpanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun DatePickerInputField(
    labelText: String,
    initialDateMillis: Long? = null,
    onValueChange: (Long?) -> Unit = {}
){
    var selectedDate by remember { mutableStateOf(initialDateMillis) }
    var showModal by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    Text(
        text = labelText,
        style = MaterialTheme.typography.bodySmall,
    )
    OutlinedTextField(
        value = selectedDate?.let { convertMillisToDate(it) } ?: "",
        placeholder = {
            Text(
                text = "DD/MM/YYYY",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        trailingIcon = {
            Icon(Icons.Default.DateRange, contentDescription = "Select date")
        },
        onValueChange = { },
        readOnly = true,
        singleLine = true,
        shape = shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(selectedDate) {
                awaitEachGesture {
                    awaitFirstDown(pass = PointerEventPass.Initial)
                    val upEvent = waitForUpOrCancellation(pass = PointerEventPass.Initial)
                    if (upEvent != null) {
                        showModal = true
                    }
                }
            }
            .padding(bottom = 16.dp)
    )

    if (showModal) {
        DatePickerModal(
            onDateSelected = {
                selectedDate = it
                onValueChange(it)
            },
            onDismiss = {
                showModal = false
                keyboardController?.hide()
                focusManager.clearFocus()
            }
        )
    }
}

private fun convertMillisToDate(millis: Long): String {
    val formatter = SimpleDateFormat("dd/MM/yyyy", Locale("id", "ID"))
    return formatter.format(Date(millis))
}

@Composable
private fun DatePickerModal(
    onDateSelected: (Long?) -> Unit,
    onDismiss: () -> Unit
) {
    val datePickerState = rememberDatePickerState(
        initialDisplayMode = DisplayMode.Input
    )
    val keyboardController = LocalSoftwareKeyboardController.current
    DatePickerDialog(
        onDismissRequest = {
            keyboardController?.hide()
            onDismiss()
        },
        confirmButton = {
            TextButton(onClick = {
                keyboardController?.hide()
                onDateSelected(datePickerState.selectedDateMillis)
                onDismiss()
            }) {
                Text("OK")
            }
        }
    ) {
        DatePicker(state = datePickerState)
    }
}
