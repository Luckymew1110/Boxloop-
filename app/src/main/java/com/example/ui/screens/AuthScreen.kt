package com.example.ui.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.ui.theme.*
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FacebookAuthProvider
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@SuppressLint("DiscouragedApi")
private fun resolveStringResource(context: Context, name: String): String? = try {
    val resId = context.resources.getIdentifier(name, "string", context.packageName)
    if (resId == 0) null else context.getString(resId).trim().takeIf { it.isNotEmpty() }
} catch (_: Exception) {
    null
}

private fun resolveDefaultWebClientId(context: Context): String? =
    resolveStringResource(context, "default_web_client_id")

private fun resolveFacebookConfig(context: Context): Pair<String, String>? {
    val appId = resolveStringResource(context, "facebook_app_id") ?: return null
    val clientToken = resolveStringResource(context, "facebook_client_token") ?: return null
    return appId to clientToken
}

private fun safeFirebaseAuth() = try {
    Firebase.auth
} catch (_: Exception) {
    null
}

fun detectAuthProvider(user: FirebaseUser?): String {
    val ids = user?.providerData?.map { it.providerId }.orEmpty()
    return when {
        ids.any { it.contains("phone", ignoreCase = true) } -> "phone"
        ids.any { it.contains("facebook", ignoreCase = true) } -> "facebook"
        else -> "google"
    }
}

/**
 * Reliable interactive Google Sign-In using Credential Manager's GetSignInWithGoogleOption
 * (no GetGoogleIdOption One Tap).
 */
fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onAuthCancelled: () -> Unit
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch Google Sign-In without an Activity context.")
        return
    }
    val clientId = resolveDefaultWebClientId(context) ?: run {
        onAuthError("Google Sign-In is not configured for this build (missing google-services.json).")
        return
    }
    val auth = safeFirebaseAuth() ?: run {
        onAuthError("Firebase is unavailable in this build. Tap Continue as Guest to enter.")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type returned.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In cancelled: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(
                e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Google Sign-In failed. Check SHA-1 in Firebase Console or use Continue as Guest."
            )
        }
    }
}

/**
 * Clean Firebase Auth integration placeholder for Facebook Login.
 * Once the Facebook Android SDK, App ID, and Client Token are added to strings.xml/Manifest,
 * pass the real Facebook AccessToken string into this function to sign in with Firebase.
 */
fun signInWithFacebookAccessToken(
    accessToken: String,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit
) {
    val auth = safeFirebaseAuth() ?: run {
        onAuthError("Firebase is unavailable in this build.")
        return
    }
    val credential = FacebookAuthProvider.getCredential(accessToken)
    scope.launch {
        try {
            auth.signInWithCredential(credential).await()
            onAuthSuccess()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Facebook Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Facebook Sign-In failed.")
        }
    }
}

fun onFacebookSignInClicked(
    context: Context,
    onAuthError: (String) -> Unit
) {
    val fbConfig = resolveFacebookConfig(context)
    if (fbConfig == null) {
        onAuthError("Facebook Login is ready for setup: add facebook_app_id & facebook_client_token to strings.xml and enable Facebook in Firebase Console.")
        return
    }
    onAuthError("Facebook App ID detected. Connect Facebook LoginManager SDK callback to signInWithFacebookAccessToken().")
}

private enum class AuthFlowMode {
    MAIN,
    PHONE_INPUT,
    OTP_VERIFY
}

private val COUNTRY_CODES = listOf(
    "+91" to "🇮🇳",
    "+1" to "🇺🇸",
    "+44" to "🇬🇧",
    "+971" to "🇦🇪",
    "+65" to "🇸🇬",
    "+62" to "🇮🇩",
    "+92" to "🇵🇰",
    "+880" to "🇧🇩"
)

@Composable
fun BoxloopAuthScreen(
    onAuthSuccess: () -> Unit,
    onContinueAsGuest: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var flowMode by remember { mutableStateOf(AuthFlowMode.MAIN) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    // Phone Auth state
    var selectedCountryCode by remember { mutableStateOf("+91") }
    var phoneDigits by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var resendSeconds by remember { mutableIntStateOf(0) }

    LaunchedEffect(resendSeconds) {
        if (resendSeconds > 0) {
            delay(1000L)
            resendSeconds -= 1
        }
    }

    val signInWithPhoneCredential: (PhoneAuthCredential) -> Unit = { credential ->
        val auth = safeFirebaseAuth()
        if (auth == null) {
            isLoading = false
            errorMessage = "Firebase is unavailable in this build. Use Continue as Guest."
        } else {
            scope.launch {
                try {
                    auth.signInWithCredential(credential).await()
                    isLoading = false
                    onAuthSuccess()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    isLoading = false
                    Log.e("Auth", "Phone credential sign-in failed", e)
                    errorMessage = e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Invalid OTP code. Please check and try again."
                }
            }
        }
    }

    val sendPhoneOtp: (Boolean) -> Unit = { isResend ->
        val cleanDigits = phoneDigits.filter { it.isDigit() }
        if (cleanDigits.length < 7 || cleanDigits.length > 15) {
            errorMessage = "Enter a valid mobile number."
        } else {
            val activity = context.findActivity()
            val auth = safeFirebaseAuth()
            if (activity == null || auth == null) {
                errorMessage = "Phone OTP is unavailable right now. Check Firebase config or continue as Guest."
            } else {
                val e164Phone = "$selectedCountryCode$cleanDigits"
                errorMessage = null
                infoMessage = null
                isLoading = true

                val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                    override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                        infoMessage = "Phone verified automatically!"
                        signInWithPhoneCredential(credential)
                    }

                    override fun onVerificationFailed(e: FirebaseException) {
                        isLoading = false
                        Log.e("Auth", "Phone OTP verification failed", e)
                        errorMessage = e.localizedMessage?.takeIf { it.isNotBlank() }
                            ?: "Could not send OTP. Ensure Phone Auth & SHA-1 are enabled in Firebase Console."
                    }

                    override fun onCodeSent(
                        verId: String,
                        token: PhoneAuthProvider.ForceResendingToken
                    ) {
                        isLoading = false
                        verificationId = verId
                        resendToken = token
                        resendSeconds = 60
                        infoMessage = "6-digit OTP sent to $e164Phone"
                        flowMode = AuthFlowMode.OTP_VERIFY
                    }
                }

                try {
                    val optionsBuilder = PhoneAuthOptions.newBuilder(auth)
                        .setPhoneNumber(e164Phone)
                        .setTimeout(60L, TimeUnit.SECONDS)
                        .setActivity(activity)
                        .setCallbacks(callbacks)
                    if (isResend && resendToken != null) {
                        optionsBuilder.setForceResendingToken(resendToken!!)
                    }
                    PhoneAuthProvider.verifyPhoneNumber(optionsBuilder.build())
                } catch (e: Exception) {
                    isLoading = false
                    Log.e("Auth", "verifyPhoneNumber threw", e)
                    errorMessage = e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Unable to start Phone OTP flow."
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF1F0942), Color(0xFF0A0316), PitchBlack)
                )
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .imePadding()
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .clip(RoundedCornerShape(30.dp))
                    .background(Color(0xFF130C35))
                    .border(2.dp, GoldShimmerBrush, RoundedCornerShape(30.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.boxloop_mascot),
                    contentDescription = "Boxloop Mascot",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.AutoAwesome, null, tint = BrightGold, modifier = Modifier.size(16.dp))
                    Text(
                        text = "BOXLOOP",
                        color = BrightGold,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp,
                        letterSpacing = 3.sp
                    )
                }
                Text(
                    text = when (flowMode) {
                        AuthFlowMode.MAIN -> "Enter the Live Voice Loop"
                        AuthFlowMode.PHONE_INPUT -> "Sign in with Phone"
                        AuthFlowMode.OTP_VERIFY -> "Verify 6-Digit OTP"
                    },
                    color = Color.White,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = when (flowMode) {
                        AuthFlowMode.MAIN -> "Real users, live 10-seat voice rooms, gifts, rankings & mini-games."
                        AuthFlowMode.PHONE_INPUT -> "Enter your mobile number to receive a 6-digit verification code."
                        AuthFlowMode.OTP_VERIFY -> "Enter the code sent to $selectedCountryCode ${phoneDigits.filter { it.isDigit() }}."
                    },
                    color = TextSecondary,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    textAlign = TextAlign.Center
                )
            }

            errorMessage?.let { msg ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(DangerRed.copy(alpha = 0.16f))
                        .border(1.dp, DangerRed.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = msg,
                        color = Color(0xFFFCA5A5),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            infoMessage?.let { msg ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(LiveEmerald.copy(alpha = 0.14f))
                        .border(1.dp, LiveEmerald.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = msg,
                        color = LiveEmerald,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            when (flowMode) {
                AuthFlowMode.MAIN -> {
                    // 1) Phone Number + OTP Login
                    Button(
                        onClick = {
                            errorMessage = null
                            infoMessage = null
                            flowMode = AuthFlowMode.PHONE_INPUT
                        },
                        enabled = !isLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                        contentPadding = PaddingValues(0.dp),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("phone_sign_in_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(50))
                                .background(PurpleGoldBrush)
                                .border(1.dp, BrightGold.copy(alpha = 0.65f), RoundedCornerShape(50)),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Filled.Phone, null, tint = Color.White, modifier = Modifier.size(19.dp))
                                Text(
                                    text = "Continue with Phone OTP",
                                    color = Color.White,
                                    fontFamily = DisplayFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                        }
                    }

                    // 2) Google Sign-In (GetSignInWithGoogleOption only)
                    OutlinedButton(
                        onClick = {
                            errorMessage = null
                            infoMessage = null
                            isLoading = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                scope = scope,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMessage = msg
                                },
                                onAuthCancelled = {
                                    isLoading = false
                                }
                            )
                        },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, GlassBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = GlassSurfaceElevated,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("google_sign_in_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = BrightGold,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(Color.White),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "G",
                                        color = ElectricPurple,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 14.sp
                                    )
                                }
                                Text(
                                    text = "Sign in with Google",
                                    color = Color.White,
                                    fontFamily = DisplayFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp
                                )
                            }
                        }
                    }

                    // 3) Facebook Login (FirebaseAuth FacebookAuthProvider ready)
                    OutlinedButton(
                        onClick = {
                            errorMessage = null
                            infoMessage = null
                            onFacebookSignInClicked(context = context, onAuthError = { errorMessage = it })
                        },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, Color(0xFF3B82F6).copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color(0xFF10203F),
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("facebook_sign_in_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF1877F2)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("f", color = Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp)
                            }
                            Text(
                                text = "Continue with Facebook",
                                color = Color.White,
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }

                    // 4) Continue as Guest (local session fallback)
                    OutlinedButton(
                        onClick = {
                            errorMessage = null
                            infoMessage = null
                            onContinueAsGuest()
                        },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = GlassSurface,
                            contentColor = SoftLavender
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("continue_as_guest_button")
                    ) {
                        Text(
                            text = "Continue as Guest",
                            color = SoftLavender,
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }

                AuthFlowMode.PHONE_INPUT -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Country Code", color = TextSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(COUNTRY_CODES) { (code, flag) ->
                                val active = code == selectedCountryCode
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(50))
                                        .background(if (active) ElectricPurple else GlassSurface)
                                        .border(1.dp, if (active) BrightGold else GlassBorderSubtle, RoundedCornerShape(50))
                                        .clickable { selectedCountryCode = code }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "$flag $code",
                                        color = if (active) Color.White else TextSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = phoneDigits,
                            onValueChange = { input ->
                                phoneDigits = input.filter { it.isDigit() }.take(15)
                            },
                            label = { Text("Mobile Number") },
                            placeholder = { Text("9876543210") },
                            prefix = {
                                Text(
                                    "$selectedCountryCode ",
                                    color = BrightGold,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = GlassSurface,
                                unfocusedContainerColor = GlassSurface,
                                focusedBorderColor = NeonViolet,
                                unfocusedBorderColor = GlassBorderSubtle,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("phone_number_input")
                        )

                        Button(
                            onClick = { sendPhoneOtp(false) },
                            enabled = !isLoading && phoneDigits.length >= 7,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("send_otp_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                            } else {
                                Icon(Icons.Filled.Sms, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Send OTP", fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold)
                            }
                        }

                        TextButton(
                            onClick = {
                                errorMessage = null
                                infoMessage = null
                                flowMode = AuthFlowMode.MAIN
                            },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = SoftLavender, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("All Sign-In Options", color = SoftLavender)
                        }
                    }
                }

                AuthFlowMode.OTP_VERIFY -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = otpCode,
                            onValueChange = { input ->
                                otpCode = input.filter { it.isDigit() }.take(6)
                            },
                            label = { Text("6-Digit OTP") },
                            placeholder = { Text("••••••") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = GlassSurface,
                                unfocusedContainerColor = GlassSurface,
                                focusedBorderColor = BrightGold,
                                unfocusedBorderColor = GlassBorderSubtle,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("otp_code_input")
                        )

                        Button(
                            onClick = {
                                val verId = verificationId
                                if (verId.isNullOrBlank()) {
                                    errorMessage = "Session expired. Please resend OTP."
                                } else if (otpCode.length != 6) {
                                    errorMessage = "Enter the full 6-digit OTP code."
                                } else {
                                    errorMessage = null
                                    isLoading = true
                                    signInWithPhoneCredential(PhoneAuthProvider.getCredential(verId, otpCode))
                                }
                            },
                            enabled = !isLoading && otpCode.length == 6,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("verify_otp_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                            } else {
                                Text("Verify & Enter Boxloop", fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = {
                                    errorMessage = null
                                    infoMessage = null
                                    otpCode = ""
                                    flowMode = AuthFlowMode.PHONE_INPUT
                                }
                            ) {
                                Text("Change Number", color = TextSecondary, fontSize = 12.sp)
                            }
                            TextButton(
                                onClick = { sendPhoneOtp(true) },
                                enabled = !isLoading && resendSeconds == 0
                            ) {
                                Text(
                                    if (resendSeconds > 0) "Resend in ${resendSeconds}s" else "Resend OTP",
                                    color = if (resendSeconds == 0) BrightGold else TextMuted,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = "New accounts start at LV.0 with 10,000 coins & 0 charm. Guest data saves locally.",
                color = TextMuted,
                fontSize = 11.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

fun boxloopSignOut(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                try {
                    safeFirebaseAuth()?.signOut()
                } catch (e: Exception) {
                    Log.w("Auth", "Firebase signOut error: ${e.message}")
                }
                onSignOutComplete()
            }
        }
    }
}
