package com.v2ray.ang.dto

import java.io.Serializable

/**
 * Ghand Sheckan: the bytes the running core moved in the last second, up and down, proxy and direct
 * together; sent once a second from the daemon to the screen, see [com.v2ray.ang.AppConfig.MSG_TRAFFIC_SPEED].
 */
data class TrafficSpeed(
    val upBytesPerSecond: Long = 0,
    val downBytesPerSecond: Long = 0,
) : Serializable
