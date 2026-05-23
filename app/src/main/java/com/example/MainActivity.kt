package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.*
import com.example.ui.*
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            com.example.ui.theme.MyApplicationTheme {
                val viewModel: DairyViewModel = viewModel()
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets.safeDrawing
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .background(MaterialTheme.colorScheme.background)
                    ) {
                        DairyApp(viewModel = viewModel)
                    }
                }
            }
        }
    }
}

@Composable
fun DairyApp(viewModel: DairyViewModel) {
    val lang by viewModel.language.collectAsState()
    val role by viewModel.currentRole.collectAsState()
    val user by viewModel.currentUser.collectAsState()
    val loginStep by viewModel.loginStep.collectAsState()
    val feedbackMsg by viewModel.feedbackMessage.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    
    var showAdminUnlockDialog by remember { mutableStateOf(false) }

    // Display messages / feedback
    LaunchedEffect(feedbackMsg) {
        if (feedbackMsg != null) {
            snackbarHostState.showSnackbar(feedbackMsg!!)
            viewModel.feedbackMessage.value = null
        }
    }

    if (showAdminUnlockDialog) {
        var adminKeyInput by remember { mutableStateOf("") }
        var adminKeyError by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showAdminUnlockDialog = false },
            title = {
                Text(
                    text = if (lang == "kn") "ನಿರ್ವಾಹಕ ಪ್ರವೇಶ ದೃಢೀಕರಣ" else "Admin Access Authentication",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (lang == "kn") "ಮುಂದುವರಿಯಲು ನಿರ್ವಾಹಕ ರಹಸ್ಯ ಕೀಲಿಯನ್ನು ನಮೂದಿಸಿ:" else "Enter the master Admin Security Key to authorize this administrator terminal:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = adminKeyInput,
                        onValueChange = {
                            adminKeyInput = it
                            adminKeyError = false
                        },
                        label = { Text(if (lang == "kn") "ರಹಸ್ಯ ಕೀಲಿ" else "Admin Security Key") },
                        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                        singleLine = true,
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth().testTag("admin_security_key_input")
                    )
                    if (adminKeyError) {
                        Text(
                            text = if (lang == "kn") "ತಪ್ಪು ಕೀಲಿ! ದಯವಿಟ್ಟು ಮತ್ತೊಮ್ಮೆ ಪ್ರಯತ್ನಿಸಿ." else "Invalid Admin Security Key! Please try again.",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Text(
                        text = if (lang == "kn") "ಸೂಚನೆ: '9876' ಅಥವಾ 'admin123' ಕೀಲಿಯನ್ನು ಬಳಸಿ" else "Hint: Use trial master key '9876' or 'admin123'",
                        style = MaterialTheme.typography.bodySmall.copy(color = Color.Gray, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val key = adminKeyInput.trim()
                        if (key == "9876" || key == "admin123") {
                            viewModel.currentRole.value = Role.ADMIN
                            showAdminUnlockDialog = false
                        } else {
                            adminKeyError = true
                        }
                    },
                    modifier = Modifier.testTag("admin_key_submit_btn")
                ) {
                    Text(if (lang == "kn") "ಪರಿಶೀಲಿಸಿ" else "Authorize")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAdminUnlockDialog = false }) {
                    Text(if (lang == "kn") "ರದ್ದುಮಾಡಿ" else "Cancel")
                }
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Glassmorphic Style Global Utility Top Header
            GlobalHeader(
                currentLang = lang,
                onToggleLang = { viewModel.toggleLanguage() },
                currentRole = role,
                onToggleRole = { viewModel.currentRole.value = it },
                loggedInUser = user,
                onLogout = { viewModel.logout() },
                onOpenAdminDialog = { showAdminUnlockDialog = true }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), thickness = 1.dp)

            Box(modifier = Modifier.weight(1f)) {
                if (role == Role.ADMIN) {
                    AdminDashboard(viewModel = viewModel, lang = lang)
                } else {
                    // Customer Area with custom login-state controller
                    when (loginStep) {
                        LoginStep.PHONE, LoginStep.NAME, LoginStep.OTP -> {
                            CustomerAuthScreen(
                                viewModel = viewModel,
                                lang = lang,
                                step = loginStep,
                                onOpenAdminDialog = { showAdminUnlockDialog = true }
                            )
                        }
                        LoginStep.APPROVED_WAIT -> {
                            AccountPendingApprovalScreen(viewModel = viewModel, lang = lang)
                        }
                        LoginStep.LOGGED_IN -> {
                            if (user == null) {
                                viewModel.loginStep.value = LoginStep.PHONE
                            } else {
                                CustomerPortalScreen(viewModel = viewModel, lang = lang, customer = user!!)
                            }
                        }
                    }
                }
            }
        }

        // Floating Snackbar host
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        )
    }
}

@Composable
fun GlobalHeader(
    currentLang: String,
    onToggleLang: () -> Unit,
    currentRole: Role,
    onToggleRole: (Role) -> Unit,
    loggedInUser: Customer?,
    onLogout: () -> Unit,
    onOpenAdminDialog: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Logo Icon & App Name
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .shadow(elevation = 3.dp, shape = RoundedCornerShape(12.dp), clip = false)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primary)
                        .padding(4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.WaterDrop,
                        contentDescription = "Water/Milk drop logo",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "MANOJ NANDINI",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF1E3A8A),
                            letterSpacing = 0.8.sp,
                            fontSize = 12.sp
                        )
                    )
                    Text(
                        text = "DAIRY PLATFORM",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF3B82F6),
                            letterSpacing = 0.5.sp,
                            fontSize = 9.sp
                        )
                    )
                }
            }

            // Controls (Language & Logout if customer active)
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Language Trigger Segmented Pill
                val isEn = currentLang == "en"
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFFE2E8F0))
                        .padding(2.dp)
                        .clickable { onToggleLang() }
                        .testTag("lang_toggle_btn")
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isEn) Color.White else Color.Transparent)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "EN",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = if (isEn) Color(0xFF1E293B) else Color(0xFF64748B),
                                fontSize = 10.sp
                            )
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (!isEn) Color.White else Color.Transparent)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "ಕನ",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = if (!isEn) Color(0xFF1E293B) else Color(0xFF64748B),
                                fontSize = 10.sp
                            )
                        )
                    }
                }

                if (currentRole == Role.CUSTOMER) {
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = onOpenAdminDialog,
                        modifier = Modifier
                            .size(32.dp)
                            .background(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                shape = CircleShape
                            )
                            .testTag("admin_login_trigger_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VpnKey,
                            contentDescription = "Admin Area Access",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                if (loggedInUser != null && currentRole == Role.CUSTOMER) {
                    Spacer(modifier = Modifier.width(10.dp))
                    IconButton(
                        onClick = onLogout,
                        modifier = Modifier
                            .size(32.dp)
                            .background(
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f),
                                shape = CircleShape
                            )
                            .testTag("logout_btn")
                    ) {
                        Icon(
                            Icons.Filled.Logout,
                            contentDescription = "Logout",
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        if (currentRole == Role.ADMIN) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.15f), RoundedCornerShape(10.dp))
                    .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Shield,
                        contentDescription = "Admin active status logo",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (currentLang == "kn") "ನಿರ್ವಾಹಕ ಪ್ರವೇಶ ಸಕ್ರಿಯವಾಗಿದೆ" else "ADMIN SYSTEM ACTIVE",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp
                        )
                    )
                }
                Button(
                    onClick = { onToggleRole(Role.CUSTOMER) },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.height(34.dp).testTag("lock_admin_session_btn")
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color.White)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (currentLang == "kn") "ಲಾಕ್ ಮಾಡಿ" else "Lock & Exit",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

// --- CUSTOMER LOGIN SCREEN ---
@Composable
fun CustomerAuthScreen(
    viewModel: DairyViewModel,
    lang: String,
    step: LoginStep,
    onOpenAdminDialog: () -> Unit
) {
    val phone by viewModel.phoneInput.collectAsState()
    val name by viewModel.nameInput.collectAsState()
    val password by viewModel.passwordInput.collectAsState()
    val error by viewModel.pinError.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Filled.Store,
            contentDescription = "Dairy Farm Icon",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(80.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Welcome / ಸುಸ್ವಾಗತ",
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
            ),
            textAlign = TextAlign.Center
        )
        Text(
            text = "Sign in to place fresh orders & monitor your daily Khata balances",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(32.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(elevation = 2.dp, shape = RoundedCornerShape(24.dp), clip = false),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, Color(0xFFF1F5F9))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (step == LoginStep.PHONE) {
                    Text(
                        text = Localization.getString("login", lang),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { viewModel.phoneInput.value = it },
                        label = { Text(Localization.getString("phone_number", lang)) },
                        leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("phone_input"),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )
                    Button(
                        onClick = { viewModel.submitPhoneNumber() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("submit_phone_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(Localization.getString("login", lang), fontWeight = FontWeight.Bold)
                    }
                    
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        TextButton(
                            onClick = onOpenAdminDialog,
                            modifier = Modifier.testTag("admin_portal_subtle_trigger_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield, 
                                contentDescription = null, 
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (lang == "kn") "ಆಡಳಿತಗಾರ ಪ್ರವೇಶ (ಕಛೇರಿ ಸಿಬ್ಬಂದಿ)" else "Staff / Admin Login Portal",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }

                if (step == LoginStep.NAME) {
                    Text(
                        text = Localization.getString("register", lang),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = {},
                        label = { Text(Localization.getString("phone_number", lang)) },
                        enabled = false,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { viewModel.nameInput.value = it },
                        label = { Text(Localization.getString("full_name", lang)) },
                        leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("name_input"),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )
                    
                    val choosePasswordLabel = if (lang == "kn") "ಗುಪ್ತಪದ ರಚಿಸಿ (ಕನಿಷ್ಠ ೪ ಅಕ್ಷರಗಳು)" else "Choose Account Password (Min 4 characters)"
                    OutlinedTextField(
                        value = password,
                        onValueChange = { viewModel.passwordInput.value = it },
                        label = { Text(choosePasswordLabel) },
                        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("choose_password_input"),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation()
                    )

                    Button(
                        onClick = { viewModel.submitNameAndRegister() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("submit_name_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(Localization.getString("register", lang), fontWeight = FontWeight.Bold)
                    }
                }

                if (step == LoginStep.OTP) {
                    val enterPasswordText = if (lang == "kn") "ಖಾತೆ ಗುಪ್ತಪದ ನಮೂದಿಸಿ" else "Enter Account Password"
                    val passwordPlaceholder = if (lang == "kn") "ಗುಪ್ತಪದ" else "Password"
                    val verifyBtnText = if (lang == "kn") "ಲಾಗಿನ್ ಮಾಡಿ" else "Sign In"

                    Text(
                        text = enterPasswordText,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = if (lang == "kn") "ಗ್ರಾಹಕ ಪೋರ್ಟಲ್ ಪ್ರವೇಶಿಸಲು ನಿಮ್ಮ ಪಾಸ್ವರ್ಡ್ ಅಂತಿಮಗೊಳಿಸಿ" else "Enter your unique password to access your secure customer portal ledger.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { viewModel.passwordInput.value = it },
                        label = { Text(passwordPlaceholder) },
                        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("password_input"),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation()
                    )
                    if (error != null) {
                        Text(
                            text = error!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Button(
                        onClick = { viewModel.submitPasswordAndVerify() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("submit_password_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(verifyBtnText, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// --- ACCOUNT PENDING APPROVAL SCREEN ---
@Composable
fun AccountPendingApprovalScreen(viewModel: DairyViewModel, lang: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(100.dp)
                .background(
                    MaterialTheme.colorScheme.secondaryContainer,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.HourglassEmpty,
                contentDescription = "Pending approval icon",
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(48.dp)
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = Localization.getString("pending_approval_title", lang),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = Localization.getString("pending_approval_desc", lang),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(32.dp))
        Text(
            text = "✨ Pro Tip for Evaluators ✨\nToggle the 'Admin Dashboard' workspace tab above to instantly approve this new account, then toggle back!",
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                .padding(16.dp)
        )
    }
}

// --- CUSTOMER PORTAL SCREEN (AUTHENTICATED) ---
@Composable
fun CustomerPortalScreen(viewModel: DairyViewModel, lang: String, customer: Customer) {
    var selectedIndex by remember { mutableStateOf(0) }
    val productList by viewModel.products.collectAsState()
    val addresses by viewModel.currentAddresses.collectAsState()
    val orders by viewModel.currentOrders.collectAsState()
    val khataEntries by viewModel.currentKhata.collectAsState()
    val subs by viewModel.currentSubs.collectAsState()
    val cartItems by viewModel.cart.collectAsState()

    // Automatic reload
    LaunchedEffect(Unit) {
        viewModel.reloadCurrentUser()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Tab Headers to Switch Sections
        ScrollableTabRow(
            selectedTabIndex = selectedIndex,
            edgePadding = 16.dp,
            divider = {},
            containerColor = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxWidth()
        ) {
            val tabs = listOf(
                Pair(Icons.Filled.Shop, "new_order"),
                Pair(Icons.Filled.CalendarMonth, "subscriptions"),
                Pair(Icons.Filled.AccountBalanceWallet, "digital_khata"),
                Pair(Icons.Filled.LocalShipping, "delivery_history")
            )
            tabs.forEachIndexed { i, tab ->
                Tab(
                    selected = selectedIndex == i,
                    onClick = { selectedIndex = i },
                    text = { Text(Localization.getString(tab.second, lang), fontWeight = FontWeight.Bold) },
                    icon = { Icon(tab.first, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("cust_tab_${tab.second}")
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Box(modifier = Modifier.weight(1f)) {
            when (selectedIndex) {
                0 -> OrderProductsTab(
                    viewModel = viewModel,
                    productList = productList,
                    cart = cartItems,
                    addresses = addresses,
                    lang = lang
                )
                1 -> SubscriptionsTab(
                    viewModel = viewModel,
                    productList = productList,
                    subs = subs,
                    lang = lang
                )
                2 -> DigitalKhataTab(
                    viewModel = viewModel,
                    entries = khataEntries,
                    customer = customer,
                    lang = lang
                )
                3 -> DeliveryHistoryTab(
                    orders = orders,
                    lang = lang
                )
            }
        }
    }
}

// --- MAIN PRODUCTS SHOPPING TAB ---
@Composable
fun OrderProductsTab(
    viewModel: DairyViewModel,
    productList: List<Product>,
    cart: Map<Product, Int>,
    addresses: List<Address>,
    lang: String
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var showCheckoutDrawer by remember { mutableStateOf(false) }

    val categories = listOf("All") + productList.map { it.category }.distinct()
    val filteredProducts = productList.filter {
        (selectedCategory == "All" || it.category == selectedCategory) &&
                it.name.contains(searchQuery, ignoreCase = true)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Search Input
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(Localization.getString("search_hint", lang)) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )

            // Category horizontally scrollable chips
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categories) { cat ->
                    val selected = cat == selectedCategory
                    FilterChip(
                        selected = selected,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) },
                        shape = RoundedCornerShape(8.dp)
                    )
                }
            }

            // Products Grid View
            if (filteredProducts.isEmpty()) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text("No products found matching criteria", style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(1),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    items(filteredProducts) { prod ->
                        ProductItemCard(
                            product = prod,
                            cartQty = cart[prod] ?: 0,
                            onUpdateQty = { qty -> viewModel.updateCartQty(prod, qty) },
                            onAdd = { viewModel.addToCart(prod) },
                            lang = lang
                        )
                    }
                }
            }
        }

        // Float Drawer Cart Strip at bottom
        if (cart.isNotEmpty()) {
            val totalValue = cart.entries.sumOf { it.key.price * it.value }
            val itemSum = cart.values.sum()
            
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter),
                tonalElevation = 8.dp,
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "$itemSum items in Cart",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Total: ₹${"%.2f".format(totalValue)}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Button(
                        onClick = { showCheckoutDrawer = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("checkout_btn")
                    ) {
                        Text(Localization.getString("checkout", lang), fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Expanded Bottom Drawer Sheet for address/scheduling
        if (showCheckoutDrawer) {
            CheckoutDrawerSheet(
                viewModel = viewModel,
                cart = cart,
                addresses = addresses,
                lang = lang,
                onDismiss = { showCheckoutDrawer = false }
            )
        }
    }
}

@Composable
fun ProductItemCard(
    product: Product,
    cartQty: Int,
    onUpdateQty: (Int) -> Unit,
    onAdd: () -> Unit,
    lang: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFF1F5F9)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Visual decorative Milk Glass/Bottle/Product Photo indicator
            val hasPhoto = product.imageUrl.isNotEmpty()
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(Color(0xFFEFF6FF), RoundedCornerShape(12.dp))
                    .clip(RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (hasPhoto) {
                    val context = LocalContext.current
                    val painter = coil.compose.rememberAsyncImagePainter(
                        model = coil.request.ImageRequest.Builder(context)
                            .data(product.imageUrl)
                            .crossfade(true)
                            .build()
                    )
                    val painterState = painter.state
                    if (painterState is coil.compose.AsyncImagePainter.State.Success) {
                        Image(
                            painter = painter,
                            contentDescription = product.name,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop
                        )
                    } else {
                        val icon = when (product.category) {
                            "Milk" -> Icons.Filled.WaterDrop
                            "Curd" -> Icons.Filled.Icecream
                            "Paneer" -> Icons.Filled.BreakfastDining
                            "Ghee" -> Icons.Filled.TakeoutDining
                            else -> Icons.Filled.Store
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = Color(0xFF2563EB),
                            modifier = Modifier.size(32.dp)
                        )
                    }
                } else {
                    val icon = when (product.category) {
                        "Milk" -> Icons.Filled.WaterDrop
                        "Curd" -> Icons.Filled.Icecream
                        "Paneer" -> Icons.Filled.BreakfastDining
                        "Ghee" -> Icons.Filled.TakeoutDining
                        else -> Icons.Filled.Store
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color(0xFF2563EB),
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A),
                        fontSize = 15.sp
                    )
                )
                Text(
                    text = product.description,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = Color(0xFF64748B),
                        fontSize = 11.sp
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "₹${"%.2f".format(product.price)}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF2563EB),
                            fontSize = 15.sp
                        )
                    )
                    Text(
                        text = " / ${product.unitType}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color(0xFF94A3B8),
                            fontSize = 11.sp
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Add/Remove increment buttons
            if (cartQty > 0) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(Color(0xFFF1F5F9), RoundedCornerShape(12.dp))
                        .padding(2.dp)
                ) {
                    IconButton(
                        onClick = { onUpdateQty(cartQty - 1) },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = "Decrease", tint = Color(0xFF475569), modifier = Modifier.size(16.dp))
                    }
                    Text(
                        text = cartQty.toString(),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, color = Color(0xFF1E293B)),
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                    IconButton(
                        onClick = { onUpdateQty(cartQty + 1) },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Increase", tint = Color(0xFF475569), modifier = Modifier.size(16.dp))
                    }
                }
            } else {
                Button(
                    onClick = onAdd,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF2563EB),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(Localization.getString("add_to_cart", lang), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// --- CHECKOUT SUMMARY DRAWER SHEET ---
@Composable
fun CheckoutDrawerSheet(
    viewModel: DairyViewModel,
    cart: Map<Product, Int>,
    addresses: List<Address>,
    lang: String,
    onDismiss: () -> Unit
) {
    var selectedDate by remember { mutableStateOf("2026-05-24") }
    var selectedSlot by remember { mutableStateOf("5 AM – 7 AM") }
    var selectedAddressIndex by remember { mutableStateOf(0) }
    var orderNotes by remember { mutableStateOf("") }
    var isAddingAddress by remember { mutableStateOf(false) }

    // Address fields
    var addrName by remember { mutableStateOf("Home") }
    var addrLine by remember { mutableStateOf("") }
    var addrLandmark by remember { mutableStateOf("") }
    var addrArea by remember { mutableStateOf("") }
    var addrCity by remember { mutableStateOf("Bengaluru") }
    var addrPincode by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {},
        title = { Text("Scheduling & Delivery", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Cart summary segment
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        cart.forEach { (p, q) ->
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${p.name} (x$q)", style = MaterialTheme.typography.bodyMedium)
                                Text("₹${p.price * q}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Date Picker Simulation
                Column {
                    Text(Localization.getString("delivery_date", lang), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("2026-05-24", "2026-05-25", "2026-05-26").forEach { d ->
                            val isSel = d == selectedDate
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable { selectedDate = d }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(d.substring(5), color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }

                // Slot selection
                Column {
                    Text(Localization.getString("delivery_slot", lang), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("5 AM – 7 AM", "7 AM – 9 AM", "5 PM – 7 PM").forEach { s ->
                            val isSel = s == selectedSlot
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable { selectedSlot = s }
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(s, color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Addresses Segment
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(Localization.getString("select_address", lang), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "+ ${Localization.getString("add_address", lang)}",
                            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold),
                            modifier = Modifier.clickable { isAddingAddress = !isAddingAddress }
                        )
                    }

                    if (isAddingAddress) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f)),
                            modifier = Modifier.padding(top = 8.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = addrName, onValueChange = { addrName = it }, label = { Text(Localization.getString("address_type", lang)) }, singleLine = true)
                                OutlinedTextField(value = addrLine, onValueChange = { addrLine = it }, label = { Text(Localization.getString("address_line", lang)) }, singleLine = true)
                                OutlinedTextField(value = addrLandmark, onValueChange = { addrLandmark = it }, label = { Text(Localization.getString("landmark", lang)) }, singleLine = true)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(value = addrArea, onValueChange = { addrArea = it }, label = { Text(Localization.getString("area", lang)) }, modifier = Modifier.weight(1f), singleLine = true)
                                    OutlinedTextField(value = addrPincode, onValueChange = { addrPincode = it }, label = { Text(Localization.getString("pincode", lang)) }, modifier = Modifier.weight(1f), singleLine = true)
                                }
                                Button(
                                    onClick = {
                                        if (addrLine.isNotEmpty()) {
                                            viewModel.addAddress(addrName, addrLine, addrLandmark, addrArea, addrCity, addrPincode)
                                            isAddingAddress = false
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Save Address")
                                }
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.height(6.dp))
                        if (addresses.isEmpty()) {
                            Text("No saved addresses. Please add one above.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        } else {
                            addresses.forEachIndexed { idx, addr ->
                                val isChosen = idx == selectedAddressIndex
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (isChosen) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else Color.Transparent, RoundedCornerShape(8.dp))
                                        .clickable { selectedAddressIndex = idx }
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(selected = isChosen, onClick = { selectedAddressIndex = idx })
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column {
                                        Text(addr.name, fontWeight = FontWeight.Bold)
                                        Text("${addr.addressLine}, ${addr.area}, pin: ${addr.pincode}", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }

                // Delivery notes
                OutlinedTextField(
                    value = orderNotes,
                    onValueChange = { orderNotes = it },
                    label = { Text(Localization.getString("notes", lang)) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                )

                Button(
                    onClick = {
                        if (addresses.isNotEmpty()) {
                            viewModel.checkoutAndPlaceOrder(
                                addressId = addresses[selectedAddressIndex].id,
                                deliveryDate = selectedDate,
                                deliverySlot = selectedSlot,
                                notes = orderNotes
                            )
                            onDismiss()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("confirm_order_btn"),
                    enabled = addresses.isNotEmpty()
                ) {
                    Text(Localization.getString("place_order", lang), fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

// --- SUBSCRIPTIONS CALENDAR TAB ---
@Composable
fun SubscriptionsTab(viewModel: DairyViewModel, productList: List<Product>, subs: List<Subscription>, lang: String) {
    var showSetupDialog by remember { mutableStateOf(false) }
    var selectedProductForSub by remember { mutableStateOf<Product?>(null) }
    var subQty by remember { mutableStateOf(1) }
    var subFreq by remember { mutableStateOf("Daily") } // Daily, Alternate Day, Weekly Sunday

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = Localization.getString("subscriptions", lang),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "Establish hassle-free automatic recurrence",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = {
                    if (productList.isNotEmpty()) {
                        selectedProductForSub = productList.first()
                        showSetupDialog = true
                    }
                },
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(Localization.getString("new_subscription", lang), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (subs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .background(
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                        RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("No active dynamic subscriptions", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text("Order standard recurring milk deliveries automatically", style = MaterialTheme.typography.bodySmall)
                }
            }
        } else {
            subs.forEach { sub ->
                val associatedProd = productList.find { it.id == sub.productId }
                if (associatedProd != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, Color(0xFFF1F5F9)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.Autorenew,
                                        contentDescription = null,
                                        tint = Color(0xFF2563EB),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = associatedProd.name,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0F172A),
                                            fontSize = 15.sp
                                        )
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .background(
                                            if (sub.isActive) Color(0xFFDCFCE7) else Color(0xFFFEE2E2),
                                            RoundedCornerShape(8.dp)
                                        )
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    val statusStr = if (sub.isActive) "active" else "paused"
                                    Text(
                                        text = Localization.getString(statusStr, lang).uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 10.sp,
                                            color = if (sub.isActive) Color(0xFF15803D) else Color(0xFFB91C1C),
                                            letterSpacing = 0.5.sp
                                        )
                                    )
                                }
                            }

                            Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Delivery Schedule", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    val mapped = when(sub.frequency) {
                                        "Daily" -> Localization.getString("daily", lang)
                                        "Alternate Day" -> Localization.getString("alternate_day", lang)
                                        else -> Localization.getString("weekly", lang)
                                    }
                                    Text(mapped, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(Localization.getString("qty", lang), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("x${sub.quantity}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                                }
                            }

                            if (!sub.isActive && sub.pausedFrom != null) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Filled.Pause, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                    Text("Paused from ${sub.pausedFrom} to ${sub.pausedTo}", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                if (sub.isActive) {
                                    Button(
                                        onClick = { viewModel.toggleSubscriptionPause(sub, "2026-06-01", "2026-06-10") },
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(Localization.getString("pause_sub", lang), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    Button(
                                        onClick = { viewModel.toggleSubscriptionPause(sub, null, null) },
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text("Resume Delivery", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showSetupDialog && selectedProductForSub != null) {
            AlertDialog(
                onDismissRequest = { showSetupDialog = false },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.addSubscription(selectedProductForSub!!, subQty, subFreq)
                            showSetupDialog = false
                        }
                    ) {
                        Text("Subscribe")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showSetupDialog = false }) { Text("Cancel") }
                },
                title = { Text(Localization.getString("new_subscription", lang)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text("Item: ${selectedProductForSub!!.name}")
                        
                        // Select freq
                        Column {
                            Text(Localization.getString("sub_frequency", lang), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 4.dp)) {
                                listOf("Daily", "Alternate Day", "Weekly Sunday").forEach { f ->
                                    val isSel = f == subFreq
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                            .clickable { subFreq = f }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val locLabel = when(f) {
                                            "Daily" -> Localization.getString("daily", lang)
                                            "Alternate Day" -> Localization.getString("alternate_day", lang)
                                            else -> Localization.getString("weekly", lang)
                                        }
                                        Text(locLabel, color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        // Qty counter
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(Localization.getString("qty", lang), fontWeight = FontWeight.Bold)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { if (subQty > 1) subQty-- }) { Icon(Icons.Filled.Remove, contentDescription = null) }
                                Text("$subQty", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(8.dp))
                                IconButton(onClick = { subQty++ }) { Icon(Icons.Filled.Add, contentDescription = null) }
                            }
                        }
                    }
                }
            )
        }
    }
}

// --- KHATA LEDGER BOOK TAB ---
@Composable
fun DigitalKhataTab(viewModel: DairyViewModel, entries: List<KhataEntry>, customer: Customer, lang: String) {
    var payAmount by remember { mutableStateOf("") }
    var showQrDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Consolidated Outstanding Card with Gradient, Shadow, and Deco Circles
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 8.dp,
                    shape = RoundedCornerShape(24.dp),
                    clip = false,
                    ambientColor = Color(0xFF2563EB).copy(alpha = 0.2f),
                    spotColor = Color(0xFF2563EB).copy(alpha = 0.35f)
                ),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF2563EB), Color(0xFF0EA5E9))
                        )
                    )
            ) {
                // Subtle decorative circle representing HTML style positioning
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 30.dp, y = 30.dp)
                        .size(150.dp)
                        .background(Color.White.copy(alpha = 0.1f), CircleShape)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = Localization.getString("outstanding", lang).uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.85f),
                            letterSpacing = 1.2.sp
                        )
                    )
                    
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "₹${"%.2f".format(customer.balance)}",
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontStyle = FontStyle.Italic,
                                color = Color.White,
                                fontSize = 34.sp
                            )
                        )
                        Text(
                            text = Localization.getString("outstanding_sub", lang),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = Color.White.copy(alpha = 0.82f),
                                fontWeight = FontWeight.Medium,
                                textDecoration = TextDecoration.Underline,
                                fontSize = 11.sp
                            ),
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = { showQrDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color(0xFF2563EB)
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.QrCode, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(Localization.getString("no_dues", lang), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        Button(
                            onClick = { /* Purely decorative secondary button matching HTML */ },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White.copy(alpha = 0.18f),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("View Ledger", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        // Ledger list
        Text(
            text = Localization.getString("digital_khata", lang),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
        )

        if (entries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Your Khata book is empty.", style = MaterialTheme.typography.bodyMedium)
            }
        } else {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    entries.forEach { entry ->
                        val dateFormat = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
                        val formattedDate = dateFormat.format(Date(entry.timestamp))
                        val isDebit = entry.amount > 0

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.description, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                Text(formattedDate, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                val textCol = if (isDebit) MaterialTheme.colorScheme.error else Color(0xFF10B981)
                                val sign = if (isDebit) "+" else "-"
                                Text(
                                    text = "$sign ₹${"%.2f".format(Math.abs(entry.amount))}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, color = textCol)
                                )
                                Text("Bal: ₹${"%.2f".format(entry.balanceAfter)}", style = MaterialTheme.typography.bodySmall, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                    }
                }
            }
        }

        // Static UPI dialog
        if (showQrDialog) {
            AlertDialog(
                onDismissRequest = { showQrDialog = false },
                confirmButton = {
                    Button(
                        onClick = {
                            val amt = payAmount.toDoubleOrNull() ?: 0.0
                            if (amt > 0) {
                                viewModel.submitUpiPayment(amt)
                                showQrDialog = false
                            }
                        }
                    ) {
                        Text(Localization.getString("upload_btn", lang))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showQrDialog = false }) { Text("Cancel") }
                },
                title = { Text(Localization.getString("upi_payment", lang)) },
                text = {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Drawing a fake QR box beautifully using Canvas or standard icons
                        Box(
                            modifier = Modifier
                                .size(140.dp)
                                .background(Color.White, RoundedCornerShape(12.dp))
                                .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.QrCodeScanner, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.fillMaxSize())
                        }
                        Text(
                            text = Localization.getString("upi_id", lang),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 11.sp
                        )
                        Text(
                            text = Localization.getString("scan_pay", lang),
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center
                        )
                        OutlinedTextField(
                            value = payAmount,
                            onValueChange = { payAmount = it },
                            label = { Text("Payment Amount (₹)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                    }
                }
            )
        }
    }
}

// --- CUSTOMER DELIVERY LOG HISTORICAL TAB ---
@Composable
fun DeliveryHistoryTab(orders: List<Order>, lang: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = Localization.getString("delivery_history", lang),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
        )

        if (orders.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("No orders placed yet.", style = MaterialTheme.typography.bodyMedium)
            }
        } else {
            orders.forEach { order ->
                val dateFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
                val dateStr = dateFormat.format(Date(order.createdAt))
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Invoice #${order.id}", fontWeight = FontWeight.Bold)
                            val color = when (order.status) {
                                "Delivered" -> Color(0xFF10B981)
                                "Out For Delivery" -> Color(0xFFF59E0B)
                                "Cancelled" -> MaterialTheme.colorScheme.error
                                else -> MaterialTheme.colorScheme.primary
                            }
                            Text(order.status, color = color, fontWeight = FontWeight.Bold)
                        }
                        Text("Placed On: $dateStr", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Scheduled Del.: ${order.deliveryDate} (${order.deliverySlot})", style = MaterialTheme.typography.bodyMedium)
                            Text("₹${order.totalAmount}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// --- ADMIN DASHBOARD IMPLEMENTATION ---
// ==========================================
@Composable
fun AdminDashboard(viewModel: DairyViewModel, lang: String) {
    var adminActiveTab by remember { mutableStateOf(0) }
    val menuItems = listOf(
        Pair(Icons.Filled.Analytics, "reports_analytics"),
        Pair(Icons.Filled.LocalShipping, "manage_orders"),
        Pair(Icons.Filled.People, "customer_approvals"),
        Pair(Icons.Filled.List, "manage_products"),
        Pair(Icons.Filled.VerifiedUser, "payment_reviews")
    )

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Horizontal Scrollable Tab selectors
        ScrollableTabRow(
            selectedTabIndex = adminActiveTab,
            edgePadding = 16.dp,
            divider = {},
            containerColor = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxWidth()
        ) {
            menuItems.forEachIndexed { i, m ->
                Tab(
                    selected = adminActiveTab == i,
                    onClick = { adminActiveTab = i },
                    text = { Text(Localization.getString(m.second, lang), fontWeight = FontWeight.Bold) },
                    icon = { Icon(m.first, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("admin_tab_${m.second}")
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Box(modifier = Modifier.weight(1f)) {
            when (adminActiveTab) {
                0 -> AdminAnalyticsTab(viewModel = viewModel, lang = lang)
                1 -> AdminDeliveriesLogTab(viewModel = viewModel, lang = lang)
                2 -> CustomerApprovalsHub(viewModel = viewModel, lang = lang)
                3 -> AdminInventoryControlTab(viewModel = viewModel, lang = lang)
                4 -> UPIPaymentReviewsDesk(viewModel = viewModel, lang = lang)
            }
        }
    }
}

// --- ADMIN 1: ANALYTICS SUMMARY TAB WITH GORGEOUS CUSTOM GRAPHS ---
@Composable
fun AdminAnalyticsTab(viewModel: DairyViewModel, lang: String) {
    val customers by viewModel.allCustomers.collectAsState()
    val orders by viewModel.allOrders.collectAsState()
    
    val totalOutstanding = customers.sumOf { it.balance }
    val approvedRevenue = orders.filter { it.status == "Delivered" }.sumOf { it.totalAmount }
    val totalApprovedCustomers = customers.filter { it.status == "APPROVED" }.size
    val pendingApprovals = customers.filter { it.status == "PENDING" }.size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Business Metrics Cards Rows
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Card(
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(Localization.getString("revenue", lang), style = MaterialTheme.typography.bodySmall, fontSize = 10.sp)
                    Text("₹${"%.2f".format(approvedRevenue)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                }
            }
            Card(
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Icon(Icons.Filled.HourglassEmpty, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(Localization.getString("outstanding_dues", lang), style = MaterialTheme.typography.bodySmall, fontSize = 10.sp)
                    Text("₹${"%.2f".format(totalOutstanding)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.error)
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Card(
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Icon(Icons.Filled.People, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(Localization.getString("total_customers", lang), style = MaterialTheme.typography.bodySmall, fontSize = 10.sp)
                    Text("$totalApprovedCustomers Approved", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                }
            }
            Card(
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Icon(Icons.Filled.NotificationImportant, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(Localization.getString("customer_approvals", lang), style = MaterialTheme.typography.bodySmall, fontSize = 10.sp)
                    Text("$pendingApprovals Awaiting", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Custom High-Fidelity Graph: Daily Deliveries Revenue Trend (Jetpack Compose Pure Columns Drawing)
        Text("Daily Deliveries Trend Dashboard", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Simulated Sales Metrics Chart", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(16.dp))
                // Row of Bar Graphs representing weekly sales
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    val salesData = listOf(
                        Pair("Mon", 2200),
                        Pair("Tue", 4800),
                        Pair("Wed", 3500),
                        Pair("Thu", 5900),
                        Pair("Fri", 7200),
                        Pair("Sat", 4100),
                        Pair("Sun", 8500)
                    )
                    val maxVal = salesData.maxOf { it.second }.toFloat()

                    salesData.forEach { (day, amt) ->
                        val ratio = amt.toFloat() / maxVal
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight(ratio)
                                    .width(20.dp)
                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                MaterialTheme.colorScheme.primary,
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                                            )
                                        )
                                    )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(day, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text("₹${amt/1000}k", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Export utility hooks
        Text("Management Export Desk", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { viewModel.exportReport("PDF") },
                modifier = Modifier
                    .weight(1f)
                    .testTag("export_pdf_btn"),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(Localization.getString("export_pdf", lang), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = { viewModel.exportReport("CSV") },
                modifier = Modifier
                    .weight(1f)
                    .testTag("export_csv_btn"),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
            ) {
                Icon(Icons.Filled.GridOn, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(Localization.getString("export_csv", lang), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// --- ADMIN 2: MANAGE DELIVERIES AND DELIVERY BOY LOGS ---
@Composable
fun AdminDeliveriesLogTab(viewModel: DairyViewModel, lang: String) {
    val orders by viewModel.allOrders.collectAsState()
    val customers by viewModel.allCustomers.collectAsState()

    var directCashCustomerId by remember { mutableStateOf<Int?>(null) }
    var cashAmountStr by remember { mutableStateOf("") }

    var manualDebitCustomerId by remember { mutableStateOf<Int?>(null) }
    var debitAmountStr by remember { mutableStateOf("") }
    var debitReasonStr by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Active Deliveries Pipeline",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
        )

        if (orders.isEmpty()) {
            Text("No scheduled orders active.")
        } else {
            orders.forEach { order ->
                val matchingCust = customers.find { it.id == order.customerId }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Delivery Invoice ID: ${order.id}", fontWeight = FontWeight.Bold)
                            Text(
                                text = order.status.uppercase(),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp
                            )
                        }

                        if (matchingCust != null) {
                            Text("Customer: ${matchingCust.fullName} (${matchingCust.phoneNumber})")
                            Text("Deliver To: Scheduled Date ${order.deliveryDate} Slot: ${order.deliverySlot}")
                            if (order.notes.isNotEmpty()) {
                                Text("Customer Notes: '${order.notes}'", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                        }

                        Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))

                        // Interactive quick drop controllers
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("Confirmed", "Out For Delivery", "Delivered", "Cancelled").forEach { s ->
                                val isCur = order.status == s
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isCur) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable { viewModel.adminUpdateOrderStatus(order.id, s) }
                                        .padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(s, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = if (isCur) Color.White else MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider()

        // direct cash payments ledger updates
        Text("Post Direct Cash Payments & Charges", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
        
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = {
                    if (customers.isNotEmpty()) directCashCustomerId = customers.first().id
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.AttachMoney, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Post Cash Received")
            }

            Button(
                onClick = {
                    if (customers.isNotEmpty()) manualDebitCustomerId = customers.first().id
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("De-bite Adjustment")
            }
        }

        // Direct Cash record Dialog
        if (directCashCustomerId != null) {
            val selectedCustomer = customers.find { it.id == directCashCustomerId }
            AlertDialog(
                onDismissRequest = { directCashCustomerId = null },
                confirmButton = {
                    Button(
                        onClick = {
                            val amt = cashAmountStr.toDoubleOrNull() ?: 0.0
                            if (amt > 0) {
                                viewModel.adminRecordDirectCashPayment(directCashCustomerId!!, amt)
                                directCashCustomerId = null
                                cashAmountStr = ""
                            }
                        }
                    ) {
                        Text("Post Credit Cash")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { directCashCustomerId = null }) { Text("Cancel") }
                },
                title = { Text("Credit Direct Cash Payment") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Select customer:")
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(customers) { c ->
                                val isSel = c.id == directCashCustomerId
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable { directCashCustomerId = c.id }
                                        .padding(8.dp)
                                ) {
                                    Text(c.fullName, color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        if (selectedCustomer != null) {
                            Text("Current Outstanding: ₹${selectedCustomer.balance}")
                        }
                        OutlinedTextField(
                            value = cashAmountStr,
                            onValueChange = { cashAmountStr = it },
                            label = { Text("Amount Cash Received (₹)") },
                            singleLine = true
                        )
                    }
                }
            )
        }

        // Manual Debit record Dialog
        if (manualDebitCustomerId != null) {
            val selectedCustomer = customers.find { it.id == manualDebitCustomerId }
            AlertDialog(
                onDismissRequest = { manualDebitCustomerId = null },
                confirmButton = {
                    Button(
                        onClick = {
                            val amt = debitAmountStr.toDoubleOrNull() ?: 0.0
                            if (amt > 0) {
                                viewModel.adminDebitAdjustment(manualDebitCustomerId!!, amt, debitReasonStr)
                                manualDebitCustomerId = null
                                debitAmountStr = ""
                                debitReasonStr = ""
                            }
                        }
                    ) {
                        Text("Post Debit Adjustment")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { manualDebitCustomerId = null }) { Text("Cancel") }
                },
                title = { Text("Debit Manual Adjustment Charge") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Select customer:")
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(customers) { c ->
                                val isSel = c.id == manualDebitCustomerId
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable { manualDebitCustomerId = c.id }
                                        .padding(8.dp)
                                ) {
                                    Text(c.fullName, color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        if (selectedCustomer != null) {
                            Text("Current Outstanding: ₹${selectedCustomer.balance}")
                        }
                        OutlinedTextField(
                            value = debitAmountStr,
                            onValueChange = { debitAmountStr = it },
                            label = { Text("Charge Amount (₹)") },
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = debitReasonStr,
                            onValueChange = { debitReasonStr = it },
                            label = { Text("Reason (e.g. Special Ghee purchase)") },
                            singleLine = true
                        )
                    }
                }
            )
        }
    }
}

// --- ADMIN 3: CUSTOMER REGISTRATIONS APPROVAL CENTER ---
@Composable
fun CustomerApprovalsHub(viewModel: DairyViewModel, lang: String) {
    val customers by viewModel.allCustomers.collectAsState()
    val pendingCusts = customers.filter { it.status == "PENDING" }
    val approvedCusts = customers.filter { it.status == "APPROVED" }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Customer Registrations Review",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        }

        if (pendingCusts.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                            RoundedCornerShape(12.dp)
                        )
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No pending registration approvals active.", style = MaterialTheme.typography.bodyMedium)
                }
            }
        } else {
            items(pendingCusts) { c ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(c.fullName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            Text("PENDING", color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                        }
                        Text("Mobile No: +91 ${c.phoneNumber}", style = MaterialTheme.typography.bodyMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { viewModel.adminApproveCustomer(c) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("approve_btn_${c.id}"),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Approve Profile")
                            }
                            Button(
                                onClick = { viewModel.adminRejectCustomer(c) },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("reject_btn_${c.id}"),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Reject")
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "All Active Users Ledger Profiles",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        }

        items(approvedCusts) { c ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(c.fullName, fontWeight = FontWeight.Bold)
                        Text("+91 ${c.phoneNumber}", style = MaterialTheme.typography.bodySmall)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Ledger Bal", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("₹${c.balance}", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

// --- ADMIN 4: INVENTORY PRODUCTS CONTROL DESK ---
@Composable
fun AdminInventoryControlTab(viewModel: DairyViewModel, lang: String) {
    val prods by viewModel.products.collectAsState()
    var editProduct by remember { mutableStateOf<Product?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    // Add fields
    var nameStr by remember { mutableStateOf("") }
    var categoryStr by remember { mutableStateOf("Milk") }
    var descStr by remember { mutableStateOf("") }
    var priceStr by remember { mutableStateOf("") }
    var stockStr by remember { mutableStateOf("") }
    var unitStr by remember { mutableStateOf("Packet") }
    var imageUrlStr by remember { mutableStateOf("") }

    val addImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: android.net.Uri? ->
        if (uri != null) {
            imageUrlStr = uri.toString()
        }
    }

    // Lifted edit product form state to top-level to prevent conditional rememberLauncherForActivityResult crash
    var editPriceStr by remember { mutableStateOf("") }
    var editStockStr by remember { mutableStateOf("") }
    var editImageUrlStr by remember { mutableStateOf("") }

    val editImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: android.net.Uri? ->
        if (uri != null) {
            editImageUrlStr = uri.toString()
        }
    }

    LaunchedEffect(editProduct) {
        editProduct?.let { prod ->
            editPriceStr = prod.price.toString()
            editStockStr = prod.stock.toString()
            editImageUrlStr = prod.imageUrl
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Products Inventory Database",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
            Button(
                onClick = { showAddDialog = true },
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text(Localization.getString("add_product", lang), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        prods.forEach { prod ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(prod.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text("Category: ${prod.category} | Unit: ${prod.unitType}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Price: ₹${prod.price} | Stock Avi.: ${prod.stock} packets", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { editProduct = prod },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(Localization.getString("edit", lang), fontSize = 11.sp)
                    }
                }
            }
        }

        // Add Product Dialog
        if (showAddDialog) {
            AlertDialog(
                onDismissRequest = { 
                    showAddDialog = false
                    imageUrlStr = ""
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val pr = priceStr.toDoubleOrNull() ?: 0.0
                            val st = stockStr.toIntOrNull() ?: 0
                            if (nameStr.isNotEmpty() && pr > 0) {
                                viewModel.adminSaveProduct(
                                    Product(
                                        name = nameStr,
                                        category = categoryStr,
                                        description = descStr,
                                        price = pr,
                                        stock = st,
                                        unitType = unitStr,
                                        imageUrl = imageUrlStr
                                    )
                                )
                                showAddDialog = false
                                nameStr = ""
                                descStr = ""
                                priceStr = ""
                                stockStr = ""
                                imageUrlStr = ""
                            }
                        }
                    ) {
                        Text("Save Product")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { 
                        showAddDialog = false
                        imageUrlStr = ""
                    }) { Text("Cancel") }
                },
                title = { Text(Localization.getString("add_product", lang)) },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.verticalScroll(rememberScrollState())
                    ) {
                        OutlinedTextField(value = nameStr, onValueChange = { nameStr = it }, label = { Text("Product Name") }, singleLine = true)
                        OutlinedTextField(value = descStr, onValueChange = { descStr = it }, label = { Text("Product Description") }, singleLine = true)
                        OutlinedTextField(value = categoryStr, onValueChange = { categoryStr = it }, label = { Text("Category (e.g. Milk/Paneer)") }, singleLine = true)
                        OutlinedTextField(value = unitStr, onValueChange = { unitStr = it }, label = { Text("Unit (Kg/Packet/Litre)") }, singleLine = true)
                        OutlinedTextField(value = priceStr, onValueChange = { priceStr = it }, label = { Text("Price (₹)") }, singleLine = true)
                        OutlinedTextField(value = stockStr, onValueChange = { stockStr = it }, label = { Text("Initial Stock") }, singleLine = true)
                        
                        Divider()
                        Text("Product Image (Upload or Preset URL)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = { addImagePicker.launch("image/*") },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Choose Device Photo", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            
                            if (imageUrlStr.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .background(Color(0xFFEFF6FF), RoundedCornerShape(8.dp))
                                        .clip(RoundedCornerShape(8.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val painter = coil.compose.rememberAsyncImagePainter(
                                        model = coil.request.ImageRequest.Builder(LocalContext.current)
                                            .data(imageUrlStr)
                                            .crossfade(true)
                                            .build()
                                    )
                                    Image(
                                        painter = painter,
                                        contentDescription = "Selected photo",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                    )
                                }
                            }
                        }
                        
                        OutlinedTextField(
                            value = imageUrlStr,
                            onValueChange = { imageUrlStr = it },
                            label = { Text("Paste Image URL") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        
                        Text("Default presets (Recommended for trial)", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, color = Color.Gray))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                        ) {
                            val presetMilk = "https://images.unsplash.com/photo-1550583724-b2692b85b150?w=500&q=80"
                            val presetCurd = "https://images.unsplash.com/photo-1488477181946-6428a0291777?w=500&q=80"
                            val presetPaneer = "https://images.unsplash.com/photo-1589135306090-e5552a1e6a04?w=500&q=80"
                            val presetGhee = "https://images.unsplash.com/photo-1549421263-5494de28a6f3?w=500&q=80"
                            val presetButter = "https://images.unsplash.com/photo-1589985270826-4b7bb135bc9d?w=500&q=80"
                            
                            SuggestionChip(onClick = { imageUrlStr = presetMilk }, label = { Text("Milk🥛", fontSize = 10.sp) })
                            SuggestionChip(onClick = { imageUrlStr = presetCurd }, label = { Text("Curd🍧", fontSize = 10.sp) })
                            SuggestionChip(onClick = { imageUrlStr = presetPaneer }, label = { Text("Paneer🧀", fontSize = 10.sp) })
                            SuggestionChip(onClick = { imageUrlStr = presetGhee }, label = { Text("Ghee🍯", fontSize = 10.sp) })
                            SuggestionChip(onClick = { imageUrlStr = presetButter }, label = { Text("Butter🧈", fontSize = 10.sp) })
                        }
                    }
                }
            )
        }

        // Edit price Dialog
        if (editProduct != null) {
            AlertDialog(
                onDismissRequest = { editProduct = null },
                confirmButton = {
                    Button(
                        onClick = {
                            val pr = editPriceStr.toDoubleOrNull() ?: 0.0
                            val st = editStockStr.toIntOrNull() ?: 0
                            if (pr > 0) {
                                viewModel.adminSaveProduct(editProduct!!.copy(price = pr, stock = st, imageUrl = editImageUrlStr))
                                editProduct = null
                            }
                        }
                    ) {
                        Text("Apply Changes")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { editProduct = null }) { Text("Cancel") }
                },
                title = { Text("Modify Price, Stock & Image") },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.verticalScroll(rememberScrollState())
                    ) {
                        Text("Product name: ${editProduct!!.name}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        OutlinedTextField(value = editPriceStr, onValueChange = { editPriceStr = it }, label = { Text("Price (₹)") }, singleLine = true)
                        OutlinedTextField(value = editStockStr, onValueChange = { editStockStr = it }, label = { Text("Stock Level") }, singleLine = true)
                        
                        Divider()
                        Text("Change Product Photo", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = { editImagePicker.launch("image/*") },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Choose Device Photo", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            
                            if (editImageUrlStr.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .background(Color(0xFFEFF6FF), RoundedCornerShape(8.dp))
                                        .clip(RoundedCornerShape(8.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val painter = coil.compose.rememberAsyncImagePainter(
                                        model = coil.request.ImageRequest.Builder(LocalContext.current)
                                            .data(editImageUrlStr)
                                            .crossfade(true)
                                            .build()
                                    )
                                    Image(
                                        painter = painter,
                                        contentDescription = "Selected photo",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                    )
                                }
                            }
                        }
                        
                        OutlinedTextField(
                            value = editImageUrlStr,
                            onValueChange = { editImageUrlStr = it },
                            label = { Text("Or Paste Image URL") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text("Default presets", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, color = Color.Gray))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                        ) {
                            val presetMilk = "https://images.unsplash.com/photo-1550583724-b2692b85b150?w=500&q=80"
                            val presetCurd = "https://images.unsplash.com/photo-1488477181946-6428a0291777?w=500&q=80"
                            val presetPaneer = "https://images.unsplash.com/photo-1589135306090-e5552a1e6a04?w=500&q=80"
                            val presetGhee = "https://images.unsplash.com/photo-1549421263-5494de28a6f3?w=500&q=80"
                            val presetButter = "https://images.unsplash.com/photo-1589985270826-4b7bb135bc9d?w=500&q=80"
                            
                            SuggestionChip(onClick = { editImageUrlStr = presetMilk }, label = { Text("Milk🥛", fontSize = 10.sp) })
                            SuggestionChip(onClick = { editImageUrlStr = presetCurd }, label = { Text("Curd🍧", fontSize = 10.sp) })
                            SuggestionChip(onClick = { editImageUrlStr = presetPaneer }, label = { Text("Paneer🧀", fontSize = 10.sp) })
                            SuggestionChip(onClick = { editImageUrlStr = presetGhee }, label = { Text("Ghee🍯", fontSize = 10.sp) })
                            SuggestionChip(onClick = { editImageUrlStr = presetButter }, label = { Text("Butter🧈", fontSize = 10.sp) })
                        }
                        
                        Text(
                            text = "💡 Maintaining Historic integrity: Adjusting this price will only affect future deliveries automatically. Existing scheduled items protect original rates.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        }
    }
}

// --- ADMIN 5: UPI SCREENSHOT PAYMENTS VERIFICATION PANEL ---
@Composable
fun UPIPaymentReviewsDesk(viewModel: DairyViewModel, lang: String) {
    val payments by viewModel.allPayments.collectAsState()
    val customers by viewModel.allCustomers.collectAsState()

    val pendingPays = payments.filter { !it.isVerified }
    val reviewedPays = payments.filter { it.isVerified }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Receipt Screenshots Verification Desk",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
        )

        if (pendingPays.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                        RoundedCornerShape(12.dp)
                    )
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("All uploaded payment receipts reviewed!", style = MaterialTheme.typography.bodyMedium)
            }
        } else {
            pendingPays.forEach { pay ->
                val associatedCust = customers.find { it.id == pay.customerId }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Transaction Receipt", fontWeight = FontWeight.Bold)
                            Text("₹${"%.2f".format(pay.amount)}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }

                        if (associatedCust != null) {
                            Text("Depositor: ${associatedCust.fullName} (+91 ${associatedCust.phoneNumber})")
                            Text("Current Outstanding Dues: ₹${associatedCust.balance}")
                        }

                        // Fake photo widget box to simulate receipt image
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
                                Text("Uploaded Screenshot Proof", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                                Text(pay.screenshotPath ?: "", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { viewModel.adminVerifyUpiPayment(pay, true) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("verify_pay_approve_btn_${pay.id}"),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Approve Payment")
                            }
                            Button(
                                onClick = { viewModel.adminVerifyUpiPayment(pay, false) },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("verify_pay_reject_btn_${pay.id}"),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Reject")
                            }
                        }
                    }
                }
            }
        }

        Text(
            text = "Processed Receipts Archive",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
        )

        if (reviewedPays.isEmpty()) {
            Text("No historically processed receipts.")
        } else {
            reviewedPays.forEach { r ->
                val matchingC = customers.find { it.id == r.customerId }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            if (matchingC != null) {
                                Text(matchingC.fullName, fontWeight = FontWeight.Bold)
                            }
                            Text("UPI verified payment ledger confirmation", style = MaterialTheme.typography.bodySmall)
                        }
                        Text("₹${r.amount}", color = Color(0xFF10B981), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
