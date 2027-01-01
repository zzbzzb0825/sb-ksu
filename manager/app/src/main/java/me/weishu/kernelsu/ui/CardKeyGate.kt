package me.weishu.kernelsu.ui

import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.weishu.kernelsu.R
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

private fun sha256Hex(value: String): String =
    MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }

private fun hmacHex(message: String): String {
    val mac = Mac.getInstance("HmacSHA256")
    mac.init(SecretKeySpec(CardKeyConfig.API_SECRET.toByteArray(Charsets.UTF_8), "HmacSHA256"))
    return mac.doFinal(message.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }
}

private data class VerifyResult(val ok: Boolean, val message: String)

private fun verifyOnline(card: String, deviceId: String, deviceName: String): VerifyResult {
    val timestamp = System.currentTimeMillis() / 1000
    val body = JSONObject()
        .put("card", card)
        .put("device_id", deviceId)
        .put("device_name", deviceName)
        .put("timestamp", timestamp)
        .put("sign", hmacHex("$card|$deviceId|$timestamp"))
        .toString()
    val conn = URL(CardKeyConfig.VERIFY_URL).openConnection() as HttpURLConnection
    try {
        conn.requestMethod = "POST"
        conn.connectTimeout = 60000
        conn.readTimeout = 60000
        conn.doOutput = true
        conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
        conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
        val json = JSONObject(text)
        val ok = json.optBoolean("ok", false)
        val expiresAt = json.optLong("expires_at", 0)
        val serverTime = json.optLong("server_time", 0)
        val expect = hmacHex("${if (ok) 1 else 0}|$card|$deviceId|$expiresAt|$serverTime")
        if (!MessageDigest.isEqual(
                expect.toByteArray(Charsets.UTF_8),
                json.optString("sign").toByteArray(Charsets.UTF_8)
            )
        ) {
            return VerifyResult(false, "验证响应无效")
        }
        if (!ok) {
            return VerifyResult(false, json.optString("message", "卡密错误"))
        }
        val remain = json.optLong("remaining_days", -1)
        return VerifyResult(
            true,
            if (remain < 0) "验证通过 · 永久" else "验证通过 · 剩余 $remain 天"
        )
    } finally {
        conn.disconnect()
    }
}

/**
 * 联网卡密页：每次冷启动都要输卡密、联网验证，不保存不记住。
 * 验证通过前不显示任何管理器内容。
 */
@Composable
fun CardKeyGate(content: @Composable () -> Unit) {
    var entered by remember { mutableStateOf(false) }
    if (entered) {
        content()
        return
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var statusOk by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var verified by remember { mutableStateOf(false) }

    LaunchedEffect(verified) {
        if (verified) {
            delay(900)
            entered = true
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        SbBackdrop(Modifier.fillMaxSize())
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .sbGlass(cornerDp = 36)
                    .padding(horizontal = 28.dp, vertical = 36.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_foreground_sb),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(120.dp)
                        .clip(CircleShape),
                )

                Spacer(Modifier.height(24.dp))

                Text(
                    text = "惡名6",
                    color = Color.White,
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 4.sp,
                )

                Spacer(Modifier.height(10.dp))

                Text(
                    text = "请输入卡密",
                    color = Color.White.copy(alpha = 0.75f),
                    fontSize = 16.sp,
                )

                Spacer(Modifier.height(28.dp))

                OutlinedTextField(
                    value = input,
                    onValueChange = {
                        input = it
                        if (!verified) status = ""
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp),
                    placeholder = {
                        Text(
                            text = "EM6-••••",
                            modifier = Modifier.fillMaxWidth(),
                            color = Color.White.copy(alpha = 0.55f),
                            fontSize = 22.sp,
                            textAlign = TextAlign.Center,
                        )
                    },
                    textStyle = TextStyle(
                        color = Color.White,
                        fontSize = 20.sp,
                        textAlign = TextAlign.Center,
                    ),
                    singleLine = true,
                    enabled = !loading && !verified,
                    shape = RoundedCornerShape(22.dp),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        autoCorrectEnabled = false,
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White.copy(alpha = 0.10f),
                        unfocusedContainerColor = Color.White.copy(alpha = 0.08f),
                        disabledContainerColor = Color.White.copy(alpha = 0.08f),
                        focusedBorderColor = Color.White.copy(alpha = 0.65f),
                        unfocusedBorderColor = Color.White.copy(alpha = 0.35f),
                        cursorColor = Color.White,
                    ),
                )

                Spacer(Modifier.height(18.dp))

                Button(
                    onClick = {
                        val card = input.filter { !it.isWhitespace() }.uppercase()
                        if (card.isEmpty()) {
                            statusOk = false
                            status = "请输入卡密"
                            return@Button
                        }
                        loading = true
                        status = ""
                        scope.launch {
                            val result = try {
                                val androidId = Settings.Secure.getString(
                                    context.contentResolver,
                                    Settings.Secure.ANDROID_ID
                                ) ?: ""
                                val deviceId = sha256Hex(androidId)
                                val deviceName = "${Build.MANUFACTURER} ${Build.MODEL}".trim()
                                withContext(Dispatchers.IO) {
                                    verifyOnline(card, deviceId, deviceName)
                                }
                            } catch (e: Exception) {
                                VerifyResult(false, "连不上验证服务器（" + e.javaClass.simpleName + "）")
                            }
                            loading = false
                            statusOk = result.ok
                            status = result.message
                            if (result.ok) verified = true
                        }
                    },
                    enabled = !loading && !verified,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp),
                    shape = RoundedCornerShape(22.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF5B7A99),
                        contentColor = Color.White,
                        disabledContainerColor = Color(0xFF5B7A99).copy(alpha = 0.6f),
                        disabledContentColor = Color.White,
                    ),
                ) {
                    if (loading) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 3.dp,
                        )
                        Spacer(Modifier.size(10.dp))
                        Text(text = "验证中…", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    } else {
                        Text(
                            text = "验证进入",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 4.sp,
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))

                Text(
                    text = status,
                    color = if (statusOk) Color(0xFF9FE8A9) else Color(0xFFFFB3C1),
                    fontSize = 16.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.height(24.dp),
                )
            }
        }
    }
}
