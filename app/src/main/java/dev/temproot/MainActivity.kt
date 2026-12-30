package dev.temproot

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.io.BufferedReader
import java.io.InputStreamReader

private val Bg = Color(0xFF0D0E11)
private val Panel = Color(0xFF181A1F)
private val Stroke = Color(0xFF292C33)
private val Muted = Color(0xFF9A9DA7)
private val Accent = Color(0xFF45D88A)
private val Danger = Color(0xFFFF6B6B)
private val Warning = Color(0xFFFFC45C)

data class DeviceReport(
    val manufacturer: String, val model: String, val device: String,
    val android: String, val sdk: String, val patch: String,
    val kernel: String, val abi: String, val root: String
)

data class LogEntry(val level: String, val message: String, val detail: String = "", val timestamp: String = nowLabel())

data class KernelProfile(
    val id: String,
    val manufacturer: String,
    val model: String,
    val android: String,
    val kernelReleasePrefix: String,
    val classification: String,
    val rootCompatibility: String,
    val notes: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                background = Bg, surface = Panel, primary = Accent,
                onPrimary = Color(0xFF07130C), onBackground = Color.White,
                onSurface = Color.White, onSurfaceVariant = Muted, outline = Stroke
            )) {
                var report by remember { mutableStateOf(scanDevice()) }
                var logs by remember { mutableStateOf(initialDiagnosticLog(report)) }
                val profiles = remember { loadKernelProfiles(this@MainActivity) }
                TempRootApp(
                    report = report,
                    logs = logs,
                    profiles = profiles,
                    onRefresh = {
                        logs = logs + LogEntry("INFO", "Device scan started", timestamp = nowLabel())
                        val refreshed = scanDevice()
                        report = refreshed
                        logs = logs + diagnosticLogFor(refreshed)
                    }
                )
            }
        }
    }
}

private fun readRootStatus(): String {
    // Read-only heuristic. Never invokes su or attempts privilege escalation.
    val paths = listOf("/system/xbin/su", "/system/bin/su", "/sbin/su")
    val present = paths.any { java.io.File(it).exists() }
    val tags = Build.TAGS.orEmpty().contains("test-keys", ignoreCase = true)
    return when {
        present -> "Possible su binary found (not verified)"
        tags -> "test-keys build (not proof of root)"
        else -> "No common su binary detected (root may still exist)"
    }
}

private fun loadKernelProfiles(context: android.content.Context): List<KernelProfile> {
    return try {
        val json = context.assets.open("kernel_profiles_catalog.json")
            .bufferedReader().use { it.readText() }
        val profiles = org.json.JSONObject(json).getJSONArray("profiles")
        buildList {
            for (index in 0 until profiles.length()) {
                val item = profiles.getJSONObject(index)
                add(KernelProfile(
                    id = item.optString("id"),
                    manufacturer = item.optString("manufacturer"),
                    model = item.optString("model"),
                    android = item.optString("android"),
                    kernelReleasePrefix = item.optString("kernelReleasePrefix"),
                    classification = item.optString("classification", "unknown"),
                    rootCompatibility = item.optString("rootCompatibility", "unknown"),
                    notes = item.optString("notes")
                ))
            }
        }
    } catch (_: Exception) {
        emptyList()
    }
}

private fun matchKernelProfile(report: DeviceReport, profiles: List<KernelProfile>): KernelProfile? =
    profiles.firstOrNull { profile ->
        report.kernel.startsWith(profile.kernelReleasePrefix) &&
            report.model.contains(profile.model, ignoreCase = true)
    }

private fun nowLabel(): String =
    java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())

private fun diagnosticLogFor(report: DeviceReport): List<LogEntry> = listOf(
    LogEntry("INFO", "Device information collected", "${report.manufacturer} ${report.model} · Android ${report.android} (API ${report.sdk})"),
    LogEntry("INFO", "Kernel information collected", report.kernel),
    LogEntry("INFO", "Supported ABIs collected", report.abi),
    LogEntry("WARN", "Root status is heuristic", report.root),
    LogEntry("INFO", "Read-only diagnostics completed", "No system modifications were performed")
)

private fun initialDiagnosticLog(report: DeviceReport): List<LogEntry> = listOf(
    LogEntry("INFO", "Diagnostic session started", timestamp = nowLabel())
) + diagnosticLogFor(report)

private fun scanDevice(): DeviceReport {
    val kernel = try {
        BufferedReader(InputStreamReader(Runtime.getRuntime().exec("uname -r").inputStream))
            .use { it.readLine().orEmpty() }
    } catch (_: Exception) { "Unavailable" }
    return DeviceReport(
        Build.MANUFACTURER.orEmpty(), Build.MODEL.orEmpty(), Build.DEVICE.orEmpty(),
        Build.VERSION.RELEASE.orEmpty(), Build.VERSION.SDK_INT.toString(),
        Build.VERSION.SECURITY_PATCH ?: "Unavailable", kernel.ifBlank { "Unavailable" },
        Build.SUPPORTED_ABIS.joinToString(), readRootStatus()
    )
}

@Composable
private fun TempRootApp(report: DeviceReport, logs: List<LogEntry>, profiles: List<KernelProfile>, onRefresh: () -> Unit) {
    var tab by remember { mutableStateOf(0) }
    Scaffold(
        containerColor = Bg,
        topBar = {
            Row(Modifier.fillMaxWidth().background(Bg).padding(horizontal = 20.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text("TempRoot", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Surface(color = Panel, shape = RoundedCornerShape(50),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Stroke)) {
                    Text("0.5", Modifier.padding(horizontal = 13.dp, vertical = 6.dp), color = Muted)
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = Bg, contentColor = Muted) {
                val labels = listOf("Главная", "TK", "Fix", "Ещё")
                val symbols = listOf("⌂", "▤", "⚒", "⋯")
                labels.forEachIndexed { index, label ->
                    NavigationBarItem(selected = tab == index, onClick = { tab = index },
                        icon = { Text(symbols[index], style = MaterialTheme.typography.titleLarge) },
                        label = { Text(label) },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = Color.White,
                            selectedTextColor = Color.White, indicatorColor = Panel,
                            unselectedIconColor = Muted, unselectedTextColor = Muted))
                }
            }
        }
    ) { padding ->
        when (tab) {
            0 -> HomeScreen(report, profiles, onRefresh, Modifier.padding(padding))
            1 -> TkScreen(logs, Modifier.padding(padding))
            2 -> FixScreen(Modifier.padding(padding))
            else -> MoreScreen(Modifier.padding(padding))
        }
    }
}

@Composable
private fun HomeScreen(report: DeviceReport, profiles: List<KernelProfile>, onRefresh: () -> Unit, modifier: Modifier = Modifier) {
    val clipboard = LocalClipboardManager.current
    val summary = "Device: ${report.manufacturer} ${report.model}\nAndroid: ${report.android} (API ${report.sdk})\nPatch: ${report.patch}\nKernel: ${report.kernel}\nABI: ${report.abi}\nRoot check: ${report.root}"
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("${report.manufacturer} ${report.model}".trim().ifBlank { "Android device" },
                    style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(7.dp))
                Pill("Android ${report.android} · ${report.manufacturer}")
            }
            TextButton(onClick = { clipboard.setText(AnnotatedString(summary)) }) {
                Text("Копировать", color = Muted)
            }
        }
        Surface(color = Panel, shape = RoundedCornerShape(26.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Stroke)) {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Диагностика устройства", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Сведения собраны в режиме только чтения.", color = Muted)
                Text("Root: ${report.root}", color = Warning, fontWeight = FontWeight.SemiBold)
                Button(onClick = onRefresh, modifier = Modifier.fillMaxWidth().height(54.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF2F2F4), contentColor = Color(0xFF111216))) {
                    Text("Проверить устройство")
                }
            }
        }
        Text("Сведения о системе", style = MaterialTheme.typography.titleMedium, color = Muted)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard("Ядро", report.kernel, Modifier.weight(1f))
            MetricCard("Архитектура", report.abi, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard("Android", "Android ${report.android}", Modifier.weight(1f))
            MetricCard("Патч безопасности", report.patch, Modifier.weight(1f))
        }
        KernelProfileCard(report = report, profiles = profiles)
        Surface(color = Panel, shape = RoundedCornerShape(20.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Stroke)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Создать TempRoot", fontWeight = FontWeight.Bold)
                Text("Проверка совместимости и подготовка отчёта. Эта сборка не выполняет получение root и не изменяет разделы устройства.",
                    color = Muted, style = MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick = { clipboard.setText(AnnotatedString(summary)) },
                    modifier = Modifier.fillMaxWidth()) { Text("Подготовить отчёт об устройстве") }
            }
        }
    }
}

@Composable
private fun KernelProfileCard(report: DeviceReport, profiles: List<KernelProfile>) {
    val matched = matchKernelProfile(report, profiles)
    Surface(color = Panel, shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Stroke)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Профиль ядра", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            if (matched != null) {
                Text("Найдено совпадение отпечатка устройства", color = Accent, fontWeight = FontWeight.SemiBold)
                Text("${matched.manufacturer} ${matched.model} · Android ${matched.android}", color = Color.White)
                Text("Root-совместимость: не проверена", color = Warning, fontWeight = FontWeight.SemiBold)
                Text(matched.notes, color = Muted, style = MaterialTheme.typography.bodySmall)
            } else {
                Text("Подтверждённый профиль не найден", color = Warning, fontWeight = FontWeight.SemiBold)
                Text("Ядро распознано как ${report.kernel.substringBefore('-')}, но в локальном каталоге нет точного отпечатка этого устройства.",
                    color = Muted, style = MaterialTheme.typography.bodySmall)
            }
            Text("Записей в локальном каталоге: ${profiles.size}", color = Muted, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun TkScreen(logs: List<LogEntry>, modifier: Modifier = Modifier) {
    val clipboard = LocalClipboardManager.current
    val raw = logs.joinToString("\\n") {
        "[${it.timestamp}] [${it.level}] ${it.message} ${it.detail}".trim()
    }
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("TK · Журнал событий", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Фактические события диагностической сессии · ${logs.size}", color = Muted)
        logs.forEach { entry ->
            Surface(color = Panel, shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Stroke)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("[${entry.level}]  ${entry.message}",
                        color = when (entry.level) { "ERROR" -> Danger; "WARN" -> Warning; else -> Accent },
                        fontWeight = FontWeight.Bold)
                    Text(entry.timestamp, color = Muted, style = MaterialTheme.typography.labelSmall)
                    if (entry.detail.isNotBlank()) {
                        Text(entry.detail, color = Muted, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        OutlinedButton(onClick = { clipboard.setText(AnnotatedString(raw)) }, modifier = Modifier.fillMaxWidth()) {
            Text("Скопировать TK-журнал")
        }
        Text("Журнал фиксирует только реально выполненную диагностику. Он не означает, что root был получен.",
            color = Muted, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun FixScreen(modifier: Modifier = Modifier) {
    val fixes = listOf(
        Triple("LOG_BUFFER_SIZE_OFF", "Буфер системных логов отключён", "Настройки разработчика → Log buffer size → выбрать доступный размер."),
        Triple("LOG_BAR_NOT_DETECTED", "Компонент Log Bar не обнаружен", "Проверить наличие компонента и совместимость прошивки. Не считать отсутствие компонента доказанной ошибкой устройства."),
        Triple("PATCH_FAILED", "Операция обработки завершилась ошибкой", "Сохранить оригинальный лог, проверить версию приложения и совместимость. Не повторять неизвестную операцию вслепую."),
        Triple("TRIGGER_FAILED", "Не удалось выполнить триггер", "Сохранить полный журнал и проверить, поддерживается ли соответствующий компонент.")
    )
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Fix Center", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Каталог диагностических кодов. Записи — справочные шаблоны, пока не связаны с реальным установщиком.",
            color = Muted, style = MaterialTheme.typography.bodySmall)
        fixes.forEach { (code, title, solution) ->
            Surface(color = Panel, shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Stroke)) {
                Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(code, color = Warning, fontWeight = FontWeight.Bold)
                    Text(title, fontWeight = FontWeight.SemiBold)
                    Text("Решение: $solution", color = Muted, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun MoreScreen(modifier: Modifier = Modifier) {
    val clipboard = LocalClipboardManager.current
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Ещё", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Surface(color = Panel, shape = RoundedCornerShape(20.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Stroke)) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("TempRoot 0.5", fontWeight = FontWeight.Bold)
                Text("KernelSU ecosystem first · диагностика · TK · Fix Center", color = Muted)
                Text("Поддержка KernelSU, KernelSU Next и SukiSU Ultra планируется через официальные совместимые интерфейсы.",
                    color = Muted, style = MaterialTheme.typography.bodySmall)
            }
        }
        Surface(color = Panel, shape = RoundedCornerShape(20.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Stroke)) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Developer Pain Statistics", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("−10", color = Danger, style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Black)
                Text("Сломанных стен", color = Muted)
                Divider(color = Stroke)
                StatLine("Нецензурных выражений", "∞")
                StatLine("Нервных клеток", "0% осталось")
                StatLine("Переписанных компонентов", "???")
                StatLine("Выпитого чая", "Недостаточно")
                Text("ERROR 404: DEVELOPER'S NERVES NOT FOUND",
                    color = Warning, style = MaterialTheme.typography.labelSmall)
                OutlinedButton(onClick = {
                    clipboard.setText(AnnotatedString("TempRoot Developer Stats\nBroken walls: -10\nSwear words: infinity\nDeveloper nerves: 404 not found"))
                }, modifier = Modifier.fillMaxWidth()) { Text("Скопировать статистику") }
            }
        }
    }
}

@Composable
private fun StatLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Muted)
        Text(value, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Pill(text: String) {
    Surface(color = Color(0xFF20232B), shape = RoundedCornerShape(50),
        border = androidx.compose.foundation.BorderStroke(1.dp, Stroke)) {
        Text(text, Modifier.padding(horizontal = 12.dp, vertical = 6.dp), color = Muted,
            style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun MetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(modifier, color = Panel, shape = RoundedCornerShape(22.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Stroke)) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("◈  $label", color = Muted, style = MaterialTheme.typography.bodyMedium)
            Text(value.ifBlank { "Недоступно" }, fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}
