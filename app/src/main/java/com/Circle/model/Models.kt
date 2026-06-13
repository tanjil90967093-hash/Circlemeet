package com.Circle.model

data class User(
    val uid: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val username: String = "",
    val profilePicUrl: String = "",
    val email: String = ""
)

data class Meeting(
    val id: String = "",
    val hostId: String = "",
    val requireApproval: Boolean = false,
    val isActive: Boolean = true
)

data class Participant(
    val uid: String = "",
    val name: String = "",
    val micOn: Boolean = false,
    val cameraOn: Boolean = false,
    val isRaisingHand: Boolean = false,
    val reaction: String = "", // e.g. "👍", "❤️", "👏", "😂"
    val status: String = "waiting" // "waiting", "admitted", "rejected", "joined"
)

data class ChatMessage(
    val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

data class MeetingHistory(
    val id: String = "",
    val meetingCode: String = "",
    val joinedAt: Long = System.currentTimeMillis(),
    val durationMin: Int = 0
)
