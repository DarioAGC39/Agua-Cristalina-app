package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.AguaCard
import com.example.ui.components.BrandLogo
import com.example.ui.components.InfoBanner
import com.example.ui.components.LocationPickerMapDialog
import com.example.util.LocationAndRouteUtils
import com.example.ui.theme.BgSky
import com.example.ui.theme.BgSkySoft
import com.example.ui.theme.BorderSky
import com.example.ui.theme.CyanDark
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldBg
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.IndigoNavy
import com.example.ui.theme.RoseBg
import com.example.ui.theme.RoseError
import com.example.ui.theme.Slate600

@Composable
fun AuthScreen(
    needsSetup: Boolean,
    isBusy: Boolean,
    message: String?,
    isError: Boolean,
    onSetupJefe: (fullName: String, username: String, password: String, confirm: String) -> Unit,
    onLogin: (username: String, password: String) -> Unit,
    onRegisterClient: (
        fullName: String,
        phone: String,
        address: String,
        neighborhood: String,
        username: String,
        password: String,
        confirm: String,
        latitude: Double?,
        longitude: Double?
    ) -> Unit,
    onResetWithToken: (token: String, newPass: String, confirm: String) -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var username by remember(needsSetup) { mutableStateOf(if (needsSetup) "jefe" else "") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    var clientRegisterMode by remember { mutableStateOf(false) }
    var clientPhone by remember { mutableStateOf("") }
    var clientAddress by remember { mutableStateOf("") }
    var clientNeighborhood by remember { mutableStateOf("") }
    var clientUsername by remember { mutableStateOf("") }
    var clientLat by remember { mutableStateOf<Double?>(null) }
    var clientLng by remember { mutableStateOf<Double?>(null) }
    var showLocationPicker by remember { mutableStateOf(false) }

    var recoveryMode by remember { mutableStateOf(false) }
    var recoveryToken by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var confirmNewPass by remember { mutableStateOf("") }

    if (showLocationPicker) {
        LocationPickerMapDialog(
            initialLat = clientLat,
            initialLng = clientLng,
            title = "Mi Ubicación de Entrega",
            onDismiss = { showLocationPicker = false },
            onConfirm = { lat, lng ->
                clientLat = lat
                clientLng = lng
                showLocationPicker = false
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(BgSky, Color(0xFFD0ECFA), Color.White)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BrandLogo(compact = false)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.brand_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = Slate600
            )
            Spacer(modifier = Modifier.height(20.dp))

            AguaCard(borderColor = BorderSky) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = BgSkySoft,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = when {
                                    clientRegisterMode -> Icons.Default.PersonAdd
                                    needsSetup -> Icons.Default.Shield
                                    recoveryMode -> Icons.Default.Key
                                    else -> Icons.Default.Lock
                                },
                                contentDescription = null,
                                tint = CyanPrimary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = when {
                                clientRegisterMode -> "Crear Cuenta de Cliente"
                                needsSetup -> stringResource(R.string.setup_title)
                                recoveryMode -> "Restablecer Contraseña"
                                else -> stringResource(R.string.login_title)
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            color = IndigoNavy
                        )
                        Text(
                            text = when {
                                clientRegisterMode -> "Regístrese para pedir botellones, hielo y pacas a domicilio"
                                needsSetup -> "Configure la cuenta principal o cree su cuenta de cliente"
                                recoveryMode -> "Ingrese el código de 15 minutos emitido por el Jefe"
                                else -> "Ingrese sus credenciales para continuar"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate600
                        )
                    }
                }

                if (needsSetup) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = !clientRegisterMode,
                            onClick = { clientRegisterMode = false },
                            label = { Text("Soy Jefe (Planta)") },
                            modifier = Modifier.weight(1f).testTag("setup_mode_jefe_chip")
                        )
                        FilterChip(
                            selected = clientRegisterMode,
                            onClick = { clientRegisterMode = true },
                            label = { Text("Soy Cliente") },
                            modifier = Modifier.weight(1f).testTag("setup_mode_cliente_chip")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (!message.isNullOrBlank()) {
                    InfoBanner(
                        text = message,
                        icon = Icons.Default.Shield,
                        bgColor = if (isError) RoseBg else EmeraldBg,
                        fgColor = if (isError) RoseError else EmeraldOk
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                if (clientRegisterMode) {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Nombre completo") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("client_reg_fullname_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = clientPhone,
                        onValueChange = { clientPhone = it },
                        label = { Text("Teléfono / WhatsApp") },
                        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("client_reg_phone_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = clientAddress,
                        onValueChange = { clientAddress = it },
                        label = { Text("Dirección de entrega (ej: Calle 7 #6-03)") },
                        leadingIcon = { Icon(Icons.Default.Home, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("client_reg_address_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = clientNeighborhood,
                        onValueChange = { clientNeighborhood = it },
                        label = { Text("Barrio / Sector (opcional)") },
                        leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("client_reg_neighborhood_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = clientUsername,
                        onValueChange = { clientUsername = it },
                        label = { Text("Usuario para ingresar (ej: maria.gomez)") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("client_reg_username_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Contraseña (mínimo 8 caracteres)") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "Mostrar contraseña"
                                )
                            }
                        },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("client_reg_password_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it },
                        label = { Text("Confirmar contraseña") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("client_reg_confirm_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { showLocationPicker = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("client_reg_pick_map_button")
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = CyanPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (clientLat != null && clientLng != null) {
                                "Ubicación fijada (${LocationAndRouteUtils.formatCoords(clientLat!!, clientLng!!)})"
                            } else {
                                "Fijar mi ubicación en el mapa (GPS)"
                            },
                            color = if (clientLat != null) EmeraldOk else IndigoNavy,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = {
                            onRegisterClient(
                                fullName,
                                clientPhone,
                                clientAddress,
                                clientNeighborhood,
                                clientUsername,
                                password,
                                confirmPassword,
                                clientLat,
                                clientLng
                            )
                        },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("client_reg_submit_button")
                    ) {
                        if (isBusy) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                        else Text("Registrarme como Cliente", fontWeight = FontWeight.Bold)
                    }
                    if (!needsSetup) {
                        Spacer(modifier = Modifier.height(6.dp))
                        TextButton(
                            onClick = { clientRegisterMode = false },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text("¿Ya tienes cuenta? Iniciar Sesión", color = CyanDark)
                        }
                    }
                } else if (needsSetup) {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Nombre completo del Jefe") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("setup_fullname_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("Usuario (ej: jefe)") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("setup_username_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Contraseña (mínimo 8 caracteres)") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "Mostrar contraseña"
                                )
                            }
                        },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("setup_password_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it },
                        label = { Text("Confirmar contraseña") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("setup_confirm_input")
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { onSetupJefe(fullName, username, password, confirmPassword) },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("setup_submit_button")
                    ) {
                        if (isBusy) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                        else Text("Crear Cuenta Principal e Iniciar", fontWeight = FontWeight.Bold)
                    }
                } else if (recoveryMode) {
                    OutlinedTextField(
                        value = recoveryToken,
                        onValueChange = { recoveryToken = it.uppercase() },
                        label = { Text("Código de recuperación (10 caracteres)") },
                        leadingIcon = { Icon(Icons.Default.Key, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("recovery_token_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = newPass,
                        onValueChange = { newPass = it },
                        label = { Text("Nueva contraseña (mínimo 8 caracteres)") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("recovery_new_password_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = confirmNewPass,
                        onValueChange = { confirmNewPass = it },
                        label = { Text("Confirmar nueva contraseña") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("recovery_confirm_input")
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { onResetWithToken(recoveryToken, newPass, confirmNewPass) },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("recovery_submit_button")
                    ) {
                        Text("Restablecer Contraseña", fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(
                        onClick = { recoveryMode = false },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text("Volver a Inicio de Sesión", color = CyanDark)
                    }
                } else {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("Usuario") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_username_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Contraseña") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "Mostrar contraseña"
                                )
                            }
                        },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_password_input")
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { onLogin(username, password) },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("login_button")
                    ) {
                        if (isBusy) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                        else Text("Ingresar al Sistema", fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    TextButton(
                        onClick = { recoveryMode = true },
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .testTag("open_recovery_button")
                    ) {
                        Text("¿Olvidó su contraseña? Usar código de recuperación", color = CyanDark)
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Text(
                        text = "¿Eres cliente y aún no tienes cuenta?",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate600,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = {
                            clientRegisterMode = true
                            recoveryMode = false
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("open_client_register_button")
                    ) {
                        Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Crear Cuenta de Cliente", fontWeight = FontWeight.Bold, color = IndigoNavy)
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White.copy(alpha = 0.8f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Phone, contentDescription = null, tint = CyanDark, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.company_phone), style = MaterialTheme.typography.bodySmall, color = IndigoNavy, fontWeight = FontWeight.SemiBold)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = CyanDark, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.company_address), style = MaterialTheme.typography.bodySmall, color = Slate600)
                    }
                }
            }
        }
    }
}
