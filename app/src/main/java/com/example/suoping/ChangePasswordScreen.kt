package com.example.suoping

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChangePasswordScreen(
    onBack: () -> Unit,
    onSendResult: (List<Pair<String, Boolean>>) -> Unit
) {
    var password by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var resultMessage by remember { mutableStateOf("") }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // 返回按钮
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Start
        ) {
            Button(
                onClick = onBack,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary
                )
            ) {
                Text("返回")
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // 标题
        Text(
            text = "修改密码",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(32.dp))

        // 密码输入框
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("请输入新密码") },
            placeholder = { Text("输入密码...") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(24.dp))

        // 发送按钮
        Button(
            onClick = {
                if (password.isBlank()) {
                    resultMessage = "请输入密码"
                    return@Button
                }

                if (!NetworkUtils.isNetworkAvailable(context)) {
                    resultMessage = "网络不可用，请检查WiFi连接"
                    return@Button
                }

                isLoading = true
                resultMessage = "正在发送密码修改请求..."

                scope.launch {
                    try {
                        val results = NetworkUtils.sendPasswordCommand(context, password)
                        val successCount = results.count { it.second }
                        val totalCount = results.size
                        
                        // 保存密码历史记录
                        PasswordHistoryManager.addPasswordHistory(context, password)
                        
                        resultMessage = "发送完成！成功: $successCount/$totalCount 个设备\n密码已保存到历史记录"
                        onSendResult(results)
                    } catch (e: Exception) {
                        resultMessage = "发送失败: ${e.message}"
                    } finally {
                        isLoading = false
                    }
                }
            },
            enabled = !isLoading && password.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("发送中...")
            } else {
                Text("发送")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 结果显示
        if (resultMessage.isNotBlank()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Text(
                    text = resultMessage,
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 提示信息
        Text(
            text = "注意：此操作将向当前WiFi网络中的所有设备发送密码修改请求",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}
