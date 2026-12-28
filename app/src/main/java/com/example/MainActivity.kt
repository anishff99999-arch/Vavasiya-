package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.service.BhavishyaForegroundService
import com.example.ui.BhavishyaApp
import com.example.ui.BhavishyaViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.theme.BhavishyaAITheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE any UI, ViewModels, or Firebase calls.
        configureAppCheck(this, intent)

        // STEP 2: Enable modern edge-to-edge layout & prepare notification channels.
        enableEdgeToEdge()
        BhavishyaForegroundService.ensureChannels(this)

        // STEP 3: Gate app behind Google Sign-In via Credential Manager + Firebase Auth.
        setContent {
            val auth = remember { Firebase.auth }
            var currentUser by remember { mutableStateOf(auth.currentUser) }

            DisposableEffect(auth) {
                val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                    currentUser = firebaseAuth.currentUser
                }
                auth.addAuthStateListener(listener)
                onDispose {
                    auth.removeAuthStateListener(listener)
                }
            }

            val user = currentUser
            if (user == null) {
                BhavishyaAITheme(darkTheme = true) {
                    AuthScreen(
                        onAuthSuccess = {
                            currentUser = auth.currentUser
                        },
                    )
                }
            } else {
                key(user.uid) {
                    val viewModel: BhavishyaViewModel = viewModel(key = user.uid)
                    LaunchedEffect(user.uid) {
                        viewModel.startCloudSyncForUser(user.uid)
                    }
                    BhavishyaApp(viewModel)
                }
            }
        }
    }
}
