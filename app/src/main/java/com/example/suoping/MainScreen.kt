package com.example.suoping

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable
fun MainScreen(
    onNavigateToChangePassword: () -> Unit,
    onNavigateToDelayLock: () -> Unit,
    onNavigateToPasswordHistory: () -> Unit
) {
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
        // 应用标题
        Text(
            text = "设备控制",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 48.dp)
        )

        // 锁屏按钮
        Button(
            onClick = {
                if (!NetworkUtils.isNetworkAvailable(context)) {
                    resultMessage = "网络不可用，请检查WiFi连接"
                    return@Button
                }

                isLoading = true
                resultMessage = "正在发送锁屏命令..."

                scope.launch {
                    try {
                        val results = NetworkUtils.sendLockScreenCommand(context)
                        val successCount = results.count { it.second }
                        val totalCount = results.size
                        
                        resultMessage = "锁屏命令发送完成！成功: $successCount/$totalCount 个设备"
                    } catch (e: Exception) {
                        resultMessage = "发送失败: ${e.message}"
                    } finally {
                        isLoading = false
                    }
                }
            },
            enabled = !isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary
            )
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("发送中...", style = MaterialTheme.typography.titleMedium)
            } else {
                Text("锁屏", style = MaterialTheme.typography.titleMedium)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 解锁按钮
        Button(
            onClick = {
                if (!NetworkUtils.isNetworkAvailable(context)) {
                    resultMessage = "网络不可用，请检查WiFi连接"
                    return@Button
                }

                isLoading = true
                resultMessage = "正在发送解锁命令..."

                scope.launch {
                    try {
                        val results = NetworkUtils.sendUnlockCommand(context)
                        val successCount = results.count { it.second }
                        val totalCount = results.size
                        
                        resultMessage = "解锁命令发送完成！成功: $successCount/$totalCount 个设备"
                    } catch (e: Exception) {
                        resultMessage = "发送失败: ${e.message}"
                    } finally {
                        isLoading = false
                    }
                }
            },
            enabled = !isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondary
            )
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = MaterialTheme.colorScheme.onSecondary,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("发送中...", style = MaterialTheme.typography.titleMedium)
            } else {
                Text("解锁", style = MaterialTheme.typography.titleMedium)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 修改密码按钮
        Button(
            onClick = onNavigateToChangePassword,
            enabled = !isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondary
            )
        ) {
            Text("修改密码", style = MaterialTheme.typography.titleMedium)
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 延迟锁屏按钮
        Button(
            onClick = onNavigateToDelayLock,
            enabled = !isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.tertiary
            )
        ) {
            Text("设置多少分钟后锁屏", style = MaterialTheme.typography.titleMedium)
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 查看历史密码按钮
        Button(
            onClick = onNavigateToPasswordHistory,
            enabled = !isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Text("查看历史修改的密码", style = MaterialTheme.typography.bodyMedium)
        }

        Spacer(modifier = Modifier.height(32.dp))

        // 结果显示
        if (resultMessage.isNotBlank()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Text(
                    text = resultMessage,
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // 网络状态和IP段信息显示
        val networkStatus = if (NetworkUtils.isNetworkAvailable(context)) {
            "已连接到网络"
        } else {
            "网络不可用"
        }
        
        val ipSubnetInfo = NetworkUtils.getLocalCSubnetInfo(context)
        
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "网络状态",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = networkStatus,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (NetworkUtils.isNetworkAvailable(context)) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.error
                    }
                )
                
                Spacer(modifier = Modifier.height(12.dp))
                
                Text(
                    text = "目标IP段",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = ipSubnetInfo,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 使用说明
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "使用说明",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Text(
                    text = "• 锁屏：向网络中的所有设备发送锁屏命令\n" +
                           "• 解锁：向网络中的所有设备发送解锁命令\n" +
                           "• 修改密码：进入密码修改界面\n" +
                           "• 延迟锁屏：设置设备在指定分钟后自动锁屏\n" +
                           "• 查看历史密码：查看曾经修改过的密码记录\n" +
                           "• 所有操作将并发发送到当前WiFi网络的C段所有IP",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
