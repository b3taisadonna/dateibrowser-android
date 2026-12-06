package com.b3ta.dateibrowser.core.net

import android.net.Uri
import android.util.Xml
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.xmlpull.v1.XmlPullParser
import java.io.InputStream
import java.io.StringReader
import java.net.URI
import java.util.concurrent.TimeUnit

/**
 * Tiny WebDAV client: PROPFIND for listings, GET for downloads.
 * Works with Nextcloud, ownCloud, Box, pCloud, HiDrive and every other
 * WebDAV-capable cloud, so "cloud storage" really works without vendor SDKs.
 */
class WebDavBrowser {

    private val http = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val propfindBody = """<?xml version="1.0" encoding="utf-8"?>
        <d:propfind xmlns:d="DAV:"><d:prop>
          <d:displayname/><d:getcontentlength/><d:getlastmodified/><d:resourcetype/>
        </d:prop></d:propfind>"""

    fun origin(server: String): String {
        val uri = URI(server.trim())
        val port = if (uri.port > 0) ":" + uri.port else ""
        return uri.scheme + "://" + uri.host + port
    }

    fun basePath(server: String): String {
        val path = URI(server.trim()).path ?: ""
        return if (path.isBlank()) "/" else path.trimEnd('/')
    }

    fun list(server: String, user: String, password: String, path: String): List<RemoteEntry> {
        val request = Request.Builder()
            .url(origin(server) + path)
            .method("PROPFIND", propfindBody.toRequestBody("application/xml; charset=utf-8".toMediaType()))
            .header("Depth", "1")
            .apply { if (user.isNotBlank()) header("Authorization", Credentials.basic(user, password)) }
            .build()
        http.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IllegalStateException("WebDAV HTTP " + response.code)
            return parse(response.body?.string().orEmpty(), path)
        }
    }

    fun download(server: String, user: String, password: String, path: String): InputStream? {
        val request = Request.Builder()
            .url(origin(server) + path)
            .get()
            .apply { if (user.isNotBlank()) header("Authorization", Credentials.basic(user, password)) }
            .build()
        val response = http.newCall(request).execute()
        if (!response.isSuccessful) {
            response.close()
            return null
        }
        return response.body?.byteStream()
    }

    private fun parse(xml: String, currentPath: String): List<RemoteEntry> {
        val parser = Xml.newPullParser()
        parser.setInput(StringReader(xml))
        val out = mutableListOf<RemoteEntry>()
        var href: String? = null
        var display: String? = null
        var size = 0L
        var isDir = false
        var inResponse = false

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name.substringAfter(':').lowercase()) {
                    "response" -> {
                        inResponse = true
                        href = null
                        display = null
                        size = 0L
                        isDir = false
                    }
                    "href" -> if (inResponse) href = parser.nextText()
                    "displayname" -> if (inResponse) display = parser.nextText()
                    "getcontentlength" -> if (inResponse) size = parser.nextText().toLongOrNull() ?: 0L
                    "collection" -> if (inResponse) isDir = true
                }
                XmlPullParser.END_TAG -> if (inResponse && parser.name.substringAfter(':').lowercase() == "response") {
                    inResponse = false
                    val entryHref = href
                    if (entryHref != null && entryHref.trimEnd('/') != currentPath.trimEnd('/')) {
                        val decoded = Uri.decode(entryHref.trimEnd('/'))
                        val name = display?.takeIf { it.isNotBlank() } ?: decoded.substringAfterLast('/')
                        out += RemoteEntry(name, entryHref, isDir, size, 0L)
                    }
                }
            }
            event = parser.next()
        }
        return out.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
    }
}
