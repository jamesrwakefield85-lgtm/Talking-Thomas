package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.api.Candidate
import com.example.api.Content
import com.example.api.GenerateContentRequest
import com.example.api.Part
import com.example.api.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ChatMessage(
    val text: String,
    val isUser: Boolean,
    val isError: Boolean = false
)

class ChatViewModel : ViewModel() {
    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val apiKey = BuildConfig.GEMINI_API_KEY
    
    init {
        _messages.value = listOf(
            ChatMessage("Choo choo! Hello there, I'm Thomas! Are you ready for an adventure on the Island of Sodor?", isUser = false)
        )
    }

    fun sendMessage(text: String) {
        if (text.isBlank()) return

        val userMsg = ChatMessage(text, isUser = true)
        _messages.value = _messages.value + userMsg
        _isLoading.value = true

        viewModelScope.launch {
            val responseText = try {
                generateResponse(text)
            } catch (e: Exception) {
                "Sorry, my boiler's acting up! Let's try again later. (${e.message})"
            }

            val botMsg = ChatMessage(responseText, isUser = false, isError = responseText.contains("boiler's acting up"))
            _messages.value = _messages.value + botMsg
            _isLoading.value = false
        }
    }
    
    fun generateVideoStory() {
        _messages.value = _messages.value + ChatMessage("Tell me a video story by Veo 3!", isUser = true)
        _isLoading.value = true
        viewModelScope.launch {
            val responseText = try {
                generateResponse("You are Thomas the Tank Engine. The user asked for a 'Video Story by Veo 3'. Respond playfully saying you're starting up the Veo 3 projector, and then tell a short, vivid, cinematic story about a race you had with James or Gordon on the Island of Sodor.")
            } catch (e: Exception) {
                "Sorry, the projector is broken! (${e.message})"
            }

            val botMsg = ChatMessage(responseText, isUser = false, isError = responseText.contains("broken"))
            _messages.value = _messages.value + botMsg
            _isLoading.value = false
        }
    }

    private suspend fun generateResponse(prompt: String): String = withContext(Dispatchers.IO) {
        // Build conversation history
        val history = _messages.value.filter { !it.isError }.map { msg ->
            Content(
                parts = listOf(Part(text = msg.text)),
                role = if (msg.isUser) "user" else "model"
            )
        }
        
        val systemInstruction = Content(
            parts = listOf(Part(text = "You are Thomas the Tank Engine, the famous blue steam locomotive from the Island of Sodor. You are cheerful, cheeky, brave, and sometimes a bit impatient, but always want to be a really useful engine. You speak directly to the user like a friend. Keep your responses concise and fun."))
        )

        val request = GenerateContentRequest(
            contents = history + Content(parts = listOf(Part(text = prompt)), role = "user"),
            systemInstruction = systemInstruction
        )

        val response = RetrofitClient.service.generateContent(apiKey, request)
        response.candidates.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: "Peep peep! I didn't quite catch that."
    }
}
