package app.tgcompose.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
private fun AuthScaffold(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit,
) {
    // Scrollable (landscape / small height / keyboard), width capped on
    // tablets, insets respected for edge-to-edge.
    Box(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
    Column(
        modifier = Modifier
            .widthIn(max = 480.dp)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.AutoMirrored.Filled.Send, contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(48.dp),
            )
        }
        Spacer(Modifier.height(24.dp))
        Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(
            subtitle, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(32.dp))
        content()
    }
    }
}

@Composable
private fun AuthError(error: String?) {
    if (!error.isNullOrBlank()) {
        Spacer(Modifier.height(12.dp))
        Text(
            error,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * First-run setup for real mode: the user pastes their OWN
 * api_id/api_hash from my.telegram.org. Stored locally only.
 */
@Composable
fun ApiSetupScreen(
    error: String? = null,
    onSave: (apiId: Int, apiHash: String) -> Unit,
    onUseDemo: () -> Unit,
) {
    var apiId by remember { mutableStateOf("") }
    var apiHash by remember { mutableStateOf("") }
    AuthScaffold(
        title = "接入真实 Telegram",
        subtitle = "真实模式通过 TDLib 登录你的账号。\n" +
            "请填入你自己的 api_id / api_hash\n" +
            "（在 my.telegram.org → API development tools 申请），\n" +
            "只保存在本机，不会上传或写进代码。",
    ) {
        OutlinedTextField(
            value = apiId,
            onValueChange = { apiId = it.filter { c -> c.isDigit() } },
            label = { Text("api_id（数字）") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = apiHash, onValueChange = { apiHash = it.trim() },
            label = { Text("api_hash") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth(),
        )
        AuthError(error)
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = { apiId.toIntOrNull()?.let { onSave(it, apiHash) } },
            enabled = apiId.toIntOrNull() != null && apiHash.length >= 16,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        ) { Text("保存并继续") }
        Spacer(Modifier.height(12.dp))
        TextButton(onClick = onUseDemo) { Text("先用演示模式看看") }
    }
}

@Composable
fun PhoneScreen(
    onSubmit: (String) -> Unit,
    error: String? = null,
    realMode: Boolean = false,
    onToggleMode: () -> Unit = {},
    onEditApi: () -> Unit = {},
) {
    var countryCode by remember { mutableStateOf("+852") }
    var number by remember { mutableStateOf("") }
    AuthScaffold(
        title = "TG Compose",
        subtitle = if (realMode) {
            "第三方 Telegram 客户端（真实模式 · TDLib）\n请输入你的手机号码登录"
        } else {
            "第三方 Telegram 客户端（演示模式）\n请输入你的手机号码登录"
        },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = countryCode, onValueChange = { countryCode = it },
                label = { Text("区号") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = number, onValueChange = { number = it.filter { c -> c.isDigit() } },
                label = { Text("手机号码") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.weight(2.2f),
            )
        }
        AuthError(error)
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = { onSubmit("$countryCode$number") },
            enabled = number.length >= 5,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        ) { Text("下一步") }
        Spacer(Modifier.height(12.dp))
        if (realMode) {
            TextButton(onClick = onToggleMode) { Text("切换到演示模式") }
            TextButton(onClick = onEditApi) { Text("修改 api_id / api_hash") }
            Text(
                "验证码会发送到你已登录的 Telegram 设备或短信。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        } else {
            TextButton(onClick = { onSubmit("+85290000000") }) {
                Text("演示模式：一键进入")
            }
            TextButton(onClick = onToggleMode) { Text("切换到真实模式（TDLib 登录）") }
            Text(
                "演示模式不会连接真实 Telegram，数据都是假的。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun CodeScreen(
    phoneNumber: String,
    onSubmit: (String) -> Unit,
    error: String? = null,
    realMode: Boolean = false,
) {
    var code by remember { mutableStateOf("") }
    AuthScaffold(
        title = "输入验证码",
        subtitle = if (realMode) {
            "验证码已发送到 $phoneNumber\n（也可能在你已登录的 Telegram 设备上）"
        } else {
            "验证码已发送到 $phoneNumber\n（演示模式：任意 5 位数字；输入 00000 体验两步验证）"
        },
    ) {
        OutlinedTextField(
            value = code,
            onValueChange = { code = it.filter { c -> c.isDigit() }.take(6) },
            label = { Text("验证码") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            modifier = Modifier.fillMaxWidth(),
        )
        AuthError(error)
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = { onSubmit(code) },
            enabled = code.length >= 5,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        ) { Text("验证") }
    }
}

@Composable
fun PasswordScreen(
    onSubmit: (String) -> Unit,
    error: String? = null,
    hint: String? = null,
    realMode: Boolean = false,
) {
    var password by remember { mutableStateOf("") }
    AuthScaffold(
        title = "两步验证",
        subtitle = buildString {
            append("你的账号开启了两步验证，请输入云端密码")
            if (!hint.isNullOrBlank()) append("\n提示：$hint")
            if (!realMode) append("\n（演示模式：任意输入）")
        },
    ) {
        OutlinedTextField(
            value = password, onValueChange = { password = it },
            label = { Text("密码") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth(),
        )
        AuthError(error)
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = { onSubmit(password) },
            enabled = password.isNotEmpty(),
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        ) { Text("登录") }
    }
}

@Composable
fun RegisterScreen(
    onSubmit: (firstName: String, lastName: String) -> Unit,
    error: String? = null,
) {
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    AuthScaffold(
        title = "创建账号",
        subtitle = "这个号码还没有 Telegram 账号，\n请输入你的名字完成注册",
    ) {
        OutlinedTextField(
            value = firstName, onValueChange = { firstName = it },
            label = { Text("名字") }, singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = lastName, onValueChange = { lastName = it },
            label = { Text("姓氏（可选）") }, singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        AuthError(error)
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = { onSubmit(firstName, lastName) },
            enabled = firstName.isNotBlank(),
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        ) { Text("注册") }
    }
}


@androidx.compose.ui.tooling.preview.Preview(name = "Login 360x640", widthDp = 360, heightDp = 640)
@androidx.compose.ui.tooling.preview.Preview(name = "Login 393x873", widthDp = 393, heightDp = 873)
@androidx.compose.ui.tooling.preview.Preview(name = "Login 412x915", widthDp = 412, heightDp = 915)
@androidx.compose.ui.tooling.preview.Preview(name = "Login 800x1280", widthDp = 800, heightDp = 1280)
@Composable
private fun PhoneScreenPreview() {
    app.tgcompose.ui.theme.TGComposeTheme {
        PhoneScreen(onSubmit = {})
    }
}
