package com.Circle.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.Circle.model.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun ProfileSetupScreen(onComplete: () -> Unit) {
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var profilePicUrlInput by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val db = FirebaseFirestore.getInstance()
    val auth = FirebaseAuth.getInstance()
    
    Column(modifier = Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("Setup Profile", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(32.dp))
        OutlinedTextField(value = firstName, onValueChange = { firstName = it }, label = { Text("First Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedTextField(value = lastName, onValueChange = { lastName = it }, label = { Text("Last Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Username") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedTextField(value = profilePicUrlInput, onValueChange = { profilePicUrlInput = it }, label = { Text("Profile Pic URL (Optional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Spacer(modifier = Modifier.height(32.dp))
        if (isLoading) {
            CircularProgressIndicator()
        } else {
            Button(
                onClick = {
                    if (firstName.isBlank() || lastName.isBlank() || username.isBlank()) { Toast.makeText(context, "Please fill required fields", Toast.LENGTH_SHORT).show(); return@Button }
                    isLoading = true
                    val uid = auth.currentUser?.uid ?: java.util.UUID.randomUUID().toString()
                    val pic = if (profilePicUrlInput.isNotBlank()) profilePicUrlInput else "https://ui-avatars.com/api/?name=${firstName}+${lastName}"
                    val userModel = User(uid = uid, firstName = firstName, lastName = lastName, username = username, profilePicUrl = pic, email = "user@example.com")
                    db.collection("users").document(uid).set(userModel)
                        .addOnSuccessListener { isLoading = false; onComplete() }
                        .addOnFailureListener { isLoading = false; onComplete() } // Proceed anyway for dev
                },
                modifier = Modifier.fillMaxWidth().height(56.dp), enabled = firstName.isNotBlank() && lastName.isNotBlank() && username.isNotBlank(), shape = RoundedCornerShape(28.dp)
            ) { Text("Save & Continue", fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
        }
    }
}
