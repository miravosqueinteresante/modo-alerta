package com.modoalerta.app

import android.content.Intent
import android.net.Uri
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
import com.modoalerta.app.data.SnapshotParser
import com.modoalerta.app.data.SnapshotRemote
import com.modoalerta.app.data.SnapshotRepository
import com.modoalerta.app.ui.HomeScreen
import com.modoalerta.app.ui.HomeViewModel
import com.modoalerta.app.ui.theme.ModoAlertaTheme
import java.io.IOException

class MainActivity : ComponentActivity() {
    private val viewModel: HomeViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val repository = SnapshotRepository(
                    remote = SnapshotRemote { throw IOException("Red remota se habilita en M2.8") },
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
                    onRetry = viewModel::load,
                    onOpenUrl = ::openExternalUrl,
                )
            }
        }
    }

    private fun openExternalUrl(url: String) {
        runCatching {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }
}
