package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SystemUpdateAlt
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.example.data.model.AiProviderConfig
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.ui.text.input.VisualTransformation
import com.example.data.model.AiModelStatus
import com.example.data.model.AiProviderType
import com.example.R
import com.example.data.model.JiHuConfig
import com.example.data.model.UpdateCheckState
import com.example.notifications.AlertNotificationHelper
import com.example.ui.components.AiProviderLogo
import com.example.ui.components.FirebaseNoticeBanner
import com.example.ui.components.ObsidianCard
import com.example.ui.components.SectionLogoBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.CoralBear
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.SlateBlueContainer
import com.example.ui.theme.SlateBlueInfo

@Composable
fun SettingsScreen(
    installedVersionName: String,
    installedVersionCode: Int,
    jiHuConfig: JiHuConfig,
    updateState: UpdateCheckState,
    onSaveJiHuConfig: (String, String, Boolean) -> Unit,
    onCheckJiHuUpdates: (JiHuConfig) -> Unit,
    onTestAlert: (Context) -> Boolean = { false },
    onScanAlerts: (Context) -> Int = { 0 },
    onOpenHistory: () -> Unit,
    onOpenRisk: () -> Unit,
    aiConfig: AiProviderConfig = AiProviderConfig(),
    aiModelStatuses: List<AiModelStatus> = emptyList(),
    aiModelsLoading: Boolean = false,
    aiProbeRunning: Boolean = false,
    aiStatusMessage: String? = null,
    onSaveAiConfig: (AiProviderConfig) -> Unit = {},
    onLoadAiModels: (AiProviderConfig, Boolean) -> Unit = { _, _ -> },
    onProbeAiModels: (AiProviderConfig) -> Unit = {}
) {
    val context = LocalContext.current
    var instanceUrl by remember(jiHuConfig.instanceUrl) { mutableStateOf(jiHuConfig.instanceUrl) }
    var projectPath by remember(jiHuConfig.projectPath) { mutableStateOf(jiHuConfig.projectPath) }
    var autoCheck by remember(jiHuConfig.autoCheckOnStart) { mutableStateOf(jiHuConfig.autoCheckOnStart) }
    var notifEnabled by remember { mutableStateOf(AlertNotificationHelper.hasNotificationPermission(context)) }
    var aiEnabled by remember(aiConfig.geminiEnabled) { mutableStateOf(aiConfig.geminiEnabled) }
    var aiProvider by remember(aiConfig.providerType) { mutableStateOf(aiConfig.providerType) }
    var aiBaseUrl by remember(aiConfig.baseUrl) { mutableStateOf(aiConfig.baseUrl) }
    var aiApiKey by remember(aiConfig.apiKey) { mutableStateOf(aiConfig.apiKey) }
    var aiKeyVisible by remember { mutableStateOf(false) }
    var aiModel by remember(aiConfig.modelName) { mutableStateOf(aiConfig.modelName) }
    var aiAutoFailover by remember(aiConfig.autoFailover) { mutableStateOf(aiConfig.autoFailover) }
    var aiShowReasoning by remember(aiConfig.showReasoningTrace) { mutableStateOf(aiConfig.showReasoningTrace) }

    fun currentDraftAiConfig(): AiProviderConfig = AiProviderConfig(
        geminiEnabled = aiEnabled,
        providerType = aiProvider,
        baseUrl = aiBaseUrl.trim().ifBlank { aiProvider.defaultBaseUrl },
        apiKey = aiApiKey.trim(),
        modelName = aiModel.trim().ifBlank { aiConfig.availableModels.firstOrNull() ?: aiProvider.defaultModels.first() },
        availableModels = if (aiProvider == aiConfig.providerType) aiConfig.availableModels else aiProvider.defaultModels,
        autoFailover = aiAutoFailover,
        temperature = aiConfig.temperature,
        showReasoningTrace = aiShowReasoning
    )

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifEnabled = granted
        if (granted) {
            onTestAlert(context)
            Toast.makeText(context, "Alertas locales activadas", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Permiso denegado en el sistema", Toast.LENGTH_SHORT).show()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionLogoBadge(icon = Icons.Default.Settings, accent = AmberPrimary, size = 38.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Ajustes y Conexiones",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Versión instalada: v$installedVersionName (build $installedVersionCode)",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = AmberPrimary
                    )
                }
            }
        }

        // Local Push Alerts Card
        item {
            ObsidianCard(
                borderColor = if (notifEnabled) EmeraldBull.copy(alpha = 0.45f) else AmberPrimary.copy(alpha = 0.45f),
                modifier = Modifier.testTag("settings_alerts_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionLogoBadge(
                        icon = Icons.Default.NotificationsActive,
                        accent = if (notifEnabled) EmeraldBull else AmberPrimary,
                        size = 36.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Alertas de Noticias y Precios",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Notificaciones locales cuando se detectan catalizadores o movimientos relevantes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    StatusPill(
                        text = if (notifEnabled) "Activas" else "Pendiente",
                        color = if (notifEnabled) EmeraldBull else AmberPrimary,
                        containerColor = if (notifEnabled) EmeraldContainer else AmberContainer
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !AlertNotificationHelper.hasNotificationPermission(context)
                            ) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                val sent = onTestAlert(context)
                                Toast.makeText(
                                    context,
                                    if (sent) "Alerta de prueba enviada" else "Habilita notificaciones en Ajustes del teléfono",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("test_alert_button")
                    ) {
                        Text("Alerta prueba", maxLines = 1, softWrap = false)
                    }
                    Button(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !AlertNotificationHelper.hasNotificationPermission(context)
                            ) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                val count = onScanAlerts(context)
                                Toast.makeText(context, "$count alerta(s) enviadas", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AmberPrimary, contentColor = Color(0xFF1A1100)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("scan_alerts_button")
                    ) {
                        Text("Escanear hoy", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                }
            }
        }

        // PROMINENT JiHu (GitLab CN) In-App Updater Card
        item {
            ObsidianCard(
                borderColor = AmberPrimary.copy(alpha = 0.55f),
                glowColor = AmberPrimary,
                modifier = Modifier.testTag("jihu_updater_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.SystemUpdateAlt,
                        contentDescription = "Actualizaciones desde JiHu",
                        tint = AmberPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.jihu_section_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    StatusPill(
                        text = "v$installedVersionName",
                        color = AmberPrimary,
                        containerColor = AmberContainer
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Conecta tu repositorio en JiHu (API v4 de Releases de GitLab) para detectar nuevas versiones y notas de cambios desde dentro de la app.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = instanceUrl,
                    onValueChange = { instanceUrl = it },
                    label = { Text("URL de instancia JiHu") },
                    placeholder = { Text("https://jihulab.com") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = ObsidianSurfaceElevated,
                        unfocusedContainerColor = ObsidianSurfaceElevated,
                        focusedBorderColor = AmberPrimary,
                        unfocusedBorderColor = ObsidianBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("jihu_url_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = projectPath,
                    onValueChange = { projectPath = it },
                    label = { Text("Ruta del proyecto (usuario/repositorio)") },
                    placeholder = { Text("mi-usuario/trading-intelligence") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = ObsidianSurfaceElevated,
                        unfocusedContainerColor = ObsidianSurfaceElevated,
                        focusedBorderColor = AmberPrimary,
                        unfocusedBorderColor = ObsidianBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("jihu_project_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Comprobar al iniciar la app",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = autoCheck,
                        onCheckedChange = {
                            autoCheck = it
                            onSaveJiHuConfig(instanceUrl, projectPath, it)
                        },
                        colors = SwitchDefaults.colors(checkedTrackColor = AmberPrimary)
                    )
                }
                Text(
                    text = "Última comprobación: ${jiHuConfig.lastCheckedAt}" +
                        if (jiHuConfig.lastKnownTag.isNotBlank()) " · Último tag: ${jiHuConfig.lastKnownTag}" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onSaveJiHuConfig(instanceUrl, projectPath, autoCheck) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("jihu_save_button")
                    ) {
                        Text("Guardar", maxLines = 1, softWrap = false)
                    }
                    Button(
                        onClick = {
                            val updated = jiHuConfig.copy(
                                instanceUrl = instanceUrl.trim().trimEnd('/'),
                                projectPath = projectPath.trim().trim('/'),
                                autoCheckOnStart = autoCheck
                            )
                            onSaveJiHuConfig(updated.instanceUrl, updated.projectPath, updated.autoCheckOnStart)
                            onCheckJiHuUpdates(updated)
                        },
                        enabled = updateState !is UpdateCheckState.Checking,
                        colors = ButtonDefaults.buttonColors(containerColor = AmberPrimary, contentColor = Color(0xFF1A1100)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1.35f)
                            .height(48.dp)
                            .testTag("jihu_check_button")
                    ) {
                        if (updateState is UpdateCheckState.Checking) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = Color(0xFF1A1100),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Buscar", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                    }
                }

                // Update Status Result
                Spacer(modifier = Modifier.height(10.dp))
                when (updateState) {
                    is UpdateCheckState.Checking -> {
                        Text(
                            text = stringResource(R.string.jihu_checking),
                            style = MaterialTheme.typography.bodySmall,
                            color = AmberPrimary
                        )
                    }
                    is UpdateCheckState.UpToDate -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldBull, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${stringResource(R.string.jihu_up_to_date)} (${updateState.latestTag})",
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldBull
                            )
                        }
                    }
                    is UpdateCheckState.UpdateAvailable -> {
                        val rel = updateState.release
                        ObsidianCard(borderColor = EmeraldBull.copy(alpha = 0.6f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CloudDownload, contentDescription = null, tint = EmeraldBull, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${stringResource(R.string.jihu_update_available)}: ${rel.tagName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = EmeraldBull
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${rel.name} · ${rel.releasedAt}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = rel.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            val targetUrl = rel.apkDownloadUrl ?: rel.webUrl
                            Button(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)))
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldBull, contentColor = Color(0xFF022112)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("jihu_open_download_button")
                            ) {
                                Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.jihu_open_download), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    is UpdateCheckState.Error -> {
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(Icons.Default.WarningAmber, contentDescription = null, tint = CoralBear, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = updateState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = CoralBear
                            )
                        }
                    }
                    UpdateCheckState.Idle -> {
                        Text(
                            text = "Configura tu ruta de JiHu y pulsa «Buscar actualización».",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.jihu_compliance_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Hub Multi-Proveedor de IA (estilo pasarela: cargar modelos, probar y dejar solo los que funcionan + failover)
        item {
            val isLiveAi = aiEnabled && (aiApiKey.isNotBlank() || aiProvider.allowsAnonymous)
            val statusByModel = remember(aiModelStatuses) { aiModelStatuses.associateBy { it.id } }
            val shownModels = remember(aiProvider, aiConfig.providerType, aiConfig.availableModels) {
                if (aiProvider == aiConfig.providerType) aiConfig.availableModels else aiProvider.defaultModels
            }

            ObsidianCard(
                borderColor = if (isLiveAi) AmberPrimary.copy(alpha = 0.65f) else SlateBlueInfo.copy(alpha = 0.45f),
                glowColor = if (isLiveAi) AmberPrimary else SlateBlueInfo,
                modifier = Modifier.testTag("settings_ai_config_card")
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionLogoBadge(
                        icon = Icons.Default.AutoAwesome,
                        accent = if (isLiveAi) AmberPrimary else SlateBlueInfo,
                        size = 36.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Proveedores de IA y Failover",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Todo se guarda cifrado en este dispositivo.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        text = if (isLiveAi) "LISTO" else "LOCAL",
                        color = if (isLiveAi) EmeraldBull else SlateBlueInfo,
                        containerColor = if (isLiveAi) EmeraldContainer else SlateBlueContainer
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Chips horizontales de proveedores (como la captura)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AiProviderType.entries.forEach { provider ->
                        val selected = aiProvider == provider
                        val dotColor = when (provider) {
                            AiProviderType.GEMINI -> EmeraldBull
                            AiProviderType.OPENROUTER -> AmberPrimary
                            AiProviderType.GROQ -> SlateBlueInfo
                            AiProviderType.OPENCODE_ZEN -> Color(0xFF38BDF8)
                            AiProviderType.CEREBRAS -> CoralBear
                            AiProviderType.NVIDIA -> Color(0xFF84CC16)
                            AiProviderType.CUSTOM -> Color(0xFFA78BFA)
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (selected) ObsidianSurfaceElevated else Color.Transparent)
                                .border(
                                    width = if (selected) 1.4.dp else 1.dp,
                                    color = if (selected) AmberPrimary else ObsidianBorder,
                                    shape = RoundedCornerShape(20.dp)
                                )
                                .clickable {
                                    aiProvider = provider
                                    aiBaseUrl = provider.defaultBaseUrl
                                    aiModel = provider.defaultModels.first()
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AiProviderLogo(providerType = provider, size = 15.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = provider.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) AmberPrimary else MaterialTheme.colorScheme.onSurface,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Encabezado del proveedor activo + switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = aiProvider.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = aiProvider.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = aiEnabled,
                        onCheckedChange = { aiEnabled = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = AmberPrimary)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // API Key con botón mostrar/ocultar
                OutlinedTextField(
                    value = aiApiKey,
                    onValueChange = { aiApiKey = it },
                    label = { Text("API key") },
                    placeholder = { Text(if (aiProvider.allowsAnonymous) "Opcional (modo anónimo)" else "sk-... / AIza...") },
                    singleLine = true,
                    visualTransformation = if (aiKeyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        androidx.compose.material3.IconButton(onClick = { aiKeyVisible = !aiKeyVisible }) {
                            Icon(
                                imageVector = if (aiKeyVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (aiKeyVisible) "Ocultar clave" else "Mostrar clave",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AmberPrimary,
                        unfocusedBorderColor = ObsidianBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(6.dp))

                OutlinedButton(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(aiProvider.signupUrl)))
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(38.dp)
                ) {
                    Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Obtener clave gratis / Docs", style = MaterialTheme.typography.labelMedium)
                }

                Spacer(modifier = Modifier.height(8.dp))

                // URL de la API editable
                OutlinedTextField(
                    value = aiBaseUrl,
                    onValueChange = { aiBaseUrl = it },
                    label = { Text("URL de la API") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AmberPrimary,
                        unfocusedBorderColor = ObsidianBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Botones: Cargar modelos | Probar modelos (solo dejar funcionales)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onLoadAiModels(currentDraftAiConfig(), false) },
                        enabled = !aiModelsLoading && !aiProbeRunning,
                        shape = RoundedCornerShape(11.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    ) {
                        if (aiModelsLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = AmberPrimary)
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Cargar modelos", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }
                    OutlinedButton(
                        onClick = { onProbeAiModels(currentDraftAiConfig()) },
                        enabled = !aiModelsLoading && !aiProbeRunning,
                        shape = RoundedCornerShape(11.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    ) {
                        if (aiProbeRunning) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = EmeraldBull)
                        } else {
                            Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Probar y filtrar", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Botón todo-en-uno: Cargar todas, probarlas y dejar solo las que funcionan
                Button(
                    onClick = { onLoadAiModels(currentDraftAiConfig(), true) },
                    enabled = !aiModelsLoading && !aiProbeRunning,
                    colors = ButtonDefaults.buttonColors(containerColor = AmberPrimary, contentColor = Color(0xFF1A1100)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Text(
                        text = if (aiModelsLoading || aiProbeRunning) "Verificando modelos…" else "Cargar, probar y dejar solo funcionales",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                if (!aiStatusMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = aiStatusMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldBull
                    )
                }

                // Lista de modelos disponibles / verificados
                if (shownModels.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Modelos activos (${shownModels.size}) — toca para elegir principal:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        shownModels.forEach { mId ->
                            val selected = aiModel == mId
                            val st = statusByModel[mId]
                            val badge = when (st?.isWorking) {
                                true -> "✓ ${st.latencyMs ?: 0}ms"
                                false -> "✗"
                                null -> ""
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (selected) AmberPrimary else ObsidianSurfaceElevated)
                                    .border(
                                        1.dp,
                                        when {
                                            selected -> AmberPrimary
                                            st?.isWorking == true -> EmeraldBull.copy(alpha = 0.6f)
                                            st?.isWorking == false -> CoralBear.copy(alpha = 0.5f)
                                            else -> ObsidianBorder
                                        },
                                        RoundedCornerShape(9.dp)
                                    )
                                    .clickable { aiModel = mId }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (badge.isNotEmpty()) "$mId ($badge)" else mId,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) Color(0xFF1A1100) else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Auto-failover (si falla un modelo, brinca al otro)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = aiAutoFailover,
                        onCheckedChange = { aiAutoFailover = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = EmeraldBull)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Mostrar razonamiento paso a paso",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = aiShowReasoning,
                        onCheckedChange = { aiShowReasoning = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = AmberPrimary)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = {
                        val draft = currentDraftAiConfig()
                        onSaveAiConfig(draft)
                        Toast.makeText(
                            context,
                            "Guardado: ${draft.providerType.displayName} · ${draft.modelName}",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Text("Guardar configuración", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        item {
            FirebaseNoticeBanner(text = stringResource(R.string.notice_ai_firebase))
        }

        // Datos y Fuentes (Mockup #12)
        item {
            SettingsInfoCard(
                icon = Icons.Default.Storage,
                iconTint = EmeraldBull,
                title = "Datos y Fuentes",
                subtitle = "Base local Room + catálogo educativo · 9 activos vigilados",
                statusLabel = "Simulación",
                statusColor = EmeraldBull,
                statusBg = EmeraldContainer
            )
        }

        // Bróker / Seguridad (Mockup #12)
        item {
            SettingsInfoCard(
                icon = Icons.Default.Security,
                iconTint = AmberPrimary,
                title = "Seguridad y Ejecución",
                subtitle = "Sin credenciales de bróker · Retiros y dinero real desactivados",
                statusLabel = "Solo Papel",
                statusColor = AmberPrimary,
                statusBg = AmberContainer,
                onClick = onOpenRisk
            )
        }

        // Historial y Calibración Shortcut
        item {
            ObsidianCard(onClick = onOpenHistory) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.History, contentDescription = null, tint = EmeraldBull, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Historial y Calibración", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                        Text("Predicciones registradas y resultados reales", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun SettingsInfoCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    statusLabel: String,
    statusColor: Color,
    statusBg: Color,
    onClick: (() -> Unit)? = null
) {
    ObsidianCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionLogoBadge(icon = icon, accent = iconTint, size = 34.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(modifier = Modifier.width(8.dp))
            StatusPill(text = statusLabel, color = statusColor, containerColor = statusBg)
        }
    }
}
