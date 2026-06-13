package com.Circle.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.Circle.model.ChatMessage
import com.Circle.model.Meeting
import com.Circle.model.Participant
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeetingRoomScreen(meetingCode: String, onLeave: () -> Unit) {
    val context = LocalContext.current
    val db = FirebaseFirestore.getInstance()
    val auth = FirebaseAuth.getInstance()
    val uid = auth.currentUser?.uid ?: "dummy_uid_${System.currentTimeMillis()}"

    var meeting by remember { mutableStateOf<Meeting?>(null) }
    var participants by remember { mutableStateOf<List<Participant>>(emptyList()) }
    var waitingUsers by remember { mutableStateOf<List<Participant>>(emptyList()) }
    var myParticipant by remember { mutableStateOf<Participant?>(null) }
    var messages by remember { mutableStateOf<List<ChatMessage>>(emptyList()) }

    var expandedReactions by remember { mutableStateOf(false) }
    var showChat by remember { mutableStateOf(false) }
    var showParticipantsList by remember { mutableStateOf(false) }
    var chatInput by remember { mutableStateOf("") }

    val isHost = meeting?.hostId == uid

    LaunchedEffect(Unit) {
        db.collection("meetings").document(meetingCode).addSnapshotListener { snap, _ ->
            if (snap != null && snap.exists()) {
                meeting = snap.toObject(Meeting::class.java)
            }
        }
        db.collection("meetings").document(meetingCode).collection("participants").addSnapshotListener { snap, _ ->
            if (snap != null) {
                val all = snap.documents.mapNotNull { it.toObject(Participant::class.java) }
                participants = all.filter { it.status == "admitted" }
                waitingUsers = all.filter { it.status == "waiting" }
                myParticipant = all.find { it.uid == uid }
            }
        }
        db.collection("meetings").document(meetingCode).collection("chat")
            .orderBy("timestamp", Query.Direction.ASCENDING).addSnapshotListener { snap, _ ->
                if (snap != null) messages = snap.documents.mapNotNull { it.toObject(ChatMessage::class.java) }
            }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Code: $meetingCode", fontSize = 16.sp) },
                actions = {
                    IconButton(onClick = {
                        val link = "https://circlemeet.com/join/$meetingCode"
                        val sendIntent = Intent().apply { action = Intent.ACTION_SEND; putExtra(Intent.EXTRA_TEXT, "Join my CircleMeet meeting: $link"); type = "text/plain" }
                        context.startActivity(Intent.createChooser(sendIntent, null))
                    }) { Icon(Icons.Default.Share, contentDescription = "Share") }
                    if (isHost) IconButton(onClick = { showParticipantsList = true }) { Icon(Icons.Default.People, contentDescription = "Manage") }
                    IconButton(onClick = { showChat = !showChat }) { Icon(Icons.Default.Chat, contentDescription = "Chat") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Black, titleContentColor = Color.White, actionIconContentColor = Color.White)
            )
        },
        bottomBar = {
            BottomAppBar(containerColor = Color.Black, contentColor = Color.White) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    val micOn = myParticipant?.micOn == true
                    val camOn = myParticipant?.cameraOn == true
                    IconButton(onClick = { myParticipant?.let { db.collection("meetings").document(meetingCode).collection("participants").document(uid).update("micOn", !micOn) } }) { Icon(if (micOn) Icons.Default.Mic else Icons.Default.MicOff, contentDescription = "Mic") }
                    IconButton(onClick = { myParticipant?.let { db.collection("meetings").document(meetingCode).collection("participants").document(uid).update("cameraOn", !camOn) } }) { Icon(if (camOn) Icons.Default.Videocam else Icons.Default.VideocamOff, contentDescription = "Camera") }
                    FloatingActionButton(onClick = { onLeave() }, containerColor = MaterialTheme.colorScheme.error) { Icon(Icons.Default.CallEnd, contentDescription = "End Call", tint = MaterialTheme.colorScheme.onError) }
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().background(Color.Black).padding(padding)) {
            LazyVerticalGrid(columns = GridCells.Fixed(if (participants.size > 2) 2 else 1), modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(participants) { p ->
                    Box(modifier = Modifier.aspectRatio(3f / 4f).background(Color.DarkGray, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                        Text(p.name, color = Color.White)
                        if (!p.micOn) Icon(Icons.Default.MicOff, contentDescription = null, tint = Color.Red, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp))
                    }
                }
            }

            if (showChat) {
                Box(modifier = Modifier.fillMaxHeight().fillMaxWidth(0.8f).align(Alignment.CenterEnd).background(MaterialTheme.colorScheme.surface).padding(16.dp)) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("In-call messages", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            IconButton(onClick = { showChat = false }) { Icon(Icons.Default.Close, contentDescription = "Close Chat") }
                        }
                        Divider()
                        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            items(messages) { msg ->
                                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                    Text(msg.senderName, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                                    Text(msg.text, fontSize = 14.sp)
                                }
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(value = chatInput, onValueChange = { chatInput = it }, modifier = Modifier.weight(1f), placeholder = { Text("Send a message...") }, singleLine = true)
                            Spacer(modifier = Modifier.width(8.dp))
                            IconButton(onClick = {
                                if (chatInput.isNotBlank() && myParticipant != null) {
                                    val msg = ChatMessage(id = UUID.randomUUID().toString(), senderId = uid, senderName = myParticipant!!.name, text = chatInput)
                                    db.collection("meetings").document(meetingCode).collection("chat").document(msg.id).set(msg)
                                    chatInput = ""
                                }
                            }) { Icon(Icons.Default.Send, contentDescription = "Send", tint = MaterialTheme.colorScheme.primary) }
                        }
                    }
                }
            }
            
            if (showParticipantsList && isHost) {
                 Box(modifier = Modifier.fillMaxHeight().fillMaxWidth(0.85f).align(Alignment.CenterStart).background(MaterialTheme.colorScheme.surface).padding(16.dp)) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Host Controls", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            IconButton(onClick = { showParticipantsList = false }) { Icon(Icons.Default.Close, contentDescription = "Close") }
                        }
                        Button(onClick = { participants.filter{ it.uid != uid }.forEach { p -> db.collection("meetings").document(meetingCode).collection("participants").document(p.uid).update("micOn", false) } }, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) { Text("Mute All") }
                        Divider()
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            items(participants) { p ->
                                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(p.name + if (p.uid == uid) " (You)" else "")
                                    if (p.uid != uid) {
                                        IconButton(onClick = { db.collection("meetings").document(meetingCode).collection("participants").document(p.uid).delete() }) {
                                            Icon(Icons.Default.RemoveCircleOutline, tint = Color.Red, contentDescription = "Remove")
                                        }
                                    }
                                }
                            }
                        }
                    }
                 }
            }

            if (isHost && waitingUsers.isNotEmpty() && !showParticipantsList) {
                val firstWaiting = waitingUsers.first()
                AlertDialog(
                    onDismissRequest = {},
                    title = { Text("Someone wants to join") },
                    text = { Text("${firstWaiting.name} wants to join the meeting.") },
                    confirmButton = { TextButton(onClick = { db.collection("meetings").document(meetingCode).collection("participants").document(firstWaiting.uid).update("status", "admitted") }) { Text("Admit") } },
                    dismissButton = { TextButton(onClick = { db.collection("meetings").document(meetingCode).collection("participants").document(firstWaiting.uid).update("status", "rejected") }) { Text("Deny") } }
                )
            }
        }
    }
}
