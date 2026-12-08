package com.devsocial.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.devsocial.app.ui.DevSocialApp
import com.devsocial.app.ui.theme.DevSocialTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { DevSocialTheme { DevSocialApp() } }
    }
}
