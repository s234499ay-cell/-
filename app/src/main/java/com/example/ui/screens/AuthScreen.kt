package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.onGoogleSignInClicked
import com.example.localization.LocalAppLanguage
import com.example.localization.LocalAppStrings
import com.example.model.AppLanguage
import com.example.ui.components.YaqeenDropdown
import com.example.ui.theme.LocalYaqeenColors
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onContinueAsGuest: () -> Unit,
    onLanguageSelected: (AppLanguage) -> Unit
) {
    val strings = LocalAppStrings.current
    val currentLang = LocalAppLanguage.current
    val yaqeenColors = LocalYaqeenColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val credentialManager = remember(context) {
        CredentialManager.create(context)
    }

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isRegistering by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }

    val labels = when (currentLang) {
        AppLanguage.AR -> listOf(
            "البريد الإلكتروني",
            "كلمة المرور",
            "أدخل بريدك الإلكتروني",
            "أدخل كلمة المرور",
            "إنشاء حساب جديد",
            "لديك حساب؟ تسجيل الدخول",
            "ليس لديك حساب؟ إنشاء حساب",
            "يجب إدخال البريد الإلكتروني وكلمة المرور",
            "يجب أن تكون كلمة المرور 6 أحرف على الأقل",
            "تعذر تنفيذ العملية. تحقق من بياناتك واتصالك بالإنترنت",
            "البريد الإلكتروني مستخدم بالفعل أو غير صالح",
            "البريد الإلكتروني أو كلمة المرور غير صحيحة",
            "تم إنشاء الحساب بنجاح",
            "نسيت كلمة المرور؟",
            "تم إرسال رابط إعادة تعيين كلمة المرور إلى بريدك"
        )

        AppLanguage.EN -> listOf(
            "Email address",
            "Password",
            "Enter your email",
            "Enter your password",
            "Create new account",
            "Already have an account? Sign in",
            "Don't have an account? Create one",
            "Enter your email and password",
            "Password must be at least 6 characters",
            "Unable to complete the request. Check your details and connection",
            "Email is already in use or invalid",
            "Incorrect email or password",
            "Account created successfully",
            "Forgot password?",
            "Password reset link sent to your email"
        )

        AppLanguage.FR -> listOf(
            "Adresse e-mail",
            "Mot de passe",
            "Saisissez votre e-mail",
            "Saisissez votre mot de passe",
            "Créer un compte",
            "Déjà un compte ? Se connecter",
            "Pas de compte ? Créer un compte",
            "Saisissez votre e-mail et votre mot de passe",
            "Le mot de passe doit contenir au moins 6 caractères",
            "Impossible de terminer. Vérifiez vos informations et votre connexion",
            "E-mail déjà utilisé ou invalide",
            "E-mail ou mot de passe incorrect",
            "Compte créé avec succès",
            "Mot de passe oublié ?",
            "Lien de réinitialisation envoyé à votre adresse e-mail"
        )

        AppLanguage.TR -> listOf(
            "E-posta adresi",
            "Şifre",
            "E-postanızı girin",
            "Şifrenizi girin",
            "Yeni hesap oluştur",
            "Zaten hesabınız var mı? Giriş yap",
            "Hesabınız yok mu? Hesap oluştur",
            "E-posta ve şifrenizi girin",
            "Şifre en az 6 karakter olmalıdır",
            "İşlem tamamlanamadı. Bilgilerinizi ve bağlantınızı kontrol edin",
            "E-posta zaten kullanılıyor veya geçersiz",
            "E-posta veya şifre yanlış",
            "Hesap başarıyla oluşturuldu",
            "Şifremi unuttum",
            "Şifre sıfırlama bağlantısı e-postanıza gönderildi"
        )

        AppLanguage.ID -> listOf(
            "Alamat email",
            "Kata sandi",
            "Masukkan email Anda",
            "Masukkan kata sandi",
            "Buat akun baru",
            "Sudah punya akun? Masuk",
            "Belum punya akun? Buat akun",
            "Masukkan email dan kata sandi",
            "Kata sandi minimal 6 karakter",
            "Tidak dapat menyelesaikan permintaan. Periksa data dan koneksi Anda",
            "Email sudah digunakan atau tidak valid",
            "Email atau kata sandi salah",
            "Akun berhasil dibuat",
            "Lupa kata sandi?",
            "Tautan pengaturan ulang kata sandi telah dikirim"
        )

        AppLanguage.UR -> listOf(
            "ای میل ایڈریس",
            "پاس ورڈ",
            "اپنی ای میل درج کریں",
            "اپنا پاس ورڈ درج کریں",
            "نیا اکاؤنٹ بنائیں",
            "پہلے سے اکاؤنٹ ہے؟ سائن ان کریں",
            "اکاؤنٹ نہیں ہے؟ نیا اکاؤنٹ بنائیں",
            "ای میل اور پاس ورڈ درج کریں",
            "پاس ورڈ کم از کم 6 حروف کا ہونا چاہیے",
            "عمل مکمل نہیں ہو سکا۔ اپنی معلومات اور انٹرنیٹ چیک کریں",
            "ای میل پہلے سے استعمال شدہ یا غلط ہے",
            "ای میل یا پاس ورڈ غلط ہے",
            "اکاؤنٹ کامیابی سے بن گیا",
            "پاس ورڈ بھول گئے؟",
            "پاس ورڈ تبدیل کرنے کا لنک آپ کی ای میل پر بھیج دیا گیا"
        )
    }

    fun firebaseError(error: Exception): String {
        val code = (error as? FirebaseAuthException)?.errorCode
        val details = error.localizedMessage ?: error.message ?: "Unknown error"

        return when (code) {
            "ERROR_INVALID_EMAIL" ->
                "البريد الإلكتروني غير صالح"

            "ERROR_USER_NOT_FOUND" ->
                "لا يوجد حساب مسجل بهذا البريد الإلكتروني"

            "ERROR_WRONG_PASSWORD",
            "ERROR_INVALID_CREDENTIAL" ->
                "بيانات تسجيل الدخول غير صحيحة"

            "ERROR_USER_DISABLED" ->
                "هذا الحساب معطّل"

            "ERROR_EMAIL_ALREADY_IN_USE" ->
                "هذا البريد الإلكتروني مستخدم بالفعل"

            "ERROR_WEAK_PASSWORD" ->
                "كلمة المرور ضعيفة. استخدم 6 أحرف على الأقل"

            "ERROR_NETWORK_REQUEST_FAILED" ->
                "تعذر الاتصال بالخادم. تحقق من الإنترنت"

            "ERROR_TOO_MANY_REQUESTS" ->
                "محاولات كثيرة. حاول لاحقًا"

            else ->
                "رمز الخطأ: ${code ?: "غير معروف"}\n$details"
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Language,
                    contentDescription = strings.languageLabel,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )

                Spacer(Modifier.width(8.dp))

                Box(Modifier.width(170.dp)) {
                    YaqeenDropdown(
                        selectedItem = currentLang,
                        items = AppLanguage.entries,
                        itemLabel = { it.nativeName },
                        onItemSelected = onLanguageSelected,
                        testTag = "auth_language_dropdown"
                    )
                }
            }

            Spacer(Modifier.height(28.dp))

            Surface(
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(
                    1.5.dp,
                    yaqeenColors.gold.copy(alpha = 0.6f)
                ),
                color = yaqeenColors.cardSurface
            ) {
                Image(
                    painter = painterResource(
                        id = R.drawable.img_yaqeen_logo_full
                    ),
                    contentDescription = strings.appName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(112.dp)
                        .clip(RoundedCornerShape(24.dp))
                )
            }

            Spacer(Modifier.height(20.dp))

            Text(
                text = strings.appName,
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = strings.welcomeTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = strings.welcomeSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = yaqeenColors.secondaryText,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(28.dp))

            Text(
                text = if (isRegistering) labels[4] else strings.signIn,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = email,
                onValueChange = {
                    email = it
                    errorMessage = null
                    successMessage = null
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(labels[0]) },
                placeholder = { Text(labels[2]) },
                singleLine = true,
                enabled = !isLoading,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email
                ),
                shape = RoundedCornerShape(14.dp)
            )

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = password,
                onValueChange = {
                    password = it
                    errorMessage = null
                    successMessage = null
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(labels[1]) },
                placeholder = { Text(labels[3]) },
                singleLine = true,
                enabled = !isLoading,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password
                ),
                shape = RoundedCornerShape(14.dp)
            )

            if (!isRegistering) {
                TextButton(
                    onClick = {
                        errorMessage = null
                        successMessage = null

                        if (email.isBlank()) {
                            errorMessage = labels[7]
                            return@TextButton
                        }

                        isLoading = true

                        scope.launch {
                            try {
                                Firebase.auth
                                    .sendPasswordResetEmail(email.trim())
                                    .await()

                                successMessage = labels[14]
                            } catch (e: Exception) {
                                errorMessage = firebaseError(e)
                            } finally {
                                isLoading = false
                            }
                        }
                    },
                    enabled = !isLoading,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(labels[13])
                }
            }

            if (errorMessage != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.1f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                ) {
                    Text(
                        text = errorMessage.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (successMessage != null) {
                Text(
                    text = successMessage.orEmpty(),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }

            Spacer(Modifier.height(12.dp))

            Button(
                onClick = {
                    errorMessage = null
                    successMessage = null

                    if (email.isBlank() || password.isBlank()) {
                        errorMessage = labels[7]
                        return@Button
                    }

                    if (isRegistering && password.length < 6) {
                        errorMessage = labels[8]
                        return@Button
                    }

                    isLoading = true

                    scope.launch {
                        try {
                            if (isRegistering) {
                                Firebase.auth
                                    .createUserWithEmailAndPassword(
                                        email.trim(),
                                        password
                                    )
                                    .await()

                                successMessage = labels[12]
                            } else {
                                Firebase.auth
                                    .signInWithEmailAndPassword(
                                        email.trim(),
                                        password
                                    )
                                    .await()
                            }

                            isLoading = false
                            onAuthSuccess()
                        } catch (e: Exception) {
                            errorMessage = firebaseError(e)
                            isLoading = false
                        }
                    }
                },
                enabled = !isLoading,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("email_sign_in_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = if (isRegistering) labels[4] else strings.signIn,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            TextButton(
                onClick = {
                    isRegistering = !isRegistering
                    errorMessage = null
                    successMessage = null
                },
                enabled = !isLoading
            ) {
                Text(
                    if (isRegistering) labels[5] else labels[6]
                )
            }

            Spacer(Modifier.height(12.dp))

            OutlinedButton(
                onClick = {
                    errorMessage = null
                    successMessage = null
                    isLoading = true

                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {
                            isLoading = false
                            onAuthSuccess()
                        },
                        onAuthError = { msg ->
                            isLoading = false
                            errorMessage = msg
                        },
                        scope = scope,
                        onAuthCancelled = {
                            isLoading = false
                        }
                    )
                },
                enabled = !isLoading,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, yaqeenColors.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("google_sign_in_button")
            ) {
                Icon(
                    Icons.Rounded.AccountCircle,
                    contentDescription = null
                )

                Spacer(Modifier.width(8.dp))

                Text(strings.signInWithGoogle)
            }

            Spacer(Modifier.height(12.dp))

            OutlinedButton(
                onClick = onContinueAsGuest,
                enabled = !isLoading,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, yaqeenColors.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("guest_sign_in_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PersonOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )

                Spacer(Modifier.width(8.dp))

                Text(
                    text = strings.continueAsGuest,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(Modifier.height(18.dp))

            Text(
                text = strings.authEmailNote,
                style = MaterialTheme.typography.bodySmall,
                color = yaqeenColors.secondaryText,
                textAlign = TextAlign.Center
            )
        }
    }
}
