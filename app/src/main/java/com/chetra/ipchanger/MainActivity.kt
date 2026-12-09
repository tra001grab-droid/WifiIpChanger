package com.chetra.ipchanger

import android.net.Uri
import android.net.VpnService
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.wireguard.android.backend.GoBackend
import com.wireguard.android.backend.Tunnel
import com.wireguard.config.Config
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : AppCompatActivity() {

    private lateinit var backend: GoBackend
    private val tunnel = AppTunnel("ipchanger")
    private var currentServer: String? = null
    private var afterVpnPermission: (() -> Unit)? = null

    private lateinit var ipText: TextView
    private lateinit var locationText: TextView
    private lateinit var statusText: TextView
    private lateinit var countText: TextView
    private lateinit var progress: ProgressBar
    private lateinit var generateBtn: Button
    private lateinit var importBtn: Button
    private lateinit var disconnectBtn: Button
    private lateinit var clearBtn: Button

    private val configDir: File get() = File(filesDir, "configs").apply { mkdirs() }

    private val vpnPermission =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val next = afterVpnPermission
            afterVpnPermission = null
            if (result.resultCode == RESULT_OK) next?.invoke()
            else statusText.text = getString(R.string.permission_denied)
        }

    private val pickConfigs =
        registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
            if (uris.isNotEmpty()) importConfigs(uris)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        backend = GoBackend(applicationContext)

        ipText = findViewById(R.id.ipText)
        locationText = findViewById(R.id.locationText)
        statusText = findViewById(R.id.statusText)
        countText = findViewById(R.id.countText)
        progress = findViewById(R.id.progress)
        generateBtn = findViewById(R.id.generateBtn)
        importBtn = findViewById(R.id.importBtn)
        disconnectBtn = findViewById(R.id.disconnectBtn)
        clearBtn = findViewById(R.id.clearBtn)

        generateBtn.setOnClickListener { generate() }
        importBtn.setOnClickListener { pickConfigs.launch(arrayOf("*/*")) }
        disconnectBtn.setOnClickListener { disconnect() }
        clearBtn.setOnClickListener {
            configDir.listFiles()?.forEach { it.delete() }
            updateCount()
        }

        updateCount()
        lifecycleScope.launch { showIp() }
    }

    private fun serverFiles(): List<File> =
        configDir.listFiles { f -> f.isFile && f.name.endsWith(".conf", ignoreCase = true) }
            ?.toList().orEmpty()

    private fun updateCount() {
        countText.text = getString(R.string.server_count, serverFiles().size)
    }

    private fun setBusy(busy: Boolean) {
        progress.visibility = if (busy) View.VISIBLE else View.GONE
        generateBtn.isEnabled = !busy
        disconnectBtn.isEnabled = !busy
        importBtn.isEnabled = !busy
        clearBtn.isEnabled = !busy
    }

    /** The GENERATE button: connect to a random server different from the current one. */
    private fun generate() {
        val files = serverFiles()
        if (files.isEmpty()) {
            statusText.text = getString(R.string.no_configs)
            return
        }
        // Android asks the user once to allow this app to create a VPN.
        VpnService.prepare(this)?.let { intent ->
            afterVpnPermission = { generate() }
            vpnPermission.launch(intent)
            return
        }

        val pick = files.filter { it.name != currentServer }.ifEmpty { files }.random()
        val label = pick.nameWithoutExtension
        setBusy(true)
        statusText.text = getString(R.string.connecting, label)

        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val config = pick.inputStream().use { Config.parse(it) }
                    if (backend.getState(tunnel) == Tunnel.State.UP) {
                        backend.setState(tunnel, Tunnel.State.DOWN, null)
                    }
                    backend.setState(tunnel, Tunnel.State.UP, config)
                }
                currentServer = pick.name
                statusText.text = getString(R.string.connected, label)
                delay(1500) // give the tunnel a moment before checking the IP
                showIp()
            } catch (e: Exception) {
                statusText.text = getString(R.string.error, e.message ?: e.javaClass.simpleName)
            } finally {
                setBusy(false)
            }
        }
    }

    private fun disconnect() {
        setBusy(true)
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    backend.setState(tunnel, Tunnel.State.DOWN, null)
                }
                currentServer = null
                statusText.text = getString(R.string.disconnected)
                delay(1000)
                showIp()
            } catch (e: Exception) {
                statusText.text = getString(R.string.error, e.message ?: e.javaClass.simpleName)
            } finally {
                setBusy(false)
            }
        }
    }

    private suspend fun showIp() {
        ipText.text = getString(R.string.checking)
        locationText.text = ""
        try {
            val info = fetchIpInfo()
            ipText.text = info.optString("ip", "—")
            locationText.text = listOf(
                info.optString("city"),
                info.optString("country"),
                info.optString("org")
            ).filter { it.isNotBlank() }.joinToString(" · ")
        } catch (e: Exception) {
            ipText.text = "—"
            locationText.text = getString(R.string.ip_error)
        }
    }

    private suspend fun fetchIpInfo(): JSONObject = withContext(Dispatchers.IO) {
        var last: Exception? = null
        repeat(3) {
            try {
                val conn = URL("https://ipinfo.io/json").openConnection() as HttpURLConnection
                conn.connectTimeout = 8000
                conn.readTimeout = 8000
                conn.setRequestProperty("Accept", "application/json")
                try {
                    return@withContext JSONObject(conn.inputStream.bufferedReader().readText())
                } finally {
                    conn.disconnect()
                }
            } catch (e: Exception) {
                last = e
                delay(1000)
            }
        }
        throw last ?: IOException("unknown")
    }

    private fun importConfigs(uris: List<Uri>) {
        lifecycleScope.launch {
            var ok = 0
            var bad = 0
            withContext(Dispatchers.IO) {
                for (uri in uris) {
                    try {
                        val bytes = contentResolver.openInputStream(uri)!!.use { it.readBytes() }
                        Config.parse(ByteArrayInputStream(bytes)) // validate
                        var name = displayName(uri) ?: "server_${System.currentTimeMillis()}"
                        name = name.replace(Regex("[^A-Za-z0-9._-]"), "_")
                        if (!name.endsWith(".conf", ignoreCase = true)) name += ".conf"
                        File(configDir, name).writeBytes(bytes)
                        ok++
                    } catch (e: Exception) {
                        bad++
                    }
                }
            }
            Toast.makeText(this@MainActivity, getString(R.string.imported, ok, bad), Toast.LENGTH_LONG).show()
            updateCount()
        }
    }

    private fun displayName(uri: Uri): String? =
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
}
