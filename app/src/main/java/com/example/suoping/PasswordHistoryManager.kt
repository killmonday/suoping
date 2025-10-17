package com.example.suoping

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.*
import java.text.SimpleDateFormat
import java.util.*

/**
 * 密码历史记录管理器
 * 使用文件存储密码历史记录
 */
object PasswordHistoryManager {
    private const val TAG = "PasswordHistoryManager"
    private const val FILE_NAME = "password_history.txt"
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

    /**
     * 密码历史记录数据类
     */
    data class PasswordHistory(
        val password: String,
        val timestamp: Long,
        val dateString: String
    )

    /**
     * 添加密码历史记录
     */
    suspend fun addPasswordHistory(context: Context, password: String) = withContext(Dispatchers.IO) {
        try {
            val timestamp = System.currentTimeMillis()
            val dateString = dateFormat.format(Date(timestamp))
            
            val history = PasswordHistory(password, timestamp, dateString)
            val historyLine = "${history.timestamp}|${history.password}|${history.dateString}\n"
            
            val file = File(context.filesDir, FILE_NAME)
            
            if (!file.exists()) {
                file.createNewFile()
            }
            
            FileOutputStream(file, true).use { fos ->
                fos.write(historyLine.toByteArray())
            }
            
            Log.d(TAG, "密码历史记录已保存: $password, 时间: $dateString")
        } catch (e: Exception) {
            Log.e(TAG, "保存密码历史记录失败: ${e.message}", e)
        }
    }

    /**
     * 获取所有密码历史记录
     */
    suspend fun getAllPasswordHistory(context: Context): List<PasswordHistory> = withContext(Dispatchers.IO) {
        try {
            val file = File(context.filesDir, FILE_NAME)
            
            if (!file.exists()) {
                return@withContext emptyList()
            }
            
            val historyList = mutableListOf<PasswordHistory>()
            
            FileInputStream(file).use { fis ->
                BufferedReader(InputStreamReader(fis)).use { reader ->
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        line?.let { 
                            val parts = it.split("|")
                            if (parts.size == 3) {
                                try {
                                    val timestamp = parts[0].toLong()
                                    val password = parts[1]
                                    val dateString = parts[2]
                                    historyList.add(PasswordHistory(password, timestamp, dateString))
                                } catch (e: NumberFormatException) {
                                    Log.e(TAG, "解析时间戳失败: ${parts[0]}")
                                }
                            }
                        }
                    }
                }
            }
            
            // 按时间倒序排列（最新的在前面）
            historyList.sortByDescending { it.timestamp }
            Log.d(TAG, "获取到 ${historyList.size} 条密码历史记录")
            
            historyList
        } catch (e: Exception) {
            Log.e(TAG, "读取密码历史记录失败: ${e.message}", e)
            emptyList()
        }
    }

    /**
     * 清空所有密码历史记录
     */
    suspend fun clearAllHistory(context: Context) = withContext(Dispatchers.IO) {
        try {
            val file = File(context.filesDir, FILE_NAME)
            if (file.exists()) {
                file.delete()
                Log.d(TAG, "密码历史记录已清空")
            }
        } catch (e: Exception) {
            Log.e(TAG, "清空密码历史记录失败: ${e.message}", e)
        }
    }

    /**
     * 获取历史记录数量
     */
    suspend fun getHistoryCount(context: Context): Int = withContext(Dispatchers.IO) {
        try {
            val file = File(context.filesDir, FILE_NAME)
            if (!file.exists()) {
                return@withContext 0
            }
            
            var count = 0
            FileInputStream(file).use { fis ->
                BufferedReader(InputStreamReader(fis)).use { reader ->
                    while (reader.readLine() != null) {
                        count++
                    }
                }
            }
            count
        } catch (e: Exception) {
            Log.e(TAG, "获取历史记录数量失败: ${e.message}", e)
            0
        }
    }
}
