package com.dips.adblocktest.diag

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dips.adblocktest.ui.theme.AppTheme
import java.io.File

/** Shows the captured crash stack trace. Runs in the separate `:crash` process. */
class CrashActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val trace = intent.getStringExtra(EXTRA_TRACE)
            ?: runCatching { File(filesDir, CRASH_FILE).readText() }.getOrNull()
            ?: "(no crash trace captured)"
        setContent {
            AppTheme(dark = true) {
                Surface(Modifier.fillMaxSize()) {
                    Column(Modifier.safeDrawingPadding().padding(16.dp)) {
                        Text("AdBlock Test crashed", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "Please send this report to the developer.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(onClick = {
                            getSystemService(ClipboardManager::class.java)
                                .setPrimaryClip(ClipData.newPlainText("crash", trace))
                            Toast.makeText(this@CrashActivity, "Copied", Toast.LENGTH_SHORT).show()
                        }, Modifier.padding(vertical = 12.dp)) { Text("Copy report") }
                        SelectionContainer(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                            Text(trace, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }

    companion object {
        const val EXTRA_TRACE = "trace"
        const val CRASH_FILE = "last_crash.txt"
    }
}
