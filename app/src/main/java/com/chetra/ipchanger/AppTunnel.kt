package com.chetra.ipchanger

import com.wireguard.android.backend.Tunnel

/** One tunnel object reused for every server. Name: max 15 chars, a-z 0-9 _ = + . - */
class AppTunnel(private val tunnelName: String) : Tunnel {
    override fun getName(): String = tunnelName
    override fun onStateChange(newState: Tunnel.State) {}
}
