package app.tgcompose.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.tgcompose.data.model.CallRecord
import app.tgcompose.data.model.Contact
import app.tgcompose.ui.components.Avatar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactsScreen(
    contacts: List<Contact>,
    onOpenChat: (Long) -> Unit,
    bottomContentPadding: Dp = 16.dp,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("联系人", fontWeight = FontWeight.SemiBold) },
                actions = {
                    IconButton(onClick = {}) { Icon(Icons.Filled.Search, contentDescription = "搜索") }
                    IconButton(onClick = {}) { Icon(Icons.Filled.PersonAdd, contentDescription = "添加联系人") }
                },
            )
        }
    ) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize(), contentPadding = PaddingValues(bottom = bottomContentPadding)) {
            item {
                ContactEntry(Icons.Filled.Group, "新建群组")
                ContactEntry(Icons.Filled.Campaign, "新建频道")
                ContactEntry(Icons.Filled.PersonAdd, "邀请好友")
                HorizontalDivider()
                Text("所有联系人", fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(16.dp))
            }
            items(contacts.sortedByDescending { it.online }, key = { it.id }) { contact ->
                Row(
                    Modifier.fillMaxWidth().clickable { onOpenChat(contact.id) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Avatar(title = contact.name, online = contact.online)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(contact.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            contact.username?.let { "$it · ${contact.lastSeen}" } ?: contact.lastSeen,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (contact.online) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                HorizontalDivider(Modifier.padding(start = 80.dp))
            }
        }
    }
}

@Composable
private fun ContactEntry(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
) {
    Row(
        Modifier.fillMaxWidth().clickable {}.padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(28.dp))
        Spacer(Modifier.width(16.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CallsScreen(calls: List<CallRecord>, bottomContentPadding: Dp = 16.dp) {
    Scaffold(
        topBar = {
            TopAppBar(title = { Text("通话", fontWeight = FontWeight.SemiBold) })
        }
    ) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize(), contentPadding = PaddingValues(bottom = bottomContentPadding)) {
            item {
                Text(
                    "通话记录（演示数据；真实通话需接入 TDLib VoIP）",
                    Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(calls, key = { it.id }) { call ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Avatar(title = call.name)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            call.name, fontWeight = FontWeight.SemiBold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                            color = if (call.missed) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurface,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (call.outgoing) Icons.AutoMirrored.Filled.CallMade
                                else Icons.AutoMirrored.Filled.CallReceived,
                                contentDescription = null, modifier = Modifier.size(16.dp),
                                tint = if (call.missed) MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.primary,
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(call.time, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    IconButton(onClick = {}) {
                        Icon(
                            if (call.video) Icons.Filled.Videocam else Icons.Filled.Call,
                            contentDescription = "回拨", tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                HorizontalDivider(Modifier.padding(start = 80.dp))
            }
        }
    }
}
