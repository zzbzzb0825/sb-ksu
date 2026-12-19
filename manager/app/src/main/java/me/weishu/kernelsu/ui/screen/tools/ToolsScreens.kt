package me.weishu.kernelsu.ui.screen.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.weishu.kernelsu.R
import me.weishu.kernelsu.ui.navigation3.LocalNavigator
import me.weishu.kernelsu.ui.util.getRootShell

private val SbBlack = Color(0xFF000000)
private val SbCard = Color(0xFF1C1C1E)
private val SbField = Color(0xFF2C2C2E)
private val SbRed = Color(0xFFD32F2F)
private val SbPink = Color(0xFFFF7A93)

/** Run a command in the manager's root shell (ksud su, falls back to su/sh). */
private suspend fun runRoot(command: String): String = withContext(Dispatchers.IO) {
    try {
        val out = ArrayList<String>()
        val err = ArrayList<String>()
        val result = getRootShell().newJob().add(command).to(out, err).exec()
        buildString {
            out.forEach { appendLine(it) }
            err.forEach { appendLine(it) }
            append("[exit ${result.code}]")
        }.trim()
    } catch (e: Throwable) {
        "执行失败: ${e.message}"
    }
}

@Composable
private fun SbTopBar(title: String) {
    val navigator = LocalNavigator.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(onClick = { navigator.pop() }) {
            Text("‹ 返回", color = SbPink, fontSize = 17.sp)
        }
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_foreground_sb),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp))
                .border(1.dp, Color(0xFF5A0A12), RoundedCornerShape(12.dp)),
        )
        Spacer(Modifier.size(12.dp))
        Text(title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SbScreen(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().background(SbBlack).padding(horizontal = 16.dp),
    ) {
        SbTopBar(title)
        content()
    }
}

@Composable
private fun OutputBox(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(SbCard)
            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(20.dp))
            .padding(14.dp),
    ) {
        Text(
            text = text.ifEmpty { "（暂无输出）" },
            color = Color(0xFFE8E8E8),
            fontSize = 14.sp,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.verticalScroll(rememberScrollState()),
        )
    }
}

/** Terminal: type a command, run it as root, see stdout/stderr + exit code. */
@Composable
fun TerminalScreen() {
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("惡名6 终端 · root shell 就绪\n输入命令后点「执行」，例如 id / uname -r / getenforce") }
    var running by remember { mutableStateOf(false) }

    fun run() {
        val cmd = input.trim()
        if (cmd.isEmpty() || running) return
        running = true
        output += "\n\n# $cmd"
        scope.launch {
            val result = runRoot(cmd)
            output += "\n$result"
            running = false
        }
    }

    SbScreen("终端") {
        OutputBox(output, Modifier.weight(1f))
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("输入 root 命令…", color = Color.White.copy(alpha = 0.45f)) },
            textStyle = TextStyle(color = Color.White, fontSize = 16.sp, fontFamily = FontFamily.Monospace),
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = SbField,
                unfocusedContainerColor = SbField,
                focusedBorderColor = SbRed,
                unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                cursorColor = SbPink,
            ),
        )
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth()) {
            Button(
                onClick = { run() },
                enabled = !running,
                modifier = Modifier.weight(1f).height(54.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SbRed, contentColor = Color.White),
            ) { Text(if (running) "执行中…" else "执 行", fontSize = 18.sp, fontWeight = FontWeight.Bold) }
            Spacer(Modifier.size(12.dp))
            Button(
                onClick = { output = "" },
                modifier = Modifier.height(54.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SbField, contentColor = Color.White),
            ) { Text("清屏") }
        }
        Spacer(Modifier.height(20.dp))
    }
}

private data class ToolAction(val title: String, val summary: String, val command: String, val confirm: Boolean = false)

/** Built-in tools: one-tap root operations + custom command entry. */
@Composable
fun ToolsScreen() {
    val scope = rememberCoroutineScope()
    var output by remember { mutableStateOf("点任意工具执行，结果显示在这里。") }
    var running by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<ToolAction?>(null) }
    var custom by remember { mutableStateOf("") }

    val actions = listOf(
        ToolAction("查看 SELinux 状态", "getenforce", "getenforce; ls -l /sys/fs/selinux/enforce 2>/dev/null"),
        ToolAction("查看内核版本", "uname -a", "uname -a; cat /proc/version"),
        ToolAction("查看 root 身份", "id", "id; whoami; ls -ld /data/adb"),
        ToolAction("查看已挂载模块", "ls /data/adb/modules", "ls -la /data/adb/modules 2>/dev/null || echo 无模块目录"),
        ToolAction("软重启", "重启系统服务（不断电）", "setprop ctl.restart zygote", confirm = true),
        ToolAction("重启手机", "正常重启", "svc power reboot || reboot", confirm = true),
        ToolAction("重启到 Recovery", "reboot recovery", "reboot recovery", confirm = true),
        ToolAction("重启到 Bootloader", "reboot bootloader", "reboot bootloader", confirm = true),
    )

    fun execute(action: ToolAction) {
        if (running) return
        running = true
        output = "# ${action.title}\n$ ${action.command}\n执行中…"
        scope.launch {
            output = "# ${action.title}\n$ ${action.command}\n" + runRoot(action.command)
            running = false
        }
    }

    pending?.let { action ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text(action.title) },
            text = { Text("确定要执行吗？\n${action.summary}") },
            confirmButton = {
                TextButton(onClick = { pending = null; execute(action) }) {
                    Text("确定", color = SbRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { pending = null }) { Text("取消") }
            },
        )
    }

    SbScreen("内置工具") {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            actions.forEach { action ->
                Button(
                    onClick = { if (action.confirm) pending = action else execute(action) },
                    enabled = !running,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SbCard, contentColor = Color.White),
                ) {
                    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                        Text(action.title, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text(action.summary, fontSize = 13.sp, color = Color.White.copy(alpha = 0.55f))
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = custom,
                onValueChange = { custom = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("自定义命令 / 脚本，如 sh /sdcard/x.sh", color = Color.White.copy(alpha = 0.45f)) },
                textStyle = TextStyle(color = Color.White, fontSize = 15.sp, fontFamily = FontFamily.Monospace),
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = SbField,
                    unfocusedContainerColor = SbField,
                    focusedBorderColor = SbRed,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                    cursorColor = SbPink,
                ),
            )
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    if (custom.isNotBlank()) execute(ToolAction("自定义命令", custom, custom.trim()))
                },
                enabled = !running,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SbRed, contentColor = Color.White),
            ) { Text("以 root 执行", fontSize = 17.sp, fontWeight = FontWeight.Bold) }
            Spacer(Modifier.height(16.dp))
        }
        OutputBox(output, Modifier.height(170.dp))
        Spacer(Modifier.height(20.dp))
    }
}
