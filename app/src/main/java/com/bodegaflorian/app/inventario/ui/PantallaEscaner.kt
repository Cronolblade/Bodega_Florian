package com.bodegaflorian.app.inventario.ui

import android.Manifest
import android.annotation.SuppressLint
import android.graphics.Rect
import android.util.Log
import android.view.ViewGroup
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors

@OptIn(ExperimentalPermissionsApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PantallaEscaner(
    onCodigoLeido: (String) -> Unit,
    onVolver: () -> Unit
) {
    val permisoCamara = rememberPermissionState(permission = Manifest.permission.CAMERA)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Escanear Código") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = Color.Blue,
                    navigationIconContentColor = Color.Gray
                )
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.Center
        ) {
            if (permisoCamara.status.isGranted) {
                CamaraPreview(onCodigoLeido = onCodigoLeido)
            } else {
                Button(onClick = { permisoCamara.launchPermissionRequest() }) {
                    Text("Permitir acceso a la cámara")
                }
            }
        }
    }
}

@Composable
fun CamaraPreview(onCodigoLeido: (String) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var analisisActivo by remember { mutableStateOf(true) }

    var linternaEncendida by remember{ mutableStateOf(false)}
    var objetoCamara by remember{ mutableStateOf<Camera?>(null)}

    val tamanoEscaneoDp = 250.dp

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                PreviewView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }
            },
            modifier = Modifier.fillMaxSize(),
            update = { previewView ->
                val cameraProviderFuture = ProcessCameraProvider.getInstance(context)

                cameraProviderFuture.addListener({
                    val cameraProvider = cameraProviderFuture.get()

                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }

                    val resolutionSelector = ResolutionSelector.Builder()
                        .setResolutionStrategy(
                            ResolutionStrategy(
                                android.util.Size(1280, 720),
                                ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                            )
                        )
                        .build()

                    val imageAnalyzer = ImageAnalysis.Builder()
                        .setResolutionSelector(resolutionSelector)
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                        .also {
                            it.setAnalyzer(Executors.newSingleThreadExecutor()) { imageProxy ->
                                procesarImagenConArea(
                                    imageProxy = imageProxy,
                                    onExito = { codigo ->
                                        if (analisisActivo) {
                                            analisisActivo = false
                                            ContextCompat.getMainExecutor(context).execute {
                                                onCodigoLeido(codigo)
                                            }
                                        }
                                    }
                                )
                            }
                        }

                    try {
                        cameraProvider.unbindAll()
                        val camara = cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            imageAnalyzer
                        )
                        objetoCamara = camara
                    } catch (e: Exception) {
                        Log.e("ESCANER", "Error al vincular cámara", e)
                    }
                }, ContextCompat.getMainExecutor(context))
            }
        )
        OverlayEscaneo(tamanoEscaneoDp)

        IconButton(
            onClick = {
                linternaEncendida = !linternaEncendida
                objetoCamara?.cameraControl?.enableTorch(linternaEncendida)
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 50.dp)
                .size(60.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.2f))
        ){
            Icon(
                imageVector = if(linternaEncendida) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                contentDescription = "Linterna",
                tint = if(linternaEncendida) Color.Yellow else Color.White,
                modifier = Modifier.size(30.dp)
            )
        }
    }
}

@Composable
fun OverlayEscaneo(tamanoCuadro: androidx.compose.ui.unit.Dp) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val anchoCanvas = size.width
        val altoCanvas = size.height
        val tamanoPx = tamanoCuadro.toPx()

        val izquierda = (anchoCanvas - tamanoPx) / 2
        val arriba = (altoCanvas - tamanoPx) / 2

        drawRect(
            color = Color.Black.copy(alpha = 0.6f),
            size = size
        )

        drawRoundRect(
            color = Color.Transparent,
            topLeft = Offset(izquierda, arriba),
            size = Size(tamanoPx, tamanoPx),
            cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
            blendMode = BlendMode.Clear
        )

        drawRoundRect(
            color = Color.White,
            topLeft = Offset(izquierda, arriba),
            size = Size(tamanoPx, tamanoPx),
            cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
            style = Stroke(width = 4.dp.toPx())
        )

        drawLine(
            color = Color.Red.copy(alpha = 0.8f),
            start = Offset(izquierda + 20, altoCanvas / 2),
            end = Offset(izquierda + tamanoPx - 20, altoCanvas / 2),
            strokeWidth = 2.dp.toPx()
        )
    }
}

@SuppressLint("UnsafeOptInUsageError")
fun procesarImagenConArea(
    imageProxy: ImageProxy,
    onExito: (String) -> Unit
) {
    val mediaImage = imageProxy.image
    if (mediaImage != null) {
        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)

        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_EAN_13,
                Barcode.FORMAT_EAN_8,
                Barcode.FORMAT_UPC_A,
                Barcode.FORMAT_UPC_E,
                Barcode.FORMAT_CODE_128,
                Barcode.FORMAT_QR_CODE
            )
            .build()

        val scanner = BarcodeScanning.getClient(options)

        scanner.process(image)
            .addOnSuccessListener { barcodes ->
                for (barcode in barcodes) {
                    val rawValue = barcode.rawValue
                    val boundingBox = barcode.boundingBox

                    if (rawValue != null && boundingBox != null) {

                        if (esCodigoValidoEnCentro(boundingBox, imageProxy.width, imageProxy.height)) {

                            if (esCodigoIntegro(rawValue, barcode.format)) {
                                onExito(rawValue)
                                break
                            }
                        }
                    }
                }
            }
            .addOnFailureListener {
                // Falla silenciosa
            }
            .addOnCompleteListener {
                imageProxy.close()
            }
    } else {
        imageProxy.close()
    }
}

fun esCodigoValidoEnCentro(box: Rect, imageWidth: Int, imageHeight: Int): Boolean {
    val margenX = imageWidth * 0.2
    val margenY = imageHeight * 0.2

    return box.left > margenX &&
            box.right < (imageWidth - margenX) &&
            box.top > margenY &&
            box.bottom < (imageHeight - margenY)
}


fun esCodigoIntegro(codigo: String, formato: Int): Boolean {
    if (codigo.length < 3) return false

    return when (formato) {
        Barcode.FORMAT_EAN_13,
        Barcode.FORMAT_EAN_8,
        Barcode.FORMAT_UPC_A,
        Barcode.FORMAT_UPC_E -> validarDigitoVerificador(codigo)
        else -> true
    }
}

fun validarDigitoVerificador(codigo: String): Boolean {
    if (!codigo.all { it.isDigit() }) return true

    try {
        val digitoVerificadorReal = codigo.last().toString().toInt()
        val cuerpo = codigo.substring(0, codigo.length - 1)

        val cuerpoInvertido = cuerpo.reversed()
        var suma = 0

        cuerpoInvertido.forEachIndexed { index, char ->
            val num = char.toString().toInt()
            val multiplicador = if (index % 2 == 0) 3 else 1
            suma += num * multiplicador
        }

        val modulo = suma % 10
        val digitoCalculado = if (modulo == 0) 0 else 10 - modulo

        return digitoVerificadorReal == digitoCalculado
    } catch (_: Exception) {
        return false
    }
}