package com.mayank.focuslab.security

import android.app.Activity
import android.view.WindowManager
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.runtime.Composable

/**
 * Global anti-copy protection matching `fl-no-copy-js`:
 * - Disables text selection and long-press copy menus outside editable TextFields.
 * - Optional FLAG_SECURE window protection against screenshots/screen recording.
 */
@Composable
fun AntiCopySurface(content: @Composable () -> Unit) {
    DisableSelection {
        content()
    }
}

fun Activity.applyFlagSecure(enabled: Boolean) {
    if (enabled) {
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
    } else {
        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }
}
