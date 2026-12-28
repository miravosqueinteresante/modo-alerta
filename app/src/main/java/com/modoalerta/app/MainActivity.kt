package com.modoalerta.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.modoalerta.app.data.AndroidSnapshotStorage
import com.modoalerta.app.data.DataStoreSelectedLocationStore
import com.modoalerta.app.data.OkHttpSnapshotRemote
import com.modoalerta.app.data.SnapshotParser
import com.modoalerta.app.data.SnapshotRepository
import com.modoalerta.app.ui.HomeScreen
import com.modoalerta.app.ui.HomeViewModel
import com.modoalerta.app.ui.theme.ModoAlertaTheme
import com.modoalerta.app.util.Dialer
import com.modoalerta.app.util.ExternalLinks
import com.modoalerta.app.util.NewsUrl

class MainActivity : ComponentActivity() {
    private val viewModel: HomeViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val repository = SnapshotRepository(
                    remote = OkHttpSnapshotRemote(baseUrl = BuildConfig.SNAPSHOT_URL),
                    storage = AndroidSnapshotStorage(applicationContext),
                    parser = SnapshotParser,
                    clock = System::currentTimeMillis,
                )
                return HomeViewModel(
                    repository = repository,
                    selectedStore = DataStoreSelectedLocationStore(applicationContext),
                ) as T
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ModoAlertaTheme {
                val state by viewModel.state.collectAsStateWithLifecycle()
                HomeScreen(
                    state = state,
                    onSelectLocation = viewModel::selectLocation,
                    onRefresh = viewModel::refresh,
                    onShowNews = viewModel::setShowNews,
                    onShowSources = viewModel::setShowSources,
                    onShowCrisis = viewModel::setShowCrisis,
                    onRetry = viewModel::load,
                    onOpenUrl = { url -> NewsUrl.openNewsUrl(this, url) },
                    onDial = { number -> Dialer.dial(this, number) },
                    onOpenExternalUrl = { url -> ExternalLinks.openHttps(this, url) },
                )
            }
        }
    }
}
