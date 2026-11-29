package com.chroma.studio.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OnlineStatusManagerPresenceGateTest {

    @Test
    fun shouldArmForegroundPresence_isFalse_whenAppNotOpenedInForeground() {
        assertFalse(
            OnlineStatusManager.shouldArmForegroundPresence(
                uid = "user_123",
                isAppInForeground = false,
                hasForegroundSession = false,
                showOnlineStatus = true
            )
        )
        assertFalse(
            OnlineStatusManager.shouldArmForegroundPresence(
                uid = "user_123",
                isAppInForeground = false,
                hasForegroundSession = true,
                showOnlineStatus = true
            )
        )
    }

    @Test
    fun shouldArmForegroundPresence_isFalse_withoutSessionOrHiddenStatusOrBlankUid() {
        assertFalse(
            OnlineStatusManager.shouldArmForegroundPresence(
                uid = "user_123",
                isAppInForeground = true,
                hasForegroundSession = false,
                showOnlineStatus = true
            )
        )
        assertFalse(
            OnlineStatusManager.shouldArmForegroundPresence(
                uid = "user_123",
                isAppInForeground = true,
                hasForegroundSession = true,
                showOnlineStatus = false
            )
        )
        assertFalse(
            OnlineStatusManager.shouldArmForegroundPresence(
                uid = "   ",
                isAppInForeground = true,
                hasForegroundSession = true,
                showOnlineStatus = true
            )
        )
    }

    @Test
    fun shouldArmForegroundPresence_isTrue_onlyDuringActiveForegroundSession() {
        assertTrue(
            OnlineStatusManager.shouldArmForegroundPresence(
                uid = "user_123",
                isAppInForeground = true,
                hasForegroundSession = true,
                showOnlineStatus = true
            )
        )
    }

    @Test
    fun shouldWriteLastSeenOnBackground_isFalse_whenUserNeverOpenedApp() {
        assertFalse(
            OnlineStatusManager.shouldWriteLastSeenOnBackground(
                uid = "user_123",
                hadForegroundSession = false,
                isAppStillForeground = false,
                showOnlineStatus = true
            )
        )
    }

    @Test
    fun shouldWriteLastSeenOnBackground_isFalse_whenUserReturnedBeforeGraceTimeoutOrHidStatus() {
        assertFalse(
            OnlineStatusManager.shouldWriteLastSeenOnBackground(
                uid = "user_123",
                hadForegroundSession = true,
                isAppStillForeground = true,
                showOnlineStatus = true
            )
        )
        assertFalse(
            OnlineStatusManager.shouldWriteLastSeenOnBackground(
                uid = "user_123",
                hadForegroundSession = true,
                isAppStillForeground = false,
                showOnlineStatus = false
            )
        )
    }

    @Test
    fun shouldWriteLastSeenOnBackground_isTrue_whenExitingRealForegroundSession() {
        assertTrue(
            OnlineStatusManager.shouldWriteLastSeenOnBackground(
                uid = "user_123",
                hadForegroundSession = true,
                isAppStillForeground = false,
                showOnlineStatus = true
            )
        )
    }

    @Test
    fun shouldArmForegroundPresence_isFalse_duringFcmColdStartOrNotificationWakeup() {
        // Simulates: process was started by FCM push or foreground notification.
        // isAppInForeground may transiently be true (ProcessLifecycleOwner default),
        // but hasForegroundSession is false because no Activity.onStart() ran yet.
        assertFalse(
            OnlineStatusManager.shouldArmForegroundPresence(
                uid = "user_123",
                isAppInForeground = true,     // transient true before ProcessLifecycleOwner settles
                hasForegroundSession = false,  // never set by setAppForegrounded(true)
                showOnlineStatus = true
            )
        )
        assertFalse(
            OnlineStatusManager.shouldArmForegroundPresence(
                uid = "user_123",
                isAppInForeground = false,
                hasForegroundSession = false,
                showOnlineStatus = true
            )
        )
    }

    @Test
    fun shouldWriteLastSeenOnBackground_isFalse_duringFcmColdStartOrNotificationWakeup() {
        // When process was cold-started by FCM/notification but user never opened the app,
        // hadForegroundSession is false → lastSeen must NOT be written.
        assertFalse(
            OnlineStatusManager.shouldWriteLastSeenOnBackground(
                uid = "user_123",
                hadForegroundSession = false,
                isAppStillForeground = false,
                showOnlineStatus = true
            )
        )
    }

    @Test
    fun parseLastSeenNumber_acceptsPositiveTimestampsAndRejectsNonPositive() {
        assertEquals(1_730_000_000_000L, OnlineStatusManager.parseLastSeenNumber(1_730_000_000_000L))
        assertEquals(1_730_000_000_000L, OnlineStatusManager.parseLastSeenNumber("1730000000000"))
        assertNull(OnlineStatusManager.parseLastSeenNumber(0L))
        assertNull(OnlineStatusManager.parseLastSeenNumber(-1L))
        assertNull(OnlineStatusManager.parseLastSeenNumber("not_a_number"))
    }
}
