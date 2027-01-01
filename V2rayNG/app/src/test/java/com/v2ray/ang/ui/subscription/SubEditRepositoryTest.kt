package com.v2ray.ang.ui.subscription

import com.v2ray.ang.vm.selectsGroup
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SubEditRepositoryTest {

    @Test
    fun `a subscription added now becomes the group the main screen shows`() {
        assertTrue(selectsGroup(""))
    }

    @Test
    fun `an edit of an existing subscription leaves the shown group alone`() {
        assertFalse(selectsGroup("subscription-id"))
    }
}
