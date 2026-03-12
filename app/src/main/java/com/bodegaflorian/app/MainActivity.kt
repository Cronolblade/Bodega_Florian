package com.bodegaflorian.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.bodegaflorian.app.auth.ui.login.AutenticacionViewModel
import com.bodegaflorian.app.util.theme.BodegaFlorianTheme
import com.bodegaflorian.app.core.ui.navegacion.NavegacionPrincipal
import com.bodegaflorian.app.notificaciones.VerificadorAlertasWorker
import dagger.hilt.android.AndroidEntryPoint
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.handleDeeplinks
import io.github.jan.supabase.auth.user.UserSession
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var supabase: SupabaseClient

    private val viewModel: AutenticacionViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        programarWorkerAlertas()

        if (intent?.data != null) {
            procesarDeepLink(intent)
        }
        setContent {
            BodegaFlorianTheme {
                val context = LocalContext.current

                LaunchedEffect(Unit) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val permission = Manifest.permission.POST_NOTIFICATIONS
                        if (ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED) {
                            ActivityCompat.requestPermissions(
                                this@MainActivity,
                                arrayOf(permission),
                                101
                            )
                        }
                    }
                }

                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background){
                    NavegacionPrincipal()
                }
            }
        }
    }
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        this.intent = intent
        procesarDeepLink(intent)
    }

    private fun procesarDeepLink(intent: Intent) {
        val data = intent.data ?: return
        val fragment = data.fragment
        val query = data.query

        val errorDescription = obtenerValorParametro(fragment, "error_description")
            ?: obtenerValorParametro(query, "error_description")

        if (errorDescription != null) {
            Toast.makeText(this, "El enlace expiró. Pide uno nuevo.", Toast.LENGTH_LONG).show()
            return
        }

        val esRecuperacion = fragment?.contains("type=recovery") == true ||
                query?.contains("type=recovery") == true

        if (esRecuperacion) {
            viewModel.activarModoRecuperacion()

            lifecycleScope.launch {
                try {
                    val accessToken = obtenerValorParametro(fragment, "access_token")
                    val refreshToken = obtenerValorParametro(fragment, "refresh_token")
                    val expiresIn = obtenerValorParametro(fragment, "expires_in")?.toLongOrNull() ?: 3600L

                    if (accessToken != null && refreshToken != null) {
                        Log.d("DEBUG_RECOVERY", "Tokens encontrados. Obteniendo datos del usuario...")

                        val user = supabase.auth.retrieveUser(accessToken)

                        val session = UserSession(
                            accessToken = accessToken,
                            refreshToken = refreshToken,
                            expiresIn = expiresIn,
                            tokenType = "bearer",
                            user = user,
                            type = "recovery"
                        )
                        supabase.auth.importSession(session)
                    } else {
                        supabase.handleDeeplinks(intent)
                    }

                } catch (_: Exception) {
                    viewModel.desactivarModoRecuperacion()
                    Toast.makeText(this@MainActivity, "Error al procesar el acceso.", Toast.LENGTH_LONG).show()
                }
            }
        } else {
            lifecycleScope.launch {
                try {
                    supabase.handleDeeplinks(intent)
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun obtenerValorParametro(urlSource: String?, key: String): String? {
        if (urlSource == null) return null
        val pairs = urlSource.split("&")
        for (pair in pairs) {
            val parts = pair.split("=")
            if (parts.size >= 2 && parts[0] == key) {
                return parts[1]
            }
        }
        return null
    }

    private fun programarWorkerAlertas() {
        val workManager = WorkManager.getInstance(applicationContext)

        val trabajoInmediato = OneTimeWorkRequestBuilder<VerificadorAlertasWorker>()
            .build()
        workManager.enqueue(trabajoInmediato)

        val trabajoPeriodico = PeriodicWorkRequestBuilder<VerificadorAlertasWorker>(8, TimeUnit.HOURS)
            .build()

        workManager.enqueueUniquePeriodicWork(
            "WorkerAlertasInventario",
            ExistingPeriodicWorkPolicy.UPDATE,
            trabajoPeriodico
        )
    }
}