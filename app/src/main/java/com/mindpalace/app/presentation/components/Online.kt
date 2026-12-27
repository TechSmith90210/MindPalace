package com.mindpalace.app.presentation.components

import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/** True while the phone has a network that should reach the internet. */
@Composable
fun rememberOnline(): State<Boolean> {
    val context = LocalContext.current
    val networks = remember { context.getSystemService(ConnectivityManager::class.java) }
    return produceState(networks.reachesInternet(networks.activeNetwork)) {
        val changes = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                value = true
            }

            override fun onLost(network: Network) {
                value = false
            }
        }
        networks.registerDefaultNetworkCallback(changes)
        awaitDispose { networks.unregisterNetworkCallback(changes) }
    }
}

private fun ConnectivityManager.reachesInternet(network: Network?): Boolean =
    getNetworkCapabilities(network)
        ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
