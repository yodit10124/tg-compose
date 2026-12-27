package app.tgcompose.ui.screens

import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.tgcompose.data.model.CurrentUser
import app.tgcompose.ui.components.Avatar
import app.tgcompose.ui.theme.AppSettings
import app.tgcompose.ui.theme.ThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    user: CurrentUser,
    settings: AppSettings,
    onSettingsChange: ((AppSettings) -> AppSettings) -> Unit,
    onOpenSaved: () -> Unit,
    onLogOut: () -> Unit,
    realMode: Boolean = false,
    onSwitchMode: (Boolean) -> Unit = {},
    onSaveApi: (Int, String) -> Unit = { _, _ -> },
    bottomContentPadding: Dp = 16.dp,
) {
    var showThemeDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showApiDialog by remember { mutableStateOf(false) }
    val dynamicSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    Scaffold(
        topBar = { TopAppBar(title = { Text("设置", fontWeight = FontWeight.SemiBold) }) }
    ) { padding ->
        // Cap content width on tablets / landscape so rows don't stretch.
        Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            Modifier.widthIn(max = 640.dp).fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomContentPadding),
        ) {
            item {
                Row(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Avatar(title = user.name, size = 64.dp)
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(user.name, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            fontWeight = FontWeight.Bold)
                        Text(
                            listOfNotNull(user.phone, user.username).joinToString(" · "),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        user.bio?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                HorizontalDivider()
            }

            item { SectionTitle("外观") }
            item {
                SwitchRow(
                    icon = Icons.Filled.Palette,
                    title = "动态取色（Material You）",
                    subtitle = if (dynamicSupported) "跟随系统壁纸 / 主题颜色"
                    else "需要 Android 12 或以上，当前设备使用内置配色",
                    checked = settings.dynamicColor && dynamicSupported,
                    enabled = dynamicSupported,
                    onCheckedChange = { on ->
                        onSettingsChange { it.copy(dynamicColor = on) }
                    },
                )
                SwitchRow(
                    icon = Icons.Filled.Opacity,
                    title = "玻璃透明",
                    subtitle = if (settings.glassTransparency)
                        "底栏和聊天输入栏为半透明液态玻璃（毛玻璃模糊）"
                    else "底栏和聊天输入栏为不透明实色（默认关闭）",
                    checked = settings.glassTransparency,
                    enabled = true,
                    onCheckedChange = { on ->
                        onSettingsChange { it.copy(glassTransparency = on) }
                    },
                )
                SettingsRow(
                    icon = Icons.Filled.DarkMode,
                    title = "主题模式",
                    subtitle = settings.themeMode.label,
                    onClick = { showThemeDialog = true },
                )
                HorizontalDivider()
            }

            item { SectionTitle("后端") }
            item {
                SwitchRow(
                    icon = Icons.Filled.Devices,
                    title = "真实模式（TDLib）",
                    subtitle = if (realMode) "已连接真实 Telegram"
                    else "当前为演示模式，数据都是假的",
                    checked = realMode,
                    enabled = true,
                    onCheckedChange = onSwitchMode,
                )
                SettingsRow(
                    Icons.Filled.Lock, "api_id / api_hash",
                    "你自己的凭据，只保存在本机",
                ) { showApiDialog = true }
                HorizontalDivider()
            }

            item { SectionTitle("账号") }
            item {
                SettingsRow(Icons.Filled.Person, "编辑资料", user.username ?: "") {}
                SettingsRow(Icons.Filled.Bookmark, "收藏夹", "把消息发给自己", onClick = onOpenSaved)
                SettingsRow(Icons.Filled.Devices, "设备", "已登录的设备") {}
                HorizontalDivider()
            }

            item { SectionTitle("通用") }
            item {
                SettingsRow(Icons.Filled.Notifications, "通知和声音", "消息、群组、频道") {}
                SettingsRow(Icons.Filled.Lock, "隐私和安全", "两步验证、黑名单、密码锁") {}
                SettingsRow(Icons.Filled.Storage, "数据和存储", "流量用量、自动下载、缓存") {}
                SettingsRow(Icons.Filled.Language, "语言", "简体中文") {}
                SettingsRow(Icons.Filled.Help, "帮助", "常见问题、联系支持") {}
                HorizontalDivider()
            }

            item {
                SettingsRow(
                    icon = Icons.Filled.Logout, title = "退出登录", subtitle = "",
                    danger = true, onClick = { showLogoutDialog = true },
                )
                Text(
                    "TG Compose 0.4.1 · 第三方客户端（" + (if (realMode) "真实模式 · TDLib" else "演示模式") + "）",
                    Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        }
    }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = { Text("主题模式") },
            text = {
                Column {
                    ThemeMode.entries.forEach { mode ->
                        Row(
                            Modifier.fillMaxWidth()
                                .clickable {
                                    onSettingsChange { it.copy(themeMode = mode) }
                                    showThemeDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = settings.themeMode == mode,
                                onClick = {
                                    onSettingsChange { it.copy(themeMode = mode) }
                                    showThemeDialog = false
                                },
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(mode.label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) { Text("取消") }
            },
        )
    }

    if (showApiDialog) {
        var apiId by remember { mutableStateOf("") }
        var apiHash by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showApiDialog = false },
            title = { Text("api_id / api_hash") },
            text = {
                Column {
                    Text(
                        "在 my.telegram.org → API development tools 申请你自己的凭据。" +
                            "只保存在本机；已登录时修改需重启 App 生效。",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Spacer(Modifier.size(12.dp))
                    OutlinedTextField(
                        value = apiId,
                        onValueChange = { apiId = it.filter { c -> c.isDigit() } },
                        label = { Text("api_id（数字）") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                        ),
                    )
                    Spacer(Modifier.size(12.dp))
                    OutlinedTextField(
                        value = apiHash, onValueChange = { apiHash = it.trim() },
                        label = { Text("api_hash") }, singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                        ),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = apiId.toIntOrNull() != null && apiHash.length >= 16,
                    onClick = {
                        apiId.toIntOrNull()?.let { onSaveApi(it, apiHash) }
                        showApiDialog = false
                    },
                ) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = { showApiDialog = false }) { Text("取消") }
            },
        )
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("退出登录？") },
            text = { Text("退出后需要重新输入手机号和验证码。") },
            confirmButton = {
                TextButton(onClick = { showLogoutDialog = false; onLogOut() }) {
                    Text("退出", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) { Text("取消") }
            },
        )
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        title, fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
    )
}

@Composable
private fun SettingsRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon, contentDescription = null,
            tint = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.size(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge,
                color = if (danger) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurface)
            if (subtitle.isNotEmpty()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun SwitchRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.size(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}
