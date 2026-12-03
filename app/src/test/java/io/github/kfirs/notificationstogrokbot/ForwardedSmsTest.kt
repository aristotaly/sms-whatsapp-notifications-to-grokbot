package io.github.kfirs.notificationstogrokbot

import io.github.kfirs.notificationstogrokbot.notify.ForwardedSms
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ForwardedSmsTest {
    @Test
    fun matchesOnlyForwardedBodies() {
        ForwardedSms.add("Your code is  123456, do not share it with anyone")
        assertTrue(ForwardedSms.covers("Your code is 123456, do not share it with anyone"))
        assertTrue(ForwardedSms.covers("Your code is 123456, do not…"))
        assertFalse(ForwardedSms.covers("code"))
        assertFalse(ForwardedSms.covers("Some other message"))
        assertFalse(ForwardedSms.covers("   "))
    }
}
