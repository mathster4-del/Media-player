package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import com.universal.player.MainActivity as UniversalMainActivity

/**
 * Legacy compatibility entry point kept under com.example namespace;
 * forwards directly to com.universal.player.MainActivity.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        startActivity(Intent(this, UniversalMainActivity::class.java))
        finish()
    }
}
