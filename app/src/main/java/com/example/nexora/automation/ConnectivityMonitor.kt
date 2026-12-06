package com.example.nexora.automation

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.example.nexora.data.preferences.UserPreferencesRepository
import com.example.nexora.data.repository.NexoraMemoryRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ConnectivityMonitor(
    private val context: Context,
    private val preferencesRepository: UserPreferencesRepository,
    private val memoryRepository: NexoraMemoryRepository,
    private val onOnlineGreetingSpoken: (String) -> Unit
) {
    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _isOnline = MutableStateFlow(checkCurrentConnectivity())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            handleConnectivityUpdate(isNetworkValidated())
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            val online = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            handleConnectivityUpdate(online)
        }

        override fun onLost(network: Network) {
            handleConnectivityUpdate(checkCurrentConnectivity())
        }
    }

    fun start() {
        val current = checkCurrentConnectivity()
        _isOnline.value = current
        scope.launch {
            preferencesRepository.recordConnectivityTransition(current)
        }
        try {
            connectivityManager.registerDefaultNetworkCallback(networkCallback)
        } catch (_: Exception) {
        }
    }

    fun stop() {
        try {
            connectivityManager.unregisterNetworkCallback(networkCallback)
        } catch (_: Exception) {
        }
    }

    private fun handleConnectivityUpdate(online: Boolean) {
        val changed = _isOnline.value != online
        _isOnline.value = online
        if (!changed) return

        scope.launch {
            val transitionedFromOfflineToOnline = preferencesRepository.recordConnectivityTransition(online)
            val settings = preferencesRepository.getCurrentSettings()
            if (transitionedFromOfflineToOnline) {
                val greeting = "হ্যালো! NEXORA AI আবার অনলাইনে প্রস্তুত। তোমার কী কাজ আছে?"
                memoryRepository.logNotification(
                    title = "NEXORA AI অনলাইন",
                    body = greeting,
                    type = "CONNECTIVITY"
                )
                if (settings.onlineNotificationsEnabled) {
                    NexoraNotificationHelper.showOnlineGreetingNotification(context)
                }
                if (settings.spokenOnlineGreetingEnabled) {
                    onOnlineGreetingSpoken(greeting)
                }
            } else if (!online) {
                memoryRepository.logNotification(
                    title = "অফলাইন মোড সক্রিয়",
                    body = "ইন্টারনেট সংযোগ বিচ্ছিন্ন। স্থানীয় ডিভাইস কমান্ডগুলো সক্রিয় রয়েছে।",
                    type = "CONNECTIVITY"
                )
            }
        }
    }

    fun checkCurrentConnectivity(): Boolean = isNetworkValidated()

    private fun isNetworkValidated(): Boolean {
        val network = connectivityManager.activeNetwork ?: return false
        val caps = connectivityManager.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))
    }
}
