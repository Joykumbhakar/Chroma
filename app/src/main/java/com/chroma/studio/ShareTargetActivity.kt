package com.chroma.studio

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.chroma.studio.data.IncomingShareParser
import com.chroma.studio.ui.components.ToastManager
import kotlinx.coroutines.launch

/**
 * Dedicated transparent trampoline Activity receiving external Android Share Sheet intents
 * (`ACTION_SEND`, `ACTION_SEND_MULTIPLE`, and Direct Share shortcuts).
 *
 * Isolating share intents from [HomeActivity] prevents Android from nesting Oscellion inside
 * external Gallery/Files tasks and stages transient `content://` URIs immediately before OS
 * temporary read permissions expire.
 */
class ShareTargetActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        routeIncomingShareIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        routeIncomingShareIntent(intent)
    }

    @OptIn(
        androidx.compose.material3.ExperimentalMaterial3Api::class,
        androidx.compose.foundation.ExperimentalFoundationApi::class
    )
    private fun routeIncomingShareIntent(incoming: Intent?) {
        if (incoming == null) {
            finish()
            return
        }
        val action = incoming.action
        if (action != Intent.ACTION_SEND && action != Intent.ACTION_SEND_MULTIPLE) {
            finish()
            return
        }

        lifecycleScope.launch {
            val staged = IncomingShareParser.parseAndStageShareIntent(applicationContext, incoming)
            if (staged != null) {
                if (staged.rejectedOversizedCount > 0 && !staged.hasUris && !staged.hasText) {
                    ToastManager.showToast("Shared files exceed the 100 MB limit")
                    finish()
                    return@launch
                }
                if (staged.rejectedOversizedCount > 0) {
                    ToastManager.showToast(
                        "${staged.rejectedOversizedCount} oversized file(s) (>100 MB) were skipped"
                    )
                }
                AppIntentManager.dispatchIncomingShare(staged)

                val homeIntent = Intent(this@ShareTargetActivity, HomeActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                    putExtra(EXTRA_FROM_SHARE_TRAMPOLINE, staged.id)
                }
                startActivity(homeIntent)
            } else {
                ToastManager.showToast("Nothing readable was shared")
            }
            finish()
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }

    companion object {
        const val EXTRA_FROM_SHARE_TRAMPOLINE = "extra_from_share_trampoline"
    }
}
