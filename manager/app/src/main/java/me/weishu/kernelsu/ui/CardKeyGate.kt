package me.weishu.kernelsu.ui

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
import me.weishu.kernelsu.R
import java.security.MessageDigest
import kotlinx.coroutines.delay

private const val CARD_KEY_PREFS = "sb_card_key"
private const val CARD_KEY_UNLOCKED = "unlocked"

// SHA-256 of the card key; the plain key is never stored in the app.
private const val CARD_KEY_SHA256 =
    "ae0c1eedb918994b904185623e012dcc3bc8d3c6171a354a9853b0dc86eadfb5"

private fun sha256Hex(value: String): String =
    MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }

/**
 * Card-key gate shown before any manager content. Once verified, the unlock
 * is remembered in SharedPreferences so later launches go straight in.
 */
@Composable
fun CardKeyGate(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val prefs = remember {
        context.getSharedPreferences(CARD_KEY_PREFS, Context.MODE_PRIVATE)
    }
    var entered by remember { mutableStateOf(prefs.getBoolean(CARD_KEY_UNLOCKED, false)) }

    if (entered) {
        content()
        return
    }

    var input by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var verified by remember { mutableStateOf(false) }

    LaunchedEffect(verified) {
        if (verified) {
            // Let the user actually see "验证通过" before entering.
            delay(900)
            entered = true
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(horizontal = 28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(36.dp))
                .background(Color(0xFF262626))
                .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(36.dp))
                .padding(horizontal = 28.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val avatarShape = RoundedCornerShape(36.dp)
            Image(
                painter = painterResource(id = R.drawable.ic_launcher_foreground_sb),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(150.dp)
                    .shadow(
                        elevation = 28.dp,
                        shape = avatarShape,
                        ambientColor = Color(0xFF8B0000),
                        spotColor = Color(0xFFB00020),
                    )
                    .clip(avatarShape)
                    .border(1.dp, Color(0xFF5A0A12), avatarShape),
            )

            Spacer(Modifier.height(28.dp))

            Text(
                text = "惡名6",
                color = Color.White,
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 4.sp,
            )

            Spacer(Modifier.height(36.dp))

            OutlinedTextField(
                value = input,
                onValueChange = {
                    input = it
                    if (!verified) status = ""
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp),
                placeholder = {
                    Text(
                        text = "EM6-XXXX",
                        modifier = Modifier.fillMaxWidth(),
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 24.sp,
                        textAlign = TextAlign.Center,
                    )
                },
                textStyle = TextStyle(
                    color = Color.White,
                    fontSize = 24.sp,
                    textAlign = TextAlign.Center,
                ),
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    autoCorrectEnabled = false,
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color(0xFF5A5A5A),
                    unfocusedContainerColor = Color(0xFF5A5A5A),
                    focusedBorderColor = Color.White.copy(alpha = 0.65f),
                    unfocusedBorderColor = Color.White.copy(alpha = 0.35f),
                    cursorColor = Color.White,
                ),
            )

            Spacer(Modifier.height(20.dp))

            Button(
                onClick = {
                    if (sha256Hex(input.trim()) == CARD_KEY_SHA256) {
                        prefs.edit().putBoolean(CARD_KEY_UNLOCKED, true).apply()
                        status = "验证通过"
                        verified = true
                    } else {
                        status = "卡密错误"
                    }
                },
                enabled = !verified,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp),
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF5A5A5A),
                    contentColor = Color.White,
                    disabledContainerColor = Color(0xFF5A5A5A),
                    disabledContentColor = Color.White,
                ),
            ) {
                Text(
                    text = "验 证",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 8.sp,
                )
            }

            Spacer(Modifier.height(24.dp))

            Text(
                text = status,
                color = Color(0xFFFF7A93),
                fontSize = 20.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.height(28.dp),
            )
        }
    }
}
