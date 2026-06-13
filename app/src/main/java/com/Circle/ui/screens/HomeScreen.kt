package com.Circle.ui.screens

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.Circle.model.Meeting
import com.Circle.model.MeetingHistory
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(onJoinMeeting: (String) -> Unit) {
    var joinCode by remember { mutableStateOf("") }
    var requireApproval by remember { mutableStateOf(false) }
    var isCreating by remember { mutableStateOf(false) }
    var currentTab by remember { mutableStateOf(0) }
    var meetingHistory by remember { mutableStateOf<List<MeetingHistory>>(emptyList()) }
    
    val context = LocalContext.current
    val db = FirebaseFirestore.getInstance()
    val auth = FirebaseAuth.getInstance()
    
    LaunchedEffect(currentTab) {
        if (currentTab == 1) {
            val uid = auth.currentUser?.uid ?: return@LaunchedEffect
            db.collection("users").document(uid).collection("history")
                .orderBy("joinedAt", Query.Direction.DESCENDING).get()
                .addOnSuccessListener { snap ->
                    meetingHistory = snap.documents.mapNotNull { it.toObject(MeetingHistory::class.java) }
                }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(when(currentTab) { 1 -> "History"; 2 -> "Profile"; 3 -> "Settings"; else -> "CircleMeet" }, fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primary, titleContentColor = MaterialTheme.colorScheme.onPrimary)
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                NavigationBarItem(selected = currentTab == 0, onClick = { currentTab = 0 }, icon = { Icon(Icons.Default.Home, contentDescription = null) }, label = { Text("Home") })
                NavigationBarItem(selected = currentTab == 1, onClick = { currentTab = 1 }, icon = { Icon(Icons.Default.History, contentDescription = null) }, label = { Text("History") })
                NavigationBarItem(selected = currentTab == 2, onClick = { currentTab = 2 }, icon = { Icon(Icons.Default.Person, contentDescription = null) }, label = { Text("Profile") })
                NavigationBarItem(selected = currentTab == 3, onClick = { currentTab = 3 }, icon = { Icon(Icons.Default.Settings, contentDescription = null) }, label = { Text("Settings") })
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (currentTab) {
                0 -> {
                    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
                        item {
                            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("Create a Meeting", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(checked = requireApproval, onCheckedChange = { requireApproval = it })
                                        Text("Waiting Room (Require user approval)")
                                    }
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Button(
                                        onClick = {
                                            val currentUid = auth.currentUser?.uid ?: UUID.randomUUID().toString()
                                            isCreating = true
                                            val newCode = UUID.randomUUID().toString().take(9).chunked(3).joinToString("-")
                                            val meeting = Meeting(id = newCode, hostId = currentUid, requireApproval = requireApproval, isActive = true)
                                            db.collection("meetings").document(newCode).set(meeting)
                                                .addOnSuccessListener { isCreating = false; onJoinMeeting(newCode) }
                                                .addOnFailureListener { isCreating = false; onJoinMeeting(newCode) } 
                                        },
                                        modifier = Modifier.fillMaxWidth().height(50.dp), enabled = !isCreating
                                    ) {
                                        if (isCreating) CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary)
                                        else { Icon(Icons.Default.VideoCall, contentDescription = null); Spacer(modifier = Modifier.width(8.dp)); Text("New Meeting") }
                                    }
                                }
                            }
                        }
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("Join a Meeting", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(16.dp))
                                    OutlinedTextField(value = joinCode, onValueChange = { joinCode = it }, label = { Text("Meeting Code or Link") }, placeholder = { Text("e.g. abc-def-ghi") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Button(
                                        onClick = {
                                            val code = joinCode.substringAfterLast("/")
                                            if (code.isNotBlank()) onJoinMeeting(code)
                                        },
                                        modifier = Modifier.fillMaxWidth().height(50.dp), enabled = joinCode.isNotBlank()
                                    ) { Text("Join") }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (meetingHistory.isEmpty()) { Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("No meeting history yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) } } 
                    else {
                        LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(meetingHistory) { history ->
                                Card(modifier = Modifier.fillMaxWidth().clickable { onJoinMeeting(history.meetingCode) }) {
                                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.MeetingRoom, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.width(16.dp))
                                        Column {
                                            Text(history.meetingCode, fontWeight = FontWeight.Bold)
                                            Text("Rejoin", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Profile Settings", fontSize = 20.sp) }
                3 -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("App Settings", fontSize = 20.sp) }
            }
        }
    }
}
