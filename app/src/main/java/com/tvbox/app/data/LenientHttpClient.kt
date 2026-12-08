package com.tvbox.app.data

import okhttp3.OkHttpClient
import java.security.SecureRandom
import java.security.cert.X509Certificate
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

/** 老电视 CA 证书库过旧，对视频源请求放宽证书校验。仅用于本 App 的公开源请求。 */
object LenientHttpClient {
    fun create(
        connectTimeoutMs: Long = 15_000,
        readTimeoutMs: Long = 20_000,
    ): OkHttpClient {
        val trustAll = object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        }
        val sslContext = SSLContext.getInstance("TLS")
        sslContext.init(null, arrayOf<TrustManager>(trustAll), SecureRandom())
        return OkHttpClient.Builder()
            .sslSocketFactory(sslContext.socketFactory, trustAll)
            .hostnameVerifier { _, _ -> true }
            .connectTimeout(connectTimeoutMs, java.util.concurrent.TimeUnit.MILLISECONDS)
            .readTimeout(readTimeoutMs, java.util.concurrent.TimeUnit.MILLISECONDS)
            .writeTimeout(readTimeoutMs, java.util.concurrent.TimeUnit.MILLISECONDS)
            .build()
    }
}
