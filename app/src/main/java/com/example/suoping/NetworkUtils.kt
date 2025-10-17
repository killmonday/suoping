package com.example.suoping

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.InetAddress
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager
import java.security.cert.X509Certificate

object NetworkUtils {
    private const val TAG = "NetworkUtils"
    private const val PORT = 18789
    private const val CONNECT_TIMEOUT_SECONDS = 3L  // 连接超时2秒
    private const val READ_TIMEOUT_SECONDS = 3L     // 读取超时3秒
    private const val MAX_CONCURRENT_REQUESTS = 256  // 最大并发请求数
    
    private val client = createUnsafeOkHttpClient()

    /**
     * 创建忽略SSL证书验证的OkHttpClient
     */
    private fun createUnsafeOkHttpClient(): OkHttpClient {
        try {
            // 创建信任所有证书的TrustManager
            val trustAllCerts = arrayOf<TrustManager>(object : X509TrustManager {
                override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
                override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
                override fun getAcceptedIssuers(): Array<X509Certificate> = arrayOf()
            })

            // 安装信任所有证书的SSLContext
            val sslContext = SSLContext.getInstance("SSL")
            sslContext.init(null, trustAllCerts, java.security.SecureRandom())

            // 创建OkHttpClient.Builder并配置SSL
            return OkHttpClient.Builder()
                .sslSocketFactory(sslContext.socketFactory, trustAllCerts[0] as X509TrustManager)
                .hostnameVerifier { _, _ -> true } // 忽略主机名验证
                .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .readTimeout(READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .writeTimeout(READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .build()
        } catch (e: Exception) {
            throw RuntimeException(e)
        }
    }

    /**
     * 获取当前WiFi的C段IP地址列表
     */
    @Suppress("DEPRECATION")
    fun getLocalCSubnetIps(context: Context): List<String> {
        val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        val wifiInfo = wifiManager.connectionInfo
        
        if (wifiInfo.ipAddress == 0) {
            Log.d(TAG, "Not connected to WiFi")
            return emptyList()
        }
        
        val ipAddress = String.format(
            "%d.%d.%d.%d",
            wifiInfo.ipAddress and 0xff,
            wifiInfo.ipAddress shr 8 and 0xff,
            wifiInfo.ipAddress shr 16 and 0xff,
            wifiInfo.ipAddress shr 24 and 0xff
        )
        
        Log.d(TAG, "Current IP: $ipAddress")
        
        // 获取C段IP范围 (192.168.1.1 - 192.168.1.254)
        val ipParts = ipAddress.split(".")
        if (ipParts.size != 4) {
            return emptyList()
        }
        
        val cSubnet = "${ipParts[0]}.${ipParts[1]}.${ipParts[2]}"
        val ips = mutableListOf<String>()
        
        // 生成C段所有IP (0-255)
        for (i in 0..255) {
            ips.add("$cSubnet.$i")
        }
        
        return ips
    }

    /**
     * 获取当前WiFi的C段信息
     */
    @Suppress("DEPRECATION")
    fun getLocalCSubnetInfo(context: Context): String {
        val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        val wifiInfo = wifiManager.connectionInfo
        
        if (wifiInfo.ipAddress == 0) {
            return "未连接到WiFi"
        }
        
        val ipAddress = String.format(
            "%d.%d.%d.%d",
            wifiInfo.ipAddress and 0xff,
            wifiInfo.ipAddress shr 8 and 0xff,
            wifiInfo.ipAddress shr 16 and 0xff,
            wifiInfo.ipAddress shr 24 and 0xff
        )
        
        val ipParts = ipAddress.split(".")
        if (ipParts.size != 4) {
            return "IP地址格式错误"
        }
        
        val cSubnet = "${ipParts[0]}.${ipParts[1]}.${ipParts[2]}"
        return "$cSubnet.0/24 (${cSubnet}.0 - ${cSubnet}.255)"
    }

    /**
     * 并发发送HTTP POST请求到所有IP
     */
    suspend fun sendConcurrentRequests(
        context: Context,
        data: String
    ): List<Pair<String, Boolean>> = withContext(Dispatchers.IO) {
        val ips = getLocalCSubnetIps(context)
        if (ips.isEmpty()) {
            Log.e(TAG, "No IPs available to send requests")
            return@withContext emptyList()
        }
        
        Log.d(TAG, "Starting to send requests to ${ips.size} IPs with data: $data")
        
        val results = ips.map { ip ->
            async {
                try {
                    val url = "http://$ip:$PORT"
                    Log.d(TAG, "Sending POST request to: $url with data: $data")
                    
                    val requestBody = data.toRequestBody("application/x-www-form-urlencoded".toMediaType())
                    
                    val request = Request.Builder()
                        .url(url)
                        .post(requestBody)
                        .addHeader("User-Agent", "SuopingApp/1.0")
                        .addHeader("Content-Type", "application/x-www-form-urlencoded")
                        .build()
                    
                    val response = client.newCall(request).execute()
                    val success = response.isSuccessful
                    val responseCode = response.code
                    val responseBody = response.body?.string() ?: ""
                    
                    Log.d(TAG, "Request to $ip: ${if (success) "Success" else "Failed"} - Code: $responseCode, Body: $responseBody")
                    response.close()
                    
                    Pair(ip, success)
                } catch (e: Exception) {
                    Log.e(TAG, "Request to $ip failed: ${e.message}", e)
                    Pair(ip, false)
                }
            }
        }
        
        val allResults = results.awaitAll()
        val successCount = allResults.count { it.second }
        Log.d(TAG, "All requests completed. Success: $successCount/${allResults.size}")
        
        allResults
    }

    /**
     * 发送锁屏命令
     */
    suspend fun sendLockScreenCommand(context: Context): List<Pair<String, Boolean>> {
        return sendConcurrentRequests(context, "lock=true")
    }

    /**
     * 发送密码修改命令
     */
    suspend fun sendPasswordCommand(context: Context, password: String): List<Pair<String, Boolean>> {
        return sendConcurrentRequests(context, "new_password=$password")
    }


    /**
     * 发送延迟锁屏命令
     */
    suspend fun sendDelayLockScreenCommand(context: Context, minutes: Int): List<Pair<String, Boolean>> {
        return sendConcurrentRequests(context, "delay=$minutes")
    }

    /**
     * 发送解锁命令
     */
    suspend fun sendUnlockCommand(context: Context): List<Pair<String, Boolean>> {
        return sendConcurrentRequests(context, "unlock=1")
    }

    /**
     * 检查网络连接状态
     */
    fun isNetworkAvailable(context: Context): Boolean {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivityManager.activeNetwork ?: return false
        val networkCapabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        
        return networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
               networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
    }
}
