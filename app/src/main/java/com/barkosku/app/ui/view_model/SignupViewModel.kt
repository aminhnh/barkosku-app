package com.barkosku.app.ui.view_model

import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.barkosku.app.BuildConfig
import com.barkosku.app.data.INVALID_EMAIL_MESSAGE
import com.barkosku.app.data.INVALID_PHONE_MESSAGE
import com.barkosku.app.data.SignupUiState
import com.barkosku.app.data.genderToDbValue
import com.barkosku.app.data.isValidEmail
import com.barkosku.app.data.isValidIndonesiaE164
import com.barkosku.app.data.millisToIsoDate
import com.barkosku.app.data.supabase
import com.barkosku.app.data.toE164
import com.barkosku.app.model.ProfileSellerActivation
import com.barkosku.app.model.Region
import com.barkosku.app.model.SellerProfile
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.exception.AuthErrorCode
import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.auth.exception.AuthWeakPasswordException
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.providers.builtin.IDToken
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.security.MessageDigest
import java.util.UUID

class SignupViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(SignupUiState())
    val uiState: StateFlow<SignupUiState> = _uiState.asStateFlow()

    fun onFullNameChange(value: String) {
        _uiState.value = _uiState.value.copy(fullName = value)
    }

    fun onGenderChange(value: String) {
        _uiState.value = _uiState.value.copy(gender = genderToDbValue(value))
    }

    fun onDateOfBirthChange(value: Long?) {
        _uiState.value = _uiState.value.copy(dateOfBirthMillis = value)
    }

    fun onEmailChange(value: String) {
        _uiState.value = _uiState.value.copy(email = value, emailError = null)
    }

    fun onPasswordChange(value: String) {
        _uiState.value = _uiState.value.copy(password = value, passwordError = null)
    }

    fun onPhoneNumberChange(value: String) {
        _uiState.value = _uiState.value.copy(phoneNumber = value, phoneError = null)
    }

    fun onShopNameChange(value: String) {
        _uiState.value = _uiState.value.copy(shopName = value)
    }

    fun onAddressTextChange(value: String) {
        _uiState.value = _uiState.value.copy(addressText = value)
    }

    fun onKelurahanDesaChange(value: Region?) {
        _uiState.value = _uiState.value.copy(kelurahanDesa = value)
    }

    fun onLocationPicked(
        addressText: String,
        latitude: Double,
        longitude: Double,
        provinsi: Region?,
        kabupatenKota: Region?,
        kecamatan: Region?,
        kelurahanDesa: Region?,
    ) {
        _uiState.value = _uiState.value.copy(
            addressText = addressText,
            latitude = latitude,
            longitude = longitude,
            provinsi = provinsi,
            kabupatenKota = kabupatenKota,
            kecamatan = kecamatan,
            kelurahanDesa = kelurahanDesa,
        )
    }

    fun signUp(onSuccess: () -> Unit) {
        val state = _uiState.value
        val trimmedEmail = state.email.trim()
        val phoneE164 = toE164(state.phoneNumber)
        val emailError = INVALID_EMAIL_MESSAGE.takeIf { !isValidEmail(trimmedEmail) }
        val phoneError = INVALID_PHONE_MESSAGE.takeIf { !isValidIndonesiaE164(phoneE164) }
        if (emailError != null || phoneError != null) {
            _uiState.value = state.copy(emailError = emailError, phoneError = phoneError)
            return
        }
        _uiState.value = state.copy(
            isLoading = true,
            errorMessage = null,
            emailError = null,
            passwordError = null,
            phoneError = null,
        )
        viewModelScope.launch {
            try {
                supabase.auth.signUpWith(Email) {
                    email = trimmedEmail
                    password = state.password
                    data = buildJsonObject {
                        put("full_name", state.fullName)
                        state.gender?.let { put("gender", it) }
                        state.dateOfBirthMillis?.let { put("date_of_birth", millisToIsoDate(it)) }
                        phoneE164?.let { put("phone_number", it) }
                    }
                }
                supabase.auth.currentUserOrNull()?.id
                    ?: throw IllegalStateException(
                        "Akun berhasil dibuat, tetapi email belum dikonfirmasi. " +
                            "Silakan cek email Anda untuk memverifikasi akun sebelum masuk."
                    )

                _uiState.value = _uiState.value.copy(isLoading = false)
                onSuccess()
            } catch (e: Exception) {
                Log.e("SignUp", "signUp failed", e)
                val fieldError = e.toSignupFieldError()
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = fieldError.generalError,
                    emailError = fieldError.emailError,
                    passwordError = fieldError.passwordError,
                )
            }
        }
    }

    fun login(onSuccess: () -> Unit) {
        val state = _uiState.value
        _uiState.value = state.copy(isLoading = true, errorMessage = null)
        viewModelScope.launch {
            try {
                supabase.auth.signInWith(Email) {
                    email = state.email.trim()
                    password = state.password
                }
                _uiState.value = _uiState.value.copy(isLoading = false)
                onSuccess()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = e.toLoginErrorMessage()
                )
            }
        }
    }

    fun signInWithGoogle(context: Context, onSuccess: () -> Unit) {
        _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
        viewModelScope.launch {
            try {
                val rawNonce = UUID.randomUUID().toString()
                val hashedNonce = MessageDigest.getInstance("SHA-256")
                    .digest(rawNonce.toByteArray())
                    .joinToString("") { "%02x".format(it) }

                val googleIdOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(BuildConfig.GOOGLE_WEB_CLIENT_ID)
                    .setNonce(hashedNonce)
                    .build()

                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()

                val credential = CredentialManager.create(context)
                    .getCredential(context, request)
                    .credential

                if (credential !is CustomCredential ||
                    credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {
                    throw IllegalStateException("Kredensial Google tidak dikenali")
                }

                val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken

                supabase.auth.signInWith(IDToken) {
                    idToken = googleIdToken
                    provider = Google
                    nonce = rawNonce
                }

                _uiState.value = _uiState.value.copy(isLoading = false)
                onSuccess()
            } catch (e: GetCredentialCancellationException) {
                _uiState.value = _uiState.value.copy(isLoading = false)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = e.toGoogleSignInErrorMessage()
                )
            }
        }
    }

    private fun Exception.toGoogleSignInErrorMessage(): String = when {
        this is AuthRestException -> errorDescription

        else -> "Gagal masuk dengan Google. Silakan coba lagi nanti atau hubungi developer jika masalah berlanjut."
    }

    private fun Exception.toLoginErrorMessage(): String = when {
        this is AuthRestException && errorCode == AuthErrorCode.InvalidCredentials ->
            "Email atau kata sandi salah."

        this is AuthRestException && errorCode == AuthErrorCode.AnonymousProviderDisabled ->
            "Email dan kata sandi wajib diisi."

        this is AuthRestException -> errorDescription

        else -> "Gagal masuk"
    }

    private data class SignupFieldError(
        val emailError: String? = null,
        val passwordError: String? = null,
        val generalError: String? = null,
    )

    private fun Exception.toSignupFieldError(): SignupFieldError = when {
        this is AuthWeakPasswordException ->
            SignupFieldError(passwordError = "Password terlalu lemah. Gunakan kombinasi huruf, angka, dan simbol.")

        this is AuthRestException &&
            errorCode in setOf(AuthErrorCode.UserAlreadyExists, AuthErrorCode.EmailExists) ->
            SignupFieldError(emailError = "Email sudah terdaftar. Silakan masuk atau gunakan email lain.")

        this is AuthRestException && errorCode == AuthErrorCode.AnonymousProviderDisabled ->
            SignupFieldError(generalError = "Email dan kata sandi wajib diisi.")

        this is AuthRestException -> SignupFieldError(generalError = errorDescription)

        this is IllegalStateException ->
            SignupFieldError(generalError = message ?: "Pendaftaran gagal")

        this is HttpRequestException ->
            SignupFieldError(generalError = "Tidak dapat terhubung ke server. Periksa koneksi internet kamu.")

        this is RestException ->
            SignupFieldError(generalError = "Pendaftaran gagal karena masalah di server. Silakan coba lagi nanti.")

        else -> SignupFieldError(generalError = "Pendaftaran gagal")
    }

    fun completeSellerSignup(onSuccess: () -> Unit) {
        val state = _uiState.value
        _uiState.value = state.copy(isLoading = true, errorMessage = null)
        viewModelScope.launch {
            try {
                val userId = supabase.auth.currentUserOrNull()?.id
                    ?: throw IllegalStateException("Tidak ada sesi aktif")

                supabase.from("seller_profiles").upsert(
                    SellerProfile(
                        id = userId,
                        shopName = state.shopName,
                        addressText = state.addressText.ifBlank { null },
                        kelurahanDesaId = state.kelurahanDesa?.id,
                        latitude = state.latitude,
                        longitude = state.longitude,
                    )
                )

                supabase.from("profiles").update(
                    ProfileSellerActivation(
                        isSeller = true,
                    )
                ) {
                    filter { eq("id", userId) }
                }

                _uiState.value = _uiState.value.copy(isLoading = false)
                onSuccess()
            } catch (e: Exception) {
                Log.e("SellerSignup", "completeSellerSignup failed", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = e.toSellerSignupErrorMessage()
                )
            }
        }
    }

    private fun Exception.toSellerSignupErrorMessage(): String = when {
        this is IllegalStateException -> message ?: "Gagal membuat profil penjual"

        this is RestException -> "Gagal membuat profil penjual. Silakan coba lagi."

        else -> "Gagal membuat profil penjual"
    }
}
