package com.i3arc.absen.ui.webview

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.i3arc.absen.domain.MyRobinProfile
import com.i3arc.absen.domain.ServiceDestination
import org.json.JSONObject

private val TRUSTED_GEOLOCATION_HOSTS = setOf(
    "mitra.myrobin.id",
    "script.google.com",
    "script.googleusercontent.com"
)

private fun isTrustedGeolocationOrigin(origin: String?): Boolean {
    if (origin.isNullOrBlank()) return false
    val uri = runCatching { Uri.parse(origin.trim()) }.getOrNull() ?: return false
    if (!uri.scheme.equals("https", ignoreCase = true)) return false
    val host = uri.host?.lowercase().orEmpty()
    return host in TRUSTED_GEOLOCATION_HOSTS || host.endsWith(".googleusercontent.com")
}

fun hasLocationPermission(context: Context): Boolean {
    val fineGranted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    val coarseGranted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    return fineGranted || coarseGranted
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServiceWebViewScreen(
    destination: ServiceDestination,
    onMyRobinSessionDetected: () -> Unit = {},
    onMyRobinSessionNotDetected: () -> Unit = {},
    onMyRobinProfileExtracted: (MyRobinProfile) -> Unit = {},
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var canGoBack by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }
    var loadingProgress by remember { mutableIntStateOf(0) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var blockedDecision by remember { mutableStateOf<UrlNavigationDecision.BlockedOrExternalScheme?>(null) }
    var isOnline by remember { mutableStateOf(checkIsOnline(context)) }
    var filePathCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    var pendingGeoOrigin by remember { mutableStateOf<String?>(null) }
    var pendingGeoCallback by remember { mutableStateOf<GeolocationPermissions.Callback?>(null) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = (grants[Manifest.permission.ACCESS_FINE_LOCATION] == true) ||
            (grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true) ||
            hasLocationPermission(context)
        val origin = pendingGeoOrigin
        val callback = pendingGeoCallback
        pendingGeoOrigin = null
        pendingGeoCallback = null
        if (origin != null && callback != null) {
            callback.invoke(origin, granted, false)
        }
    }

    LaunchedEffect(destination) {
        if (!hasLocationPermission(context)) {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val fileChooserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val callback = filePathCallback
        filePathCallback = null
        if (callback != null) {
            val uris = WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data)
            if (uris != null) {
                callback.onReceiveValue(uris)
            } else if (result.resultCode == Activity.RESULT_OK && result.data?.data != null) {
                callback.onReceiveValue(arrayOf(result.data!!.data!!))
            } else {
                callback.onReceiveValue(null)
            }
        }
    }

    DisposableEffect(context) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                isOnline = true
            }

            override fun onLost(network: Network) {
                isOnline = checkIsOnline(context)
            }
        }
        runCatching { cm.registerDefaultNetworkCallback(callback) }
        onDispose {
            runCatching { cm.unregisterNetworkCallback(callback) }
            filePathCallback?.onReceiveValue(null)
            filePathCallback = null
            pendingGeoOrigin = null
            pendingGeoCallback = null
            flushWebViewCookies()
        }
    }

    DisposableEffect(lifecycleOwner, webViewRef) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE,
                Lifecycle.Event.ON_STOP -> {
                    webViewRef?.onPause()
                    flushWebViewCookies()
                }
                Lifecycle.Event.ON_RESUME -> {
                    webViewRef?.onResume()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            flushWebViewCookies()
        }
    }

    BackHandler(enabled = true) {
        val wv = webViewRef
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            flushWebViewCookies()
            onClose()
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = destination.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Sesi login & akses lokasi GPS aktif di dalam aplikasi",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            val wv = webViewRef
                            if (wv != null && wv.canGoBack()) {
                                wv.goBack()
                            } else {
                                flushWebViewCookies()
                                onClose()
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            errorMessage = null
                            webViewRef?.reload()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Muat ulang halaman"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (!isOnline) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("offline_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudOff,
                            contentDescription = "Status offline",
                            tint = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            text = "Perangkat sedang offline. Periksa koneksi internet Anda lalu muat ulang.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            if (isLoading) {
                LinearProgressIndicator(
                    progress = { (loadingProgress.coerceIn(5, 100)) / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("webview_loading")
                        .semantics { contentDescription = "Memuat halaman" }
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                AndroidView(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("service_webview"),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            isNestedScrollingEnabled = true
                            configureSecureWebView(this)
                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    loadingProgress = newProgress
                                    isLoading = newProgress < 100
                                }

                                override fun onGeolocationPermissionsShowPrompt(
                                    origin: String?,
                                    callback: GeolocationPermissions.Callback?
                                ) {
                                    if (callback == null || origin.isNullOrBlank()) return
                                    if (!isTrustedGeolocationOrigin(origin)) {
                                        callback.invoke(origin, false, false)
                                        return
                                    }
                                    if (hasLocationPermission(ctx)) {
                                        callback.invoke(origin, true, false)
                                    } else {
                                        pendingGeoOrigin = origin
                                        pendingGeoCallback = callback
                                        locationPermissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    }
                                }

                                override fun onShowFileChooser(
                                    webView: WebView?,
                                    callback: ValueCallback<Array<Uri>>?,
                                    fileChooserParams: FileChooserParams?
                                ): Boolean {
                                    filePathCallback?.onReceiveValue(null)
                                    filePathCallback = callback
                                    val pickerIntent = runCatching {
                                        fileChooserParams?.createIntent()
                                    }.getOrNull() ?: Intent(Intent.ACTION_GET_CONTENT).apply {
                                        addCategory(Intent.CATEGORY_OPENABLE)
                                        type = "image/*"
                                    }
                                    return try {
                                        fileChooserLauncher.launch(pickerIntent)
                                        true
                                    } catch (_: Exception) {
                                        filePathCallback?.onReceiveValue(null)
                                        filePathCallback = null
                                        false
                                    }
                                }
                            }
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val targetUrl = request?.url?.toString()
                                    return when (val decision = WebViewPolicy.evaluateUrl(targetUrl)) {
                                        is UrlNavigationDecision.AllowInWebView -> false
                                        is UrlNavigationDecision.BlockedOrExternalScheme -> {
                                            blockedDecision = decision
                                            true
                                        }
                                    }
                                }

                                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                    isLoading = true
                                    errorMessage = null
                                    canGoBack = view?.canGoBack() ?: false
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    isLoading = false
                                    canGoBack = view?.canGoBack() ?: false
                                    flushWebViewCookies()
                                
                                    if (destination == ServiceDestination.MY_ROBIN) {
                                        val loadedUrl = url.orEmpty()
                                        val isExplicitLoginUrl = loadedUrl.contains("/login", ignoreCase = true) ||
                                            loadedUrl.contains("/sign-in", ignoreCase = true) ||
                                            loadedUrl.contains("/signin", ignoreCase = true) ||
                                            loadedUrl.contains("/auth", ignoreCase = true)
                                        if (isExplicitLoginUrl) {
                                            onMyRobinSessionNotDetected()
                                        }
                                        val inspectJs = """
                                            (function() {
                                              var hasPassInput = !!document.querySelector('input[type="password"]');
                                              var bodyEl = document.body;
                                              var rawText = '';
                                              if (bodyEl) {
                                                rawText = (typeof bodyEl.innerText === 'string' && bodyEl.innerText.length > 0)
                                                  ? bodyEl.innerText
                                                  : (bodyEl.textContent || '');
                                              }
                                              var txt = rawText.replace(//g, '
');
                                              var looksLoginScreen = hasPassInput ||
                                                txt.indexOf('Masuk ke akun MyRobin') !== -1 ||
                                                txt.indexOf('Email atau Nomor Telepon') !== -1 ||
                                                txt.indexOf('Lupa password anda?') !== -1;
                                              if (looksLoginScreen) {
                                                return JSON.stringify({ status: 'NOT_LOGGED_IN' });
                                              }
                                              var hasIdBadge = /ID-\d+/i.test(txt);
                                              var looksLoggedInScreen =
                                                hasIdBadge ||
                                                txt.indexOf('Perusahaan Anda bekerja') !== -1 ||
                                                txt.indexOf('Pilih Perusahaan') !== -1 ||
                                                txt.indexOf('Absen Masuk') !== -1 ||
                                                txt.indexOf('Absen Pulang') !== -1 ||
                                                txt.indexOf('Kontrak Saya') !== -1 ||
                                                txt.indexOf('Ganti Foto Profil') !== -1 ||
                                                (txt.indexOf('Beranda') !== -1 && txt.indexOf('Absensi') !== -1);
                                              if (!looksLoggedInScreen) {
                                                return JSON.stringify({ status: 'UNKNOWN' });
                                              }
                                              var lines = txt.split('
').map(function(s) { return s.replace(/\s+/g, ' ').trim(); }).filter(Boolean);
                                              var idLine = '';
                                              var jobLine = '';
                                              var fullName = '';
                                              for (var i = 0; i < lines.length; i++) {
                                                var idMatch = lines[i].match(/ID-\d+/i);
                                                if (idMatch) {
                                                  idLine = idMatch[0].toUpperCase();
                                                  break;
                                                }
                                              }
                                              for (var h = 0; h < lines.length; h++) {
                                                if (lines[h] === 'Halo,' && h + 1 < lines.length) {
                                                  var afterHalo = lines[h + 1].trim();
                                                  if (afterHalo.length >= 3 && afterHalo !== 'Ganti Foto Profil' && !/^ID-\d+/i.test(afterHalo)) {
                                                    fullName = afterHalo;
                                                    break;
                                                  }
                                                }
                                              }
                                              var compIdx = lines.indexOf('Perusahaan Anda bekerja');
                                              if (compIdx === -1) {
                                                compIdx = lines.indexOf('Pilih Perusahaan');
                                              }
                                              if (!fullName && compIdx > 0) {
                                                for (var j = compIdx - 1; j >= 0; j--) {
                                                  var cand = lines[j];
                                                  if (cand === 'Halo,' || cand === 'Ganti Foto Profil' || cand.indexOf('Pukul:') !== -1 || cand.indexOf('202') !== -1 || cand.indexOf('Hari ini') !== -1 || cand.indexOf('Kemarin') !== -1 || cand.length < 3) {
                                                    continue;
                                                  }
                                                  fullName = cand;
                                                  break;
                                                }
                                              }
                                              if (!fullName) {
                                                var visibleEls = document.querySelectorAll('h1, h2, h3, h4, span, p, div');
                                                for (var g = 0; g < visibleEls.length; g++) {
                                                  var el = visibleEls[g];
                                                  if (el.children && el.children.length > 0) continue;
                                                  var t = (el.innerText || el.textContent || '').replace(/\s+/g, ' ').trim();
                                                  if (/^[A-Za-z][A-Za-z .'-]{2,38}$/.test(t) &&
                                                      t.indexOf('MyRobin') === -1 &&
                                                      t.indexOf('Beranda') === -1 &&
                                                      t.indexOf('Absensi') === -1 &&
                                                      t.indexOf('Pembayaran') === -1 &&
                                                      t.indexOf('Perusahaan') === -1 &&
                                                      t.indexOf('Pukul') === -1 &&
                                                      t.indexOf('Sabtu') === -1 &&
                                                      t.indexOf('Senin') === -1 &&
                                                      t.indexOf('Selasa') === -1 &&
                                                      t.indexOf('Rabu') === -1 &&
                                                      t.indexOf('Kamis') === -1 &&
                                                      t.indexOf('Jumat') === -1 &&
                                                      t.indexOf('Minggu') === -1) {
                                                    var r = el.getBoundingClientRect();
                                                    if (r.top >= 0 && r.top < 320 && r.height > 0) {
                                                      fullName = t;
                                                      break;
                                                    }
                                                  }
                                                }
                                              }
                                              if (compIdx >= 0) {
                                                for (var k = compIdx + 1; k < Math.min(lines.length, compIdx + 12); k++) {
                                                  var l = lines[k];
                                                  if (/^ID-\d+/i.test(l) ||
                                                      l.indexOf('Absen') !== -1 ||
                                                      l.indexOf('Kota ') === 0 ||
                                                      l.indexOf('Kabupaten ') === 0 ||
                                                      l.indexOf('Lokasi ') === 0 ||
                                                      l.indexOf('Project') !== -1 ||
                                                      l.indexOf('PT ') === 0 ||
                                                      l.indexOf('Pilih ') === 0 ||
                                                      l.indexOf('Hari ini') === 0 ||
                                                      l.indexOf('Kemarin') === 0) {
                                                    continue;
                                                  }
                                                  if (l.length >= 4 && l.length <= 50) {
                                                    jobLine = l;
                                                    break;
                                                  }
                                                }
                                              }
                                              var avatarUrl = '';
                                              var imgs = document.querySelectorAll('img');
                                              for (var m = 0; m < imgs.length; m++) {
                                                var src = imgs[m].currentSrc || imgs[m].src || '';
                                                var rect = imgs[m].getBoundingClientRect();
                                                if (src && rect.top >= 0 && rect.top < 300 && rect.width >= 28 && rect.width <= 160) {
                                                  avatarUrl = src;
                                                  break;
                                                }
                                              }
                                              return JSON.stringify({
                                                status: 'LOGGED_IN',
                                                fullName: fullName,
                                                employeeId: idLine,
                                                jobTitle: jobLine,
                                                avatarUrl: avatarUrl
                                              });
                                            })();
                                        """.trimIndent()
                                        fun handleInspectResponse(rawResult: String?) {
                                            val cleaned = rawResult?.trim().orEmpty()
                                            if (cleaned.isEmpty() || cleaned == "null") return
                                            val jsonStr = runCatching {
                                                if (cleaned.startsWith("\"") && cleaned.endsWith("\"")) {
                                                    JSONObject("{\"v\":$cleaned}").getString("v")
                                                } else {
                                                    cleaned
                                                }
                                            }.getOrDefault(cleaned)
                                            runCatching {
                                                val obj = JSONObject(jsonStr)
                                                when (obj.optString("status")) {
                                                    "NOT_LOGGED_IN" -> onMyRobinSessionNotDetected()
                                                    "LOGGED_IN" -> {
                                                        onMyRobinSessionDetected()
                                                        val profile = MyRobinProfile(
                                                            fullName = obj.optString("fullName"),
                                                            employeeId = obj.optString("employeeId"),
                                                            jobTitle = obj.optString("jobTitle"),
                                                            avatarUrl = obj.optString("avatarUrl")
                                                        )
                                                        if (profile.hasProfile) {
                                                            onMyRobinProfileExtracted(profile)
                                                        }
                                                    }
                                                }
                                            }.onFailure {
                                                when {
                                                    cleaned.contains("NOT_LOGGED_IN") -> onMyRobinSessionNotDetected()
                                                    cleaned.contains("LOGGED_IN") -> onMyRobinSessionDetected()
                                                }
                                            }
                                        }
                                        view?.evaluateJavascript(inspectJs) { raw ->
                                            handleInspectResponse(raw)
                                        }
                                        view?.postDelayed({
                                            view.evaluateJavascript(inspectJs) { rawDelayed ->
                                                handleInspectResponse(rawDelayed)
                                            }
                                        }, 900L)
                                        runCatching {
                                            view?.evaluateJavascript(inspectJs) { handleInspectResponse(it) }
                                            view?.postDelayed({
                                                runCatching {
                                                    view.evaluateJavascript(inspectJs) { handleInspectResponse(it) }
                                                }
                                            }, 750L)
                                            view?.postDelayed({
                                                runCatching {
                                                    view.evaluateJavascript(inspectJs) { handleInspectResponse(it) }
                                                }
                                            }, 2200L)
                                        }
                                    }
                                }

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?
                                ) {
                                    if (request?.isForMainFrame == true) {
                                        isLoading = false
                                        val desc = error?.description?.toString()
                                            ?: "Gagal memuat halaman."
                                        errorMessage = desc
                                    }
                                }
                            }
                            webViewRef = this
                            loadUrl(destination.url)
                        }
                    },
                    update = { view ->
                        if (view.layoutParams?.height != ViewGroup.LayoutParams.MATCH_PARENT) {
                            view.layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        }
                        canGoBack = view.canGoBack()
                    }
                )

                if (errorMessage != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("webview_error_state")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Halaman gagal dimuat",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = errorMessage ?: "Terjadi kesalahan jaringan.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Button(
                                    onClick = {
                                        errorMessage = null
                                        isLoading = true
                                        webViewRef?.reload()
                                    }
                                ) {
                                    Text("Coba Lagi")
                                }
                                OutlinedButton(onClick = {
                                    flushWebViewCookies()
                                    onClose()
                                }) {
                                    Text("Tutup")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    blockedDecision?.let { blocked ->
        AlertDialog(
            onDismissRequest = { blockedDecision = null },
            title = { Text("Tautan Diblokir") },
            text = {
                Text(
                    "${blocked.reason}\n\nURL: ${blocked.url}\n\n" +
                        "Aplikasi menjaga navigasi tetap di dalam WebView HTTPS."
                )
            },
            confirmButton = {
                TextButton(onClick = { blockedDecision = null }) {
                    Text("Mengerti")
                }
            }
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
fun configureSecureWebView(webView: WebView) {
    val cookieManager = CookieManager.getInstance()
    cookieManager.setAcceptCookie(true)
    cookieManager.setAcceptThirdPartyCookies(webView, true)

    webView.settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = true
        databaseEnabled = true
        setGeolocationEnabled(true)
        javaScriptCanOpenWindowsAutomatically = false
        setSupportMultipleWindows(false)
        allowFileAccess = false
        allowContentAccess = false
        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            safeBrowsingEnabled = true
        }
        useWideViewPort = true
        loadWithOverviewMode = true
        builtInZoomControls = true
        displayZoomControls = false
    }
}

fun flushWebViewCookies() {
    runCatching {
        CookieManager.getInstance().flush()
    }
}

private fun checkIsOnline(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val network = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(network) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}
