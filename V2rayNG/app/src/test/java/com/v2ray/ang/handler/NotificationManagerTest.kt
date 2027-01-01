package com.v2ray.ang.handler

import com.v2ray.ang.R
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class NotificationManagerTest {

    @Test
    fun `each status-bar glyph stands for one state of the connection`() {
        assertEquals(NotificationManager.State.Connected, NotificationManager.stateFor(R.drawable.ic_stat_proxy))
        assertEquals(NotificationManager.State.Connecting, NotificationManager.stateFor(R.drawable.ic_stat_name))
        assertEquals(NotificationManager.State.NoInternet, NotificationManager.stateFor(R.drawable.ic_stat_name_black))
        assertEquals(NotificationManager.State.Stopped, NotificationManager.stateFor(R.drawable.ic_stat_direct))
    }

    @Test
    fun `every state has its own color and words`() {
        val states = NotificationManager.State.entries
        assertEquals(states.size, states.map { it.color }.toSet().size)
        assertEquals(states.size, states.map { it.titleRes }.toSet().size)
        assertEquals(states.size, states.map { it.textRes }.toSet().size)
    }
}
