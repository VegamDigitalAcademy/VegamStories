package com.vegamstories.app.presentation

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.vegamstories.app.presentation.components.HandRefresh
import com.vegamstories.app.presentation.components.rememberHandRefresh
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Pull to refresh's cartoon hand: the list stays down until the hand has pulled the page up into its fist. */
@OptIn(ExperimentalMaterial3Api::class)
@RunWith(AndroidJUnit4::class)
class HandRefreshTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `while loading the list is held down, and once loaded only after the hand has pulled the page up`() {
        var loading by mutableStateOf(false)
        lateinit var refresh: HandRefresh
        compose.mainClock.autoAdvance = false
        compose.setContent { refresh = rememberHandRefresh(rememberPullToRefreshState(), loading) }
        compose.mainClock.advanceTimeBy(100)
        assertFalse(refresh.showing)

        loading = true
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeBy(1_000)
        assertTrue(refresh.showing)

        loading = false
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeBy(80)
        assertTrue(refresh.showing) // the hand is still closing into a fist
        compose.mainClock.advanceTimeBy(500)
        assertTrue(refresh.showing) // pulling the page up into it, unhurried
        compose.mainClock.advanceTimeBy(500)
        assertFalse(refresh.showing)
    }
}
