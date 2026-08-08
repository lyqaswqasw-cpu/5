package com.example.data.api

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object GeminiService {
    private const val TAG = "GeminiService"
    
    private val client = OkHttpClient.Builder()
        .connectTimeout(90, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(90, TimeUnit.SECONDS)
        .build()

    suspend fun getResponse(
        prompt: String,
        isThinkingMode: Boolean = false,
        conversationHistory: List<Pair<String, String>> = emptyList() // Pair<SenderId, Content>
    ): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext "خطأ: لم يتم ضبط مفتاح Gemini API. الرجاء إدخاله في لوحة أسرار AI Studio (Secrets panel) لتفعيل المساعد الذكي! 💜"
        }

        val modelName = if (isThinkingMode) "gemini-3.1-pro-preview" else "gemini-3.5-flash"
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent?key=$apiKey"

        try {
            // Build the contents array
            val contentsArray = JSONArray()

            // 1. Add system instruction or guidelines
            val systemIntro = "You are Loop AI Companion, a friendly, intelligent, and highly composed AI inside the Loop purple social media application. You speak beautifully, objectively, and use purple emojis occasionally (💜, ✨, 📱, 🪐, 🌌). Answer the user's queries inside a social chat context. If the user turns on Thinking Mode, they expect deep, comprehensive, highly logical reasoning, or complete code solutions."
            
            // 2. Add history if any
            conversationHistory.forEach { (sender, text) ->
                val role = if (sender == "loop_ai") "model" else "user"
                val contentObj = JSONObject().apply {
                    put("role", role)
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply { put("text", text) })
                    })
                }
                contentsArray.put(contentObj)
            }

            // 3. Add the current prompt
            val currentContentObj = JSONObject().apply {
                put("role", "user")
                put("parts", JSONArray().apply {
                    put(JSONObject().apply { put("text", prompt) })
                })
            }
            contentsArray.put(currentContentObj)

            // Construct main payload
            val rootJson = JSONObject().apply {
                put("contents", contentsArray)
                
                // Set system instruction
                put("systemInstruction", JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply { put("text", systemIntro) })
                    })
                })

                // Construct GenerationConfig
                val config = JSONObject()
                if (isThinkingMode) {
                    val thinkingConfig = JSONObject().apply {
                        put("thinkingLevel", "HIGH")
                    }
                    config.put("thinkingConfig", thinkingConfig)
                }
                put("generationConfig", config)
            }

            val requestBody = rootJson.toString().toRequestBody("application/json".toMediaType())
            val request = Request.Builder()
                .url(url)
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string() ?: ""
                Log.d(TAG, "Gemini Raw Response: $bodyStr")
                
                if (!response.isSuccessful) {
                    return@withContext "عذراً، حدث خطأ أثناء الاتصال بالخادم. رمز الخطأ: ${response.code}\n${bodyStr.take(150)}"
                }

                val jsonResponse = JSONObject(bodyStr)
                val candidates = jsonResponse.optJSONArray("candidates")
                if (candidates != null && candidates.length() > 0) {
                    val firstCandidate = candidates.getJSONObject(0)
                    val content = firstCandidate.optJSONObject("content")
                    if (content != null) {
                        val parts = content.optJSONArray("parts")
                        if (parts != null && parts.length() > 0) {
                            val firstPart = parts.getJSONObject(0)
                            return@withContext firstPart.optString("text", "لم أستطع معالجة الإجابة.")
                        }
                    }
                }
                return@withContext "لم أحصل على إجابة صالحة من نموذج الذكاء الاصطناعي."
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in Gemini call", e)
            return@withContext "حدث خطأ أثناء معالجة طلبك: ${e.localizedMessage ?: "خطأ غير معروف"}"
        }
    }
}
