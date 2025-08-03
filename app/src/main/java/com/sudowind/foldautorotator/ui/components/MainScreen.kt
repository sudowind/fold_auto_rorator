package com.sudowind.foldautorotator.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sudowind.foldautorotator.ui.MainUiState

@Composable
fun MainScreen(
    uiState: MainUiState,
    onToggleService: () -> Unit,
    onToggleAutoRotation: () -> Unit,
    onRequestPermission: () -> Unit,
    onRefreshPermissions: () -> Unit,
    onRequestBatteryOptimization: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 标题
        Text(
            text = "折叠屏自动旋转",
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center
        )
        
        // 设备状态卡片
        DeviceStatusCard(uiState)
        
        // 权限状态卡片
        PermissionStatusCard(
            hasWriteSettingsPermission = uiState.hasWriteSettingsPermission,
            hasForegroundServicePermission = uiState.hasForegroundServicePermission,
            hasSensorPermission = uiState.hasSensorPermission,
            isIgnoringBatteryOptimizations = uiState.isIgnoringBatteryOptimizations,
            onRequestPermission = onRequestPermission,
            onRefresh = onRefreshPermissions,
            onRequestBatteryOptimization = onRequestBatteryOptimization
        )
        
        // 功能开关卡片
        FeatureToggleCard(
            isServiceEnabled = uiState.isServiceEnabled,
            isAutoRotationEnabled = uiState.isAutoRotationEnabled,
            onToggleService = onToggleService,
            onToggleAutoRotation = onToggleAutoRotation
        )
        
        // 当前状态显示
        CurrentStatusCard(uiState)
    }
}

@Composable
private fun DeviceStatusCard(uiState: MainUiState) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "设备状态",
                style = MaterialTheme.typography.titleMedium
            )
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("折叠屏设备:")
                Text(
                    text = if (uiState.isFoldableDevice) "是" else "否",
                    color = if (uiState.isFoldableDevice) MaterialTheme.colorScheme.primary 
                           else MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun PermissionStatusCard(
    hasWriteSettingsPermission: Boolean,
    hasForegroundServicePermission: Boolean,
    hasSensorPermission: Boolean,
    isIgnoringBatteryOptimizations: Boolean,
    onRequestPermission: () -> Unit,
    onRefresh: () -> Unit,
    onRequestBatteryOptimization: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "权限状态",
                style = MaterialTheme.typography.titleMedium
            )
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("修改系统设置:")
                Text(
                    text = if (hasWriteSettingsPermission) "已授权" else "未授权",
                    color = if (hasWriteSettingsPermission) MaterialTheme.colorScheme.primary 
                           else MaterialTheme.colorScheme.error
                )
            }
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("前台服务权限:")
                Text(
                    text = if (hasForegroundServicePermission) "已授权" else "未授权",
                    color = if (hasForegroundServicePermission) MaterialTheme.colorScheme.primary 
                           else MaterialTheme.colorScheme.error
                )
            }
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("传感器权限:")
                Text(
                    text = if (hasSensorPermission) "已授权" else "未授权",
                    color = if (hasSensorPermission) MaterialTheme.colorScheme.primary 
                           else MaterialTheme.colorScheme.error
                )
            }
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("电池优化:")
                Text(
                    text = if (isIgnoringBatteryOptimizations) "已忽略" else "未忽略",
                    color = if (isIgnoringBatteryOptimizations) MaterialTheme.colorScheme.primary 
                           else MaterialTheme.colorScheme.error
                )
            }
            
            if (!hasWriteSettingsPermission) {
                Button(
                    onClick = onRequestPermission,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("请求权限")
                }
            } else {
                OutlinedButton(
                    onClick = onRefresh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("刷新状态")
                }
            }
            
            if (!isIgnoringBatteryOptimizations) {
                OutlinedButton(
                    onClick = onRequestBatteryOptimization,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("请求忽略电池优化")
                }
            }
        }
    }
}

@Composable
private fun FeatureToggleCard(
    isServiceEnabled: Boolean,
    isAutoRotationEnabled: Boolean,
    onToggleService: () -> Unit,
    onToggleAutoRotation: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "功能开关",
                style = MaterialTheme.typography.titleMedium
            )
            
            // 服务开关
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("监控服务")
                    Text(
                        text = if (isServiceEnabled) "已启用" else "已禁用",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = isServiceEnabled,
                    onCheckedChange = { onToggleService() }
                )
            }
            
            Divider()
            
            // 自动旋转开关
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("自动旋转控制")
                    Text(
                        text = if (isAutoRotationEnabled) "已启用" else "已禁用",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = isAutoRotationEnabled,
                    onCheckedChange = { onToggleAutoRotation() }
                )
            }
        }
    }
}

@Composable
private fun CurrentStatusCard(uiState: MainUiState) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "当前状态",
                style = MaterialTheme.typography.titleMedium
            )
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("屏幕旋转:")
                Text(
                    text = if (uiState.currentRotation == 1) "自动" else "锁定",
                    color = if (uiState.currentRotation == 1) MaterialTheme.colorScheme.primary 
                           else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("监控状态:")
                Text(
                    text = if (uiState.isServiceEnabled && uiState.isAutoRotationEnabled) "活跃" else "非活跃",
                    color = if (uiState.isServiceEnabled && uiState.isAutoRotationEnabled) 
                           MaterialTheme.colorScheme.primary 
                           else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
} 