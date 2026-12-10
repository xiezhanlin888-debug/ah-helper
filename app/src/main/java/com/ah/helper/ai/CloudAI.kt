package com.ah.helper.ai

import android.graphics.Bitmap
import android.util.Base64
import com.ah.helper.util.Prefs
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream

/**
 * 云端视觉模型：把整帧丢进去，让它直接回答牌面与阶段。
 * 兼容 Gemini generateContent 与 OpenAI /chat/completions。
 */
object CloudAI {

    private val client = OkHttpClient.Builder().build()
    private val json = "application/json".toMediaType()

    private const val PROMPT = """
你是牌桌画面解析器。看这张百家乐/棋牌截图，只输出 JSON，不要任何解释：
{"game":"baccarat|card|none","player":["S10","H8"],"banker":["D9","C7"],
 "stage":"betting|dealing|result","balance":0,"bet":"player|banker|tie|null",
 "hand":["3","4","7"],"last":null,"confidence":0.0}
规则：牌用 花色首字母 S/H/D/C + 点数(A,2-9,10,J,Q,K)；认不出就留空数组。
""".trimIndent()

    fun analyze(frame: Bitmap): JSONObject? {
        val key = Prefs.cloudKey
        if (key.isBlank()) return null

        val b64 = frame.toJpegB64(70)
        val body: String
        val url: String

        if (Prefs.cloudProvider == "openai") {
            url = (Prefs.cloudEndpoint.ifBlank { "https://api.openai.com/v1" }).trimEnd('/') + "/chat/completions"
            body = JSONObject().apply {
                put("model", Prefs.cloudModel.ifBlank { "gpt-4o-mini" })
                put("temperature", 0.0)
                put("response_format", JSONObject().put("type", "json_object"))
                put("messages", JSONArray().apply {
                    put(JSONObject().put("role", "user").put("content", JSONArray().apply {
                        put(JSONObject().put("type", "text").put("text", PROMPT))
                        put(JSONObject().put("type", "image_url").put("image_url",
                            JSONObject().put("url", "data:image/jpeg;base64,$b64")))
                    }))
                })
            }.toString()
        } else {
            val model = Prefs.cloudModel.ifBlank { "gemini-2.0-flash" }
            val base = Prefs.cloudEndpoint.ifBlank { "https://generativelanguage.googleapis.com/v1beta" }
            url = "$base/models/$model:generateContent?key=$key"
            body = JSONObject().apply {
                put("contents", JSONArray().put(JSONObject().put("parts", JSONArray().apply {
                    put(JSONObject().put("text", PROMPT))
                    put(JSONObject().put("inline_data", JSONObject()
                        .put("mime_type", "image/jpeg").put("data", b64)))
                })))
                put("generationConfig", JSONObject().put("temperature", 0.0))
            }.toString()
        }

        return runCatching {
            val req = Request.Builder().url(url)
                .addHeader("Authorization", "Bearer $key")
                .post(body.toRequestBody(json))
                .build()
            val text = client.newCall(req).execute().use { it.body?.string() ?: "" }
            val raw = extractText(text) ?: return null
            JSONObject(raw.substring(raw.indexOf('{'), raw.lastIndexOf('}') + 1))
        }.getOrNull()
    }

    private fun extractText(resp: String): String? = runCatching {
        val o = JSONObject(resp)
        o.optJSONArray("candidates")?.optJSONObject(0)
            ?.optJSONObject("content")?.optJSONArray("parts")?.optJSONObject(0)?.optString("text")
            ?: o.optJSONArray("choices")?.optJSONObject(0)
                ?.optJSONObject("message")?.optString("content")
    }.getOrNull()

    private fun Bitmap.toJpegB64(q: Int): String {
        val out = ByteArrayOutputStream()
        compress(Bitmap.CompressFormat.JPEG, q, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }
}
