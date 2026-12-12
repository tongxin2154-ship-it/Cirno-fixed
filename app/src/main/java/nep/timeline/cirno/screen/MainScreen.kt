package nep.timeline.cirno.screen

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.topjohnwu.superuser.Shell
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import nep.timeline.cirno.ApplicationActivity
import nep.timeline.cirno.CommonConstants
import nep.timeline.cirno.GlobalVars
import nep.timeline.cirno.configs.ConfigManager
import nep.timeline.cirno.configs.checkers.AppConfigs
import nep.timeline.cirno.configs.settings.GlobalSettings
import nep.timeline.cirno.utils.PKGUtils

data class AppEntry(
    val appInfo: ApplicationInfo,
    val appName: String,
    val packageName: String,
    val userId: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen() {
    val hazeState = rememberHazeState()
    val hazeStyle = HazeStyle(
        backgroundColor = MaterialTheme.colorScheme.background,
        tint = HazeTint(MaterialTheme.colorScheme.background.copy(0.67f))
    )

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()

    var hasRoot by remember { mutableStateOf(false) }
    var configLoaded by remember { mutableStateOf(false) }
    var configRevision by remember { mutableIntStateOf(0) }
    var apps by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }
    var showSettingsDialog by remember { mutableStateOf(false) }

    suspend fun loadAppsAndConfig(ctx: Context) {
        withContext(Dispatchers.IO) {
            val rootAvailable = try {
                Shell.getShell().isRoot
            } catch (_: Throwable) {
                false
            }
            val loaded = if (rootAvailable) {
                ConfigManager.manager.readConfigSU()
            } else {
                false
            }
            val pm = ctx.packageManager
            val installed = pm.getInstalledApplications(PackageManager.GET_META_DATA)
                .filter { !CommonConstants.isWhitelistApps(it.packageName) && !PKGUtils.isSystemApp(it) }
                .map { info ->
                    AppEntry(
                        appInfo = info,
                        appName = info.loadLabel(pm).toString(),
                        packageName = info.packageName,
                        userId = PKGUtils.getUserId(info.uid)
                    )
                }
            withContext(Dispatchers.Main) {
                hasRoot = rootAvailable
                configLoaded = loaded
                apps = installed
                isLoading = false
                configRevision++
            }
        }
    }

    fun syncConfigNow(showToast: Boolean = false) {
        coroutineScope.launch(Dispatchers.IO) {
            val rootAvailable = try {
                Shell.getShell().isRoot
            } catch (_: Throwable) {
                false
            }
            val loaded = if (rootAvailable) {
                ConfigManager.manager.readConfigSU()
            } else {
                false
            }
            withContext(Dispatchers.Main) {
                hasRoot = rootAvailable
                configLoaded = loaded
                configRevision++
                if (showToast) {
                    Toast.makeText(
                        context,
                        if (rootAvailable) "已从磁盘重新同步配置" else "未获取到 Root 权限",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        loadAppsAndConfig(context)
    }

    // Sync asynchronously whenever returning from ApplicationActivity
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                syncConfigNow()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    fun enterAppPage(entry: AppEntry) {
        if (!hasRoot) {
            Toast.makeText(context, "未获取到 Root 权限，无法修改白名单", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(context, ApplicationActivity::class.java).apply {
            putExtra("appName", entry.appName)
            putExtra("userId", entry.userId.toString())
            putExtra("packageName", entry.packageName)
        }
        context.startActivity(intent)
    }

    if (showSettingsDialog) {
        var netlinkInput by remember {
            mutableStateOf((GlobalVars.globalSettings?.netlinkUnit ?: 0).toString())
        }
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            title = { Text("Cirno 设置") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "运行状态：${if (GlobalVars.isModuleActive) "模块已激活 (Xposed v${GlobalVars.XposedVersion})" else "模块未激活"}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Root 权限：${if (hasRoot) "已授权" else "未授权"} | 白名单数：${GlobalVars.applicationSettings?.whiteApps?.size ?: 0}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = netlinkInput,
                        onValueChange = { value ->
                            if (value.all { it.isDigit() } && value.length <= 2) {
                                netlinkInput = value
                            }
                        },
                        label = { Text("ReKernel Netlink 单元 (0=自动, 22-26)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = { syncConfigNow(showToast = true) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("立即同步白名单配置")
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val unit = netlinkInput.toIntOrNull() ?: 0
                        showSettingsDialog = false
                        coroutineScope.launch(Dispatchers.IO) {
                            if (GlobalVars.globalSettings == null) {
                                GlobalVars.globalSettings = GlobalSettings()
                            }
                            GlobalVars.globalSettings.netlinkUnit = unit
                            val ok = if (hasRoot) ConfigManager.manager.saveConfigSU() else false
                            withContext(Dispatchers.Main) {
                                Toast.makeText(
                                    context,
                                    if (!hasRoot) "未获取到 Root 权限" else if (ok) "设置已保存" else "保存失败，请检查 Root 权限",
                                    Toast.LENGTH_SHORT
                                ).show()
                                configRevision++
                            }
                        }
                    }
                ) {
                    Text("保存")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSettingsDialog = false }) {
                    Text("取消")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            val navIconSize = 48.dp
            TopAppBar(
                colors = TopAppBarDefaults.largeTopAppBarColors(Color.Transparent),
                modifier = Modifier
                    .hazeEffect(hazeState) {
                        style = hazeStyle
                    }
                    .fillMaxWidth(),
                navigationIcon = {
                    IconButton(onClick = { showSettingsDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "设置",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                title = {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(end = navIconSize),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Cirno",
                                style = MaterialTheme.typography.headlineSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .background(
                                            color = if (GlobalVars.isModuleActive) Color(0xFF4CAF50) else Color.Gray,
                                            shape = CircleShape
                                        )
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (GlobalVars.isModuleActive) "已激活" else "未激活",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            )
        },
    ) { padding ->
        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary
                )
            }
            return@Scaffold
        }

        val packageManager = context.packageManager
        val filteredAndSortedApps = remember(apps, searchQuery, configRevision) {
            val query = searchQuery.trim()
            apps.filter { entry ->
                query.isEmpty() ||
                    entry.appName.contains(query, ignoreCase = true) ||
                    entry.packageName.contains(query, ignoreCase = true)
            }.sortedWith(
                compareByDescending<AppEntry> { AppConfigs.isWhiteApp(it.packageName, it.userId) }
                    .thenBy { it.appName.lowercase() }
            )
        }

        Surface(
            modifier = Modifier.hazeSource(state = hazeState),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = padding.calculateTopPadding())
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("搜索应用名称或包名") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "清除")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                )

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(
                        items = filteredAndSortedApps,
                        key = { "${it.packageName}#${it.userId}" }
                    ) { entry ->
                        val isWhite = remember(entry.packageName, entry.userId, configRevision) {
                            AppConfigs.isWhiteApp(entry.packageName, entry.userId)
                        }
                        val appIcon = remember(entry.packageName, entry.userId) {
                            entry.appInfo.loadIcon(packageManager).toBitmap().asImageBitmap()
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { enterAppPage(entry) }
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                bitmap = appIcon,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = (if (isWhite) "(白名单) " else "") + entry.appName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isWhite) Color(0xFF4CAF50) else Color.Unspecified
                                )
                                Text(
                                    text = (if (entry.userId == 0) "" else "${entry.userId}#") + entry.packageName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
