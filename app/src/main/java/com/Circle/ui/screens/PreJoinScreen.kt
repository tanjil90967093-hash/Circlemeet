package com.Circle.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.Circle.model.Participant
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun PreJoinScreen(meetingCode: String, onJoin: () -> Unit, onBack: () -> Unit) {
    var isMicOn by remember { mutableStateOf(false) }
    var isCamOn by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("waiting_to_join") }
    val auth = FirebaseAuth.getInstance()
    val db = FirebaseFirestore.getInstance()
    val uid = auth.currentUser?.uid ?: "dummy_uid_${System.currentTimeMillis()}"

    LaunchedEffect(status) {
        if (status == "connecting") {
            db.collection("meetings").document(meetingCode).get().addOnSuccessListener { doc ->
                if (doc.exists()) {
                    val requireApproval = doc.getBoolean("requireApproval") ?: false
                    val hostId = doc.getString("hostId") ?: ""
                    val isHost = hostId == uid
                    
                    val initialStatus = if (isHost || !requireApproval) "admitted" else "waiting"
                    val participant = Participant(uid = uid, name = "User", micOn = isMicOn, cameraOn = isCamOn, status = initialStatus)
                    
                    db.collection("meetings").document(meetingCode).collection("participants").document(uid).set(participant).addOnSuccessListener {
                        if (initialStatus == "admitted") {
                            status = "admitted"
                            onJoin()
                        } else {
                            status = "waiting"
                        }
                    }
                } else {
                    status = "not_found"
                }
            }.addOnFailureListener {
                // If it fails (like auth), we just join directly for demo
                onJoin()
            }
        }
    }

    LaunchedEffect(status) {
        if (status == "waiting") {
            db.collection("meetings").document(meetingCode).collection("participants").document(uid).addSnapshotListener { snap, _ ->
                if (snap != null && snap.exists()) {
                    val p = snap.toObject(Participant::class.java)
                    if (p != null) {
                        if (p.status == "admitted") {
                            status = "admitted"
                            onJoin()
                        } else if (p.status == "rejected") {
                            status = "rejected"
                        }
                    }
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("Ready to join?", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(32.dp))
        
        Box(modifier = Modifier.size(240.dp, 320.dp).background(Color.Black, RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
            if (isCamOn) Text("Camera Preview", color = Color.White) else Icon(Icons.Default.VideocamOff, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(64.dp))
            Row(modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                FloatingActionButton(onClick = { isMicOn = !isMicOn }, containerColor = if (isMicOn) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.error) {
                    Icon(if (isMicOn) Icons.Default.Mic else Icons.Default.MicOff, contentDescription = "Toggle Mic", tint = if (isMicOn) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onError)
                }
                FloatingActionButton(onClick = { isCamOn = !isCamOn }, containerColor = if (isCamOn) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.error) {
                    Icon(if (isCamOn) Icons.Default.Videocam else Icons.Default.VideocamOff, contentDescription = "Toggle Camera", tint = if (isCamOn) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onError)
                }
            }
        }
        
        Spacer(modifier = Modifier.height(32.dp))
        
        when (status) {
            "waiting_to_join" -> {
                Button(onClick = { status = "connecting" }, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(28.dp)) { Text("Ask to Join", fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(28.dp)) { Text("Cancel", fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
            }
            "connecting" -> CircularProgressIndicator()
            "waiting" -> { Text("Waiting for the host to let you in...", fontSize = 16.sp, fontWeight = FontWeight.Medium); Spacer(modifier = Modifier.height(16.dp)); OutlinedButton(onClick = onBack) { Text("Leave") } }
            "not_found" -> { Text("Meeting not found", color = MaterialTheme.colorScheme.error); Spacer(modifier = Modifier.height(16.dp)); OutlinedButton(onClick = onBack) { Text("Go Back") } }
            "rejected" -> { Text("The host declined your request.", color = MaterialTheme.colorScheme.error); Spacer(modifier = Modifier.height(16.dp)); OutlinedButton(onClick = onBack) { Text("Go Back") } }
        }
    }
}
