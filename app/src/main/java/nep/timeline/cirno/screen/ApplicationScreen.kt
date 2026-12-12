package nep.timeline.cirno.screen

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import nep.timeline.cirno.ApplicationActivity
import nep.timeline.cirno.configs.ConfigManager
import nep.timeline.cirno.configs.checkers.AppConfigs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApplicationScreen(activity: ApplicationActivity) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val appName = activity.intent.getStringExtra("appName") ?: "未知应用"
    val packageName = activity.intent.getStringExtra("packageName") ?: ""
    val userIdStr = activity.intent.getStringExtra("userId") ?: "0"
    val userId = userIdStr.toIntOrNull() ?: 0

    if (packageName.isEmpty()) {
        activity.finish()
        return
    }

    val hazeState = rememberHazeState()
    val hazeStyle = HazeStyle(
        backgroundColor = MaterialTheme.colorScheme.background,
        tint = HazeTint(MaterialTheme.colorScheme.background.copy(0.67f))
    )

    var isWhitelisted by remember { mutableStateOf(AppConfigs.isWhiteApp(packageName, userId)) }

    LaunchedEffect(packageName, userId) {
        val loadedState = withContext(Dispatchers.IO) {
            ConfigManager.manager.readConfigSU()
            AppConfigs.isWhiteApp(packageName, userId)
        }
        isWhitelisted = loadedState
    }

    fun toggleWhitelist(checked: Boolean) {
        val previous = isWhitelisted
        isWhitelisted = checked
        coroutineScope.launch(Dispatchers.IO) {
            ConfigManager.manager.readConfigSU()
            AppConfigs.setWhiteApp(packageName, userId, checked)
            val saved = ConfigManager.manager.saveConfigSU()
            if (!saved) {
                withContext(Dispatchers.Main) {
                    isWhitelisted = previous
                    Toast.makeText(context, "保存白名单失败，请检查 Root 权限", Toast.LENGTH_SHORT).show()
                }
            }
        }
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
                    IconButton(onClick = { activity.finish() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回",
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
                                text = appName + (if (userId == 0) "" else "#$userId"),
                                style = MaterialTheme.typography.headlineSmall
                            )
                            Text(
                                text = packageName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            )
        },
    ) { padding ->
        Surface(
            modifier = Modifier.hazeSource(
                state = hazeState
            ),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    contentPadding = PaddingValues(top = padding.calculateTopPadding())
                ) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { toggleWhitelist(!isWhitelisted) }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "白名单",
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Text(
                                    text = "开启后后台不会冻结此应用",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = isWhitelisted,
                                onCheckedChange = { toggleWhitelist(it) }
                            )
                        }
                    }
                }
            }
        }
    }
}
