package com.barkosku.app.screen

import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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
fun LoginScreen(
    viewModel: SignupViewModel = viewModel(),
    onLoginSuccess: () -> Unit,
    onNavigateToSignup: () -> Unit = {}
) {
    BarkoskuTheme {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                AuthTopAppBar(
                    currentScreenTitle = BarkoskuScreen.Login.title,
                    authTopAppBarType = AuthTopAppBarType.Logo
                )
            },
        ) { innerPadding ->
            val scrollState = rememberScrollState()
            val uiState by viewModel.uiState.collectAsState()
            val context = LocalContext.current

            var email by remember { mutableStateOf("") }
            var password by remember { mutableStateOf("") }
            val passwordFocusRequester = remember { FocusRequester() }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(innerPadding)
                    .padding(horizontal = dimensionResource(R.dimen.padding_medium))
                    .padding(top = 20.dp)
            ) {
                Text(
                    text = "Masuk ke Akun",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier
                        .padding(bottom = 20.dp)
                )
                Column(
                    modifier = Modifier
                        .padding(bottom = 28.dp)
                ) {
                    SignupInputField(
                        "Email", "Masukkan email aktif", email,
                        keyboardType = KeyboardType.Email,
                        onNext = { passwordFocusRequester.requestFocus() },
                        onValueChange = {
                            email = it
                            viewModel.onEmailChange(it)
                        }
                    )
                    SignupInputField(
                        "Kata Sandi", "Masukkan kata sandi", password,
                        isPassword = true,
                        imeAction = ImeAction.Done,
                        modifier = Modifier.focusRequester(passwordFocusRequester),
                        onValueChange = {
                            password = it
                            viewModel.onPasswordChange(it)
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
                        onClick = { viewModel.login(onSuccess = onLoginSuccess) },
                        enabled = !uiState.isLoading && email.isNotBlank() && password.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = BluePrimary),
                        shape = shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp)
                    ) {
                        Text(if (uiState.isLoading) "Memproses..." else "Masuk")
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
                    OutlinedButton(
                        onClick = { viewModel.signInWithGoogle(context, onSuccess = onLoginSuccess) },
                        enabled = !uiState.isLoading,
                        shape = shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                    ) {
                        Row {
                            Image(
                                painter = painterResource(R.drawable.google),
                                contentDescription = null,
                                modifier = Modifier
                                    .padding(end = 10.dp)
                                    .size(18.dp)
                            )
                            Text("Masuk dengan Google")
                        }
                    }
                }
                Text(
                    text = buildAnnotatedString {
                        append("Belum punya akun? ")
                        withStyle(SpanStyle(color = BluePrimary, fontWeight = FontWeight.SemiBold)) {
                            append("Daftar")
                        }
                    },
                    style = MaterialTheme.typography.displaySmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateToSignup() }
                        .padding(bottom = 24.dp)
                )
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Preview(showBackground = true, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
fun LoginScreenPreview() {
    BarkoskuTheme {
        LoginScreen(onLoginSuccess = {}, onNavigateToSignup = {})
    }
}
