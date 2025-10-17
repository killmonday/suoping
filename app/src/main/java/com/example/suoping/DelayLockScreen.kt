package com.example.suoping

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DelayLockScreen(
    onBack: () -> Unit,
    onSendResult: (List<Pair<String, Boolean>>) -> Unit
) {
    var minutes by remember { mutableStateOf("") }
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
            text = "延迟锁屏",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(32.dp))

        // 分钟输入框
        OutlinedTextField(
            value = minutes,
            onValueChange = { 
                // 只允许输入数字
                if (it.all { char -> char.isDigit() } || it.isEmpty()) {
                    minutes = it
                }
            },
            label = { Text("请输入延迟分钟数") },
            placeholder = { Text("例如：5") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(24.dp))

        // 发送按钮
        Button(
            onClick = {
                if (minutes.isBlank()) {
                    resultMessage = "请输入延迟分钟数"
                    return@Button
                }

                val minutesValue = minutes.toIntOrNull()
                if (minutesValue == null || minutesValue <= 0) {
                    resultMessage = "请输入有效的分钟数（大于0）"
                    return@Button
                }

                if (!NetworkUtils.isNetworkAvailable(context)) {
                    resultMessage = "网络不可用，请检查WiFi连接"
                    return@Button
                }

                isLoading = true
                resultMessage = "正在发送延迟锁屏命令..."

                scope.launch {
                    try {
                        val results = NetworkUtils.sendDelayLockScreenCommand(context, minutesValue)
                        val successCount = results.count { it.second }
                        val totalCount = results.size
                        
                        resultMessage = "延迟锁屏命令发送完成！成功: $successCount/$totalCount 个设备\n延迟时间: ${minutesValue}分钟"
                        onSendResult(results)
                    } catch (e: Exception) {
                        resultMessage = "发送失败: ${e.message}"
                    } finally {
                        isLoading = false
                    }
                }
            },
            enabled = !isLoading && minutes.isNotBlank(),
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
            text = "注意：此操作将向当前WiFi网络中的所有设备发送延迟锁屏命令\n设备将在指定分钟后自动锁屏",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}
