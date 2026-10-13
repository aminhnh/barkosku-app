package com.barkosku.app.screen

import android.content.res.Configuration
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.barkosku.app.R
import com.barkosku.app.ui.theme.BarkoskuTheme
import com.barkosku.app.ui.theme.BluePrimary
import com.barkosku.app.ui.view_model.SignupViewModel

@Composable
fun AccountSignup(
    viewModel: SignupViewModel = viewModel(),
    onNextButtonClick: () -> Unit,
    onNavigateToLogin: () -> Unit = {}
) {
    BarkoskuTheme {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                AuthTopAppBar(
                    currentScreenTitle = BarkoskuScreen.AccountSignup.title,
                    authTopAppBarType = AuthTopAppBarType.Logo
                )
            },
        ) { innerPadding ->
            val scrollState = rememberScrollState()
            val uiState by viewModel.uiState.collectAsState()
            val context = LocalContext.current

            var name by remember { mutableStateOf("") }
            var email by remember { mutableStateOf("") }
            var password by remember { mutableStateOf("") }
            var phoneNumber by remember { mutableStateOf("") }
            val emailFocusRequester = remember { FocusRequester() }
            val passwordFocusRequester = remember { FocusRequester() }
            val phoneFocusRequester = remember { FocusRequester() }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .verticalScroll(scrollState)
                    .padding(innerPadding)
                    .padding(horizontal = dimensionResource(R.dimen.padding_medium))
                    .padding(top = 20.dp)
            ) {
                Text(
                    text = "Daftar Akun Baru",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier
                        .padding(bottom = 20.dp)
                )
                Column(
                    modifier = Modifier
                        .padding(bottom = 28.dp)
                ) {
                    SignupInputField(
                        "Nama", "Tulis nama lengkapmu", name,
                        capitalization = KeyboardCapitalization.Words,
                        onNext = { emailFocusRequester.requestFocus() },
                        onValueChange = {
                            name = it
                            viewModel.onFullNameChange(it)
                        }
                    )
                    DropdownInput(
                        "Jenis Kelamin", "Pilih jenis kelamin",
                        onValueChange = { viewModel.onGenderChange(it) }
                    )
                    DatePickerInputField(
                        "Tanggal Lahir",
                        onValueChange = { viewModel.onDateOfBirthChange(it) }
                    )
                    SignupInputField(
                        "Email", "Masukkan email aktif", email,
                        keyboardType = KeyboardType.Email,
                        errorText = uiState.emailError,
                        modifier = Modifier.focusRequester(emailFocusRequester),
                        onNext = { passwordFocusRequester.requestFocus() },
                        onValueChange = {
                            email = it
                            viewModel.onEmailChange(it)
                        }
                    )
                    SignupInputField(
                        "Kata Sandi", "Buat kata sandi (min. 6 karakter)", password,
                        isPassword = true,
                        errorText = uiState.passwordError,
                        modifier = Modifier.focusRequester(passwordFocusRequester),
                        onNext = { phoneFocusRequester.requestFocus() },
                        onValueChange = {
                            password = it
                            viewModel.onPasswordChange(it)
                        }
                    )
                    SignupInputField(
                        "Nomor Handphone", "Masukkan nomor handphone", phoneNumber,
                        keyboardType = KeyboardType.Phone,
                        errorText = uiState.phoneError,
                        imeAction = ImeAction.Done,
                        modifier = Modifier.focusRequester(phoneFocusRequester),
                        onValueChange = {
                            phoneNumber = it
                            viewModel.onPhoneNumberChange(it)
                        }
                    )
                }
                Column(
                    modifier = Modifier
                        .padding(bottom = 20.dp)
                ) {
                    if (uiState.errorMessage != null) {
                        Text(
                            text = uiState.errorMessage!!,
                            color = Color.Red,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                    Button(
                        onClick = { viewModel.signUp(onSuccess = onNextButtonClick) },
                        enabled = !uiState.isLoading &&
                            name.isNotBlank() &&
                            email.isNotBlank() &&
                            password.isNotBlank() &&
                            phoneNumber.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = BluePrimary),
                        shape = shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp)
                    ) {
                        Text(if (uiState.isLoading) "Memproses..." else "Daftar")
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp)
                    ) {
                        HorizontolLine(Modifier.weight(1f))
                        Text(
                            text = "atau",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier
                                .padding(horizontal = 8.dp)
                        )
                        HorizontolLine(Modifier.weight(1f))
                    }
                    OutlinedButton (
                        onClick = { viewModel.signInWithGoogle(context, onSuccess = onNextButtonClick) },
                        enabled = !uiState.isLoading,
                        shape = shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                    ) {
                        Row() {
                            Image(
                                painter = painterResource(R.drawable.google),
                                contentDescription = null,
                                modifier = Modifier
                                    .padding(end = 10.dp)
                                    .size(18.dp)
                            )
                            Text("Daftar dengan Google")
                        }
                    }
                }
                Text(
                    text = buildAnnotatedString {
                        append("Sudah punya akun sebelumnya? ")
                        withStyle(SpanStyle(color = BluePrimary, fontWeight = FontWeight.SemiBold)) {
                            append("Log In")
                        }
                    },
                    style = MaterialTheme.typography.displaySmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateToLogin() }
                        .padding(bottom = 24.dp)
                )
            }
        }
    }
}

@Composable
fun HorizontolLine(modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .height(1.dp)
    ) {
        drawLine(
            color = Color.Black,
            start = Offset(0f, 0f),
            end = Offset(size.width, 0f),
            strokeWidth = 1.dp.toPx()
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Preview(showBackground = true, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
fun AccountSignupPreview() {
    BarkoskuTheme {
        AccountSignup(onNextButtonClick = {})
    }
}
