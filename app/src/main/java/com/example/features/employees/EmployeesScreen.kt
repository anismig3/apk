package com.example.features.employees

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.database.UserEntity
import com.example.core.localization.AppStrings
import com.example.core.localization.ArenaFormatters
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.CyberArenaDataState

@Composable
fun EmployeesScreen(
    strings: AppStrings,
    currency: String,
    data: CyberArenaDataState,
    currentUserId: Long,
    canManage: Boolean,
    onBack: () -> Unit,
    onAddEmployee: (String, String, Long) -> Unit,
    onUpdatePin: (Long, String) -> Unit,
    onToggleActive: (Long, Boolean) -> Unit,
    onDeleteEmployee: (Long) -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }
    var pinTarget by remember { mutableStateOf<UserEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<UserEntity?>(null) }
    val rolesById = remember(data.roles) { data.roles.associateBy { it.id } }

    Scaffold(
        containerColor = BgPrimary,
        floatingActionButton = {
            if (canManage && data.roles.isNotEmpty()) {
                FloatingActionButton(
                    onClick = { showAdd = true },
                    containerColor = AccentViolet,
                    contentColor = TextPrimary,
                    modifier = Modifier.testTag("add_employee_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = strings.addEmployee)
                }
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding).background(BgPrimary)) {
            SubScreenHeader(
                strings.employees,
                onBack,
                subtitle = ArenaFormatters.ltr("${data.users.size} staff")
            )
            LazyColumn(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 88.dp)
            ) {
                items(data.users, key = { it.id }) { u ->
                    val role = rolesById[u.roleId]
                    val isOwner = role?.code == "OWNER"
                    val isSelf = u.id == currentUserId
                    val salesHandled = data.transactions.filter { it.userId == u.id }.sumOf { it.totalDzd }
                    val sessionsStarted = data.sessions.count { it.startedByUserId == u.id }
                    ArenaCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(u.fullName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(strings.roleDisplay(role?.code ?: ""), style = MaterialTheme.typography.bodySmall, color = AccentCyanBright)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (canManage) {
                                    IconButton(
                                        onClick = { pinTarget = u },
                                        modifier = Modifier.testTag("employee_pin_${u.id}")
                                    ) {
                                        Icon(Icons.Default.Pin, contentDescription = "Change PIN", tint = AccentCyanBright)
                                    }
                                }
                                if (canManage && !isOwner && !isSelf) {
                                    IconButton(
                                        onClick = { deleteTarget = u },
                                        modifier = Modifier.testTag("employee_delete_${u.id}")
                                    ) {
                                        Icon(
                                            Icons.Default.DeleteOutline,
                                            contentDescription = strings.deleteEmployee,
                                            tint = StatusDanger
                                        )
                                    }
                                    Switch(
                                        checked = u.active,
                                        onCheckedChange = { onToggleActive(u.id, it) }
                                    )
                                } else {
                                    StatusPill(if (u.active) strings.activeLabel else "OFF", if (u.active) StatusSuccess else StatusDanger)
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                "${strings.totalSessionsLabel}: ${ArenaFormatters.formatNumber(sessionsStarted)}",
                                style = MonoTextStyle.copy(fontSize = 11.sp, color = TextSecondary)
                            )
                            Text(
                                ArenaFormatters.formatDzd(salesHandled, currency),
                                style = MonoTextStyle.copy(fontSize = 12.sp, color = StatusSuccess)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAdd && data.roles.isNotEmpty()) {
        var fullName by remember { mutableStateOf("") }
        var pin by remember { mutableStateOf("") }
        var roleId by remember { mutableStateOf(data.roles.firstOrNull { it.code != "OWNER" }?.id ?: data.roles.first().id) }

        AlertDialog(
            onDismissRequest = { showAdd = false },
            containerColor = CardSurface,
            title = { Text(strings.addEmployee, color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ArenaTextField(fullName, { fullName = it }, strings.fullName)
                    ArenaTextField(pin, { pin = it.filter(Char::isDigit).take(4) }, "PIN (4 digits)")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(data.roles) { r ->
                            FilterChip(selected = roleId == r.id, onClick = { roleId = r.id }, label = { Text(strings.roleDisplay(r.code)) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = fullName.isNotBlank() && pin.length == 4,
                    onClick = {
                        onAddEmployee(fullName, pin, roleId)
                        showAdd = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentViolet)
                ) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(strings.cancel, color = TextSecondary) } }
        )
    }

    pinTarget?.let { target ->
        var newPin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { pinTarget = null },
            containerColor = CardSurface,
            title = { Text("PIN · ${target.fullName}", color = TextPrimary) },
            text = {
                ArenaTextField(newPin, { newPin = it.filter(Char::isDigit).take(4) }, "New 4-digit PIN")
            },
            confirmButton = {
                Button(
                    enabled = newPin.length == 4,
                    onClick = {
                        onUpdatePin(target.id, newPin)
                        pinTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentCyan)
                ) { Text(strings.save, color = BgPrimary) }
            },
            dismissButton = { TextButton(onClick = { pinTarget = null }) { Text(strings.cancel, color = TextSecondary) } }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = CardSurface,
            icon = { Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = StatusDanger) },
            title = { Text(strings.deleteEmployeeConfirmTitle, color = StatusDanger) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(target.fullName, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                    Text(strings.deleteEmployeeConfirmDesc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteEmployee(target.id)
                        deleteTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusDanger),
                    modifier = Modifier.testTag("confirm_delete_employee_button")
                ) { Text(strings.delete, color = TextPrimary, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text(strings.cancel, color = TextSecondary) } }
        )
    }
}

