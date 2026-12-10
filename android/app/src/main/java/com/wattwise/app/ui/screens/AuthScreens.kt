package com.wattwise.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wattwise.app.ui.components.MaroonPrimaryPillButton
import com.wattwise.app.ui.components.WattWiseCard
import com.wattwise.app.ui.components.WattWiseChevronEmblem
import com.wattwise.app.ui.components.WattWiseSubTopBar
import com.wattwise.app.ui.theme.BrandMaroon
import com.wattwise.app.ui.theme.CharcoalInk
import com.wattwise.app.ui.theme.CrispWhite
import com.wattwise.app.ui.theme.MutedTaupe
import com.wattwise.app.ui.theme.SoftBlushBadge
import com.wattwise.app.ui.theme.SoftBlushText
import com.wattwise.app.ui.theme.SoftStone
import com.wattwise.app.ui.theme.WarmAlabaster
import com.wattwise.app.viewmodel.AuthUiState

@Composable
fun WelcomeScreen(
    hasExistingOwner: Boolean,
    onGetStarted: () -> Unit,
    onGoToLogin: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BrandMaroon)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp, vertical = 28.dp)
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Centered white rounded-square icon matching Reference Image 1
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(CrispWhite),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFF7F5F2)),
                    contentAlignment = Alignment.Center
                ) {
                    WattWiseChevronEmblem(
                        modifier = Modifier.size(44.dp),
                        color = BrandMaroon,
                        strokeWidthDp = 4.dp
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = "WattWise",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = CrispWhite
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Boarding house electricity billing, meter scanning, receipts, and room management in one place.",
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 15.sp,
                    lineHeight = 22.sp
                ),
                color = CrispWhite.copy(alpha = 0.88f),
                textAlign = TextAlign.Center
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (hasExistingOwner) {
                Button(
                    onClick = onGoToLogin,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrispWhite,
                        contentColor = CharcoalInk
                    ),
                    contentPadding = PaddingValues(horizontal = 24.dp)
                ) {
                    Text(
                        text = "Sign in to Boarding House",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null
                    )
                }
                OutlinedButton(
                    onClick = onGetStarted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = CircleShape,
                    border = BorderStroke(1.5.dp, CrispWhite.copy(alpha = 0.75f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = CrispWhite
                    ),
                    contentPadding = PaddingValues(horizontal = 24.dp)
                ) {
                    Text(
                        text = "Create New Owner Account",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            } else {
                Button(
                    onClick = onGetStarted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrispWhite,
                        contentColor = CharcoalInk
                    ),
                    contentPadding = PaddingValues(horizontal = 24.dp)
                ) {
                    Text(
                        text = "Let's start",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null
                    )
                }
            }
        }
    }
}

@Composable
fun OwnerAccountSetupScreen(
    authState: AuthUiState,
    onBack: () -> Unit,
    onSubmit: (
        fullName: String,
        identifier: String,
        password: String,
        houseName: String,
        address: String,
        initialRate: String
    ) -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var houseName by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var initialRate by remember { mutableStateOf("12.50") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmAlabaster)
    ) {
        WattWiseSubTopBar(
            title = "Owner Account Setup",
            subtitle = "Stored locally for offline-first access",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (authState.error != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SoftBlushBadge
                ) {
                    Text(
                        text = authState.error,
                        color = SoftBlushText,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            WattWiseCard(containerColor = SoftStone) {
                Text(
                    text = "Owner Profile",
                    style = MaterialTheme.typography.titleMedium,
                    color = CharcoalInk
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Owner Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = identifier,
                    onValueChange = { identifier = it },
                    label = { Text("Username or Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("PIN / Password (min 4 chars)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            WattWiseCard(containerColor = SoftStone) {
                Text(
                    text = "Boarding House & Electricity Rate",
                    style = MaterialTheme.typography.titleMedium,
                    color = CharcoalInk
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = houseName,
                    onValueChange = { houseName = it },
                    label = { Text("Boarding House Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Address (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = initialRate,
                    onValueChange = { initialRate = it },
                    label = { Text("Initial Rate per kWh (₱)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "You can update your rate anytime in Rate Settings without altering old bills.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                    color = MutedTaupe
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (authState.isLoading) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = BrandMaroon)
                }
            } else {
                MaroonPrimaryPillButton(
                    text = "Create Owner Account",
                    onClick = { onSubmit(fullName, identifier, password, houseName, address, initialRate) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun LoginScreen(
    authState: AuthUiState,
    defaultIdentifier: String,
    onBack: () -> Unit,
    onLogin: (identifier: String, password: String) -> Unit,
    onGoToSetup: () -> Unit
) {
    var identifier by remember(defaultIdentifier) { mutableStateOf(defaultIdentifier) }
    var password by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmAlabaster)
    ) {
        WattWiseSubTopBar(
            title = "Owner Login",
            subtitle = "Offline local authentication",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (authState.error != null) {
                Surface(shape = RoundedCornerShape(16.dp), color = SoftBlushBadge) {
                    Text(
                        text = authState.error,
                        color = SoftBlushText,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            WattWiseCard(containerColor = SoftStone) {
                Text(
                    text = "Welcome back",
                    style = MaterialTheme.typography.titleLarge,
                    color = CharcoalInk
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Sign in to manage rooms, record electricity readings, and issue receipts.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedTaupe
                )
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = identifier,
                    onValueChange = { identifier = it },
                    label = { Text("Username or Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("PIN / Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (authState.isLoading) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = BrandMaroon)
                }
            } else {
                MaroonPrimaryPillButton(
                    text = "Sign In",
                    onClick = { onLogin(identifier, password) },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            TextButton(
                onClick = onGoToSetup,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text("Create New Owner Account", color = BrandMaroon)
            }
        }
    }
}
