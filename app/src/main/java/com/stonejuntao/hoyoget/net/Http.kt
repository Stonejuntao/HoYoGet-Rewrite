package com.stonejuntao.hoyoget.net

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** OkHttp 薄封装：返回 JSON + 响应头（人机验证挑战在响应头 X-Rpc-Aigis 里）。 */
object Http {

    private val JSON = "application/json; charset=utf-8".toMediaType()

    val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    class ApiException(val code: Int, message: String) : Exception(message)

    class JsonResponse(
        val json: JSONObject,
        val headers: Map<String, String>,
        val httpCode: Int,
    ) {
        fun header(name: String): String? =
            headers.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value

        fun retcode(): Int = json.optInt("retcode", -1)
        fun message(): String = json.optString("message")
    }

    private fun buildRequest(url: String, headers: Map<String, String>): Request.Builder {
        val b = Request.Builder().url(url)
        headers.forEach { (k, v) -> b.header(k, v) }
        return b
    }

    fun getJson(url: String, headers: Map<String, String> = emptyMap()): JsonResponse {
        val req = buildRequest(url, headers).get().build()
        return execute(req)
    }

    fun postJson(url: String, body: JSONObject, headers: Map<String, String> = emptyMap()): JsonResponse {
        val req = buildRequest(url, headers)
            .post(body.toString().toRequestBody(JSON))
            .build()
        return execute(req)
    }

    fun postForm(url: String, body: String, headers: Map<String, String> = emptyMap()): JsonResponse {
        val req = buildRequest(url, headers)
            .post(body.toRequestBody("application/x-www-form-urlencoded; charset=utf-8".toMediaType()))
            .build()
        return execute(req)
    }

    fun getText(url: String, headers: Map<String, String> = emptyMap()): String {
        val req = buildRequest(url, headers).get().build()
        client.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw ApiException(resp.code, "HTTP ${resp.code}")
            return text
        }
    }

    private fun execute(req: Request): JsonResponse {
        client.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            val json = try {
                JSONObject(text)
            } catch (_: Exception) {
                throw ApiException(resp.code, "响应解析失败: ${text.take(200)}")
            }
            val map = HashMap<String, String>()
            resp.headers.names().forEach { name -> resp.headers[name]?.let { map[name] = it } }
            return JsonResponse(json, map, resp.code)
        }
    }
}