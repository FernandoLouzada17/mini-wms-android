package com.wms.miniwms

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch

// --- Paleta Moderna Mini-WMS ---
private val WmsBg = Color(0xFF0B1120)
private val WmsSurface = Color(0xFF131C31)
private val WmsSurfaceAlt = Color(0xFF1B2742)
private val WmsBorder = Color(0xFF263554)
private val WmsPrimary = Color(0xFF3B82F6)
private val WmsSuccess = Color(0xFF10B981)
private val WmsWarning = Color(0xFFF59E0B)
private val WmsError = Color(0xFFEF4444)
private val WmsTextPrimary = Color(0xFFF8FAFC)
private val WmsTextMuted = Color(0xFF94A3B8)

private val MiniWmsColorScheme = darkColorScheme(
    primary = WmsPrimary,
    onPrimary = Color.White,
    secondary = WmsSuccess,
    onSecondary = Color.White,
    background = WmsBg,
    onBackground = WmsTextPrimary,
    surface = WmsSurface,
    onSurface = WmsTextPrimary,
    surfaceVariant = WmsSurfaceAlt,
    onSurfaceVariant = WmsTextMuted,
    outline = WmsBorder,
    error = WmsError,
    onError = Color.White
)

@Suppress("DEPRECATION")
private fun vibrarColetor(context: Context, duracaoMs: Long = 80L): Boolean {
    return try {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            manager.defaultVibrator
        } else {
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }

        if (!vibrator.hasVibrator()) return false

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(
                VibrationEffect.createOneShot(duracaoMs, VibrationEffect.DEFAULT_AMPLITUDE)
            )
        } else {
            vibrator.vibrate(duracaoMs)
        }
        true
    } catch (_: Exception) {
        false
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = MiniWmsColorScheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = WmsBg
                ) {
                    AppMiniWms()
                }
            }
        }
    }
}

@Composable
fun AppMiniWms() {
    var ordemSelecionada by remember { mutableStateOf<OrdemConferenciaDto?>(null) }

    if (ordemSelecionada == null) {
        TelaConferenciasPendentes(
            onSelecionarOrdem = { ordemSelecionada = it }
        )
    } else {
        TelaBipagemConferencia(
            ordem = ordemSelecionada!!,
            onVoltar = { ordemSelecionada = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaConferenciasPendentes(onSelecionarOrdem: (OrdemConferenciaDto) -> Unit) {
    var ordens by remember { mutableStateOf<List<OrdemConferenciaDto>>(emptyList()) }
    var carregando by remember { mutableStateOf(true) }
    var erro by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun carregarOrdens() {
        scope.launch {
            carregando = true
            erro = null
            try {
                ordens = WmsRetrofit.api.listarPendentes()
            } catch (e: Exception) {
                erro = "Não foi possível conectar à API na nuvem.\n${e.localizedMessage ?: ""}"
            } finally {
                carregando = false
            }
        }
    }

    LaunchedEffect(Unit) { carregarOrdens() }

    Scaffold(
        containerColor = WmsBg,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = WmsSurface,
                    titleContentColor = WmsTextPrimary
                ),
                title = {
                    Column {
                        Text(
                            text = "Mini-WMS",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 20.sp
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (erro == null) WmsSuccess else WmsError)
                            )
                            Text(
                                text = "Conferência Cega • Nuvem",
                                fontSize = 12.sp,
                                color = WmsTextMuted
                            )
                        }
                    }
                },
                actions = {
                    TextButton(onClick = { carregarOrdens() }) {
                        Text(
                            text = "↻ Atualizar",
                            color = WmsPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            val totalSkus = ordens.sumOf { it.itens.size }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                KpiCard(
                    titulo = "NF-es Pendentes",
                    valor = ordens.size.toString(),
                    corDestaque = WmsPrimary,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    titulo = "SKUs na Fila",
                    valor = totalSkus.toString(),
                    corDestaque = WmsSuccess,
                    modifier = Modifier.weight(1f)
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when {
                    carregando -> Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = WmsPrimary)
                        Text(
                            text = "Sincronizando com o servidor...",
                            color = WmsTextMuted,
                            fontSize = 13.sp
                        )
                    }

                    erro != null -> Card(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = WmsSurface),
                        border = BorderStroke(1.dp, WmsError.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircleBadge(simbolo = "!", cor = WmsError)
                            Text(
                                text = erro!!,
                                color = WmsTextPrimary,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Button(
                                onClick = { carregarOrdens() },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Tentar novamente")
                            }
                        }
                    }

                    ordens.isEmpty() -> Card(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = WmsSurface),
                        border = BorderStroke(1.dp, WmsBorder),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircleBadge(simbolo = "✓", cor = WmsSuccess)
                            Text(
                                text = "Tudo conferido!",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = WmsTextPrimary
                            )
                            Text(
                                text = "Nenhuma NF-e pendente no momento. Importe uma nova nota pelo Painel Web e toque em Atualizar.",
                                color = WmsTextMuted,
                                fontSize = 13.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedButton(
                                onClick = { carregarOrdens() },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("↻ Atualizar lista")
                            }
                        }
                    }

                    else -> LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        item {
                            Text(
                                text = "ORDENS DISPONÍVEIS",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = WmsTextMuted,
                                letterSpacing = 1.sp
                            )
                        }
                        items(ordens) { ordem ->
                            val totalBipado = ordem.itens.sumOf { it.qtdBipada }
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelecionarOrdem(ordem) },
                                colors = CardDefaults.cardColors(containerColor = WmsSurface),
                                border = BorderStroke(1.dp, WmsBorder),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "NF-e ${ordem.numeroNf}",
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = WmsTextPrimary
                                        )
                                        StatusPill(
                                            texto = ordem.status,
                                            cor = WmsWarning
                                        )
                                    }

                                    Text(
                                        text = ordem.fornecedor,
                                        fontSize = 14.sp,
                                        color = WmsTextMuted,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(1.dp)
                                            .background(WmsBorder)
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            InfoChip("${ordem.itens.size} SKUs")
                                            InfoChip("$totalBipado bipados")
                                        }
                                        Text(
                                            text = "Conferir ›",
                                            color = WmsPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaBipagemConferencia(
    ordem: OrdemConferenciaDto,
    onVoltar: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val filaOffline = remember { FilaOffline(context) }

    // Gerador de bipe nativo (liberado automaticamente ao sair da tela)
    val toneGenerator = remember {
        try {
            ToneGenerator(AudioManager.STREAM_MUSIC, 100)
        } catch (_: Exception) {
            null
        }
    }
    DisposableEffect(Unit) {
        onDispose { toneGenerator?.release() }
    }

    var somAtivo by remember { mutableStateOf(true) }
    var pendentesOffline by remember { mutableStateOf(filaOffline.listarPendentes(ordem.ordemId)) }
    var itensServidor by remember { mutableStateOf(ordem.itens) }
    var cameraAberta by remember { mutableStateOf(false) }
    var eanManual by remember { mutableStateOf("") }
    var qtdManual by remember { mutableStateOf("1") }
    var loteAtual by remember { mutableStateOf("L2026-A") }
    var mensagemStatus by remember { mutableStateOf<String?>(null) }
    var tipoStatus by remember { mutableStateOf("info") }
    var resultadoFinal by remember { mutableStateOf<RespostaFinalizarDto?>(null) }
    var processando by remember { mutableStateOf(false) }

    var temPermissaoCamera by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                    PackageManager.PERMISSION_GRANTED
        )
    }
    val pedirPermissao = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedida ->
        temPermissaoCamera = concedida
        if (concedida) cameraAberta = true
    }

    fun emitirFeedbackBipe(tipo: Int = ToneGenerator.TONE_PROP_BEEP, duracaoVibracao: Long = 80L) {
        if (somAtivo) {
            try {
                toneGenerator?.startTone(tipo, 150)
            } catch (_: Exception) {
            }
        }
        val vibrou = vibrarColetor(context, duracaoVibracao)
        if (!vibrou) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    fun registrarBipe(ean: String, qtd: Int) {
        if (ean.isBlank() || qtd <= 0) return
        pendentesOffline = filaOffline.adicionarBipagem(ordem.ordemId, ean.trim(), qtd, loteAtual)
        emitirFeedbackBipe(ToneGenerator.TONE_PROP_BEEP, 80L)
        mensagemStatus = "Bipado: ${ean.trim()} (+$qtd un.) • Salvo na fila offline"
        tipoStatus = "success"
        eanManual = ""
    }

    fun sincronizarAgora() {
        if (pendentesOffline.isEmpty()) {
            mensagemStatus = "Nenhuma bipagem pendente na fila offline."
            tipoStatus = "info"
            return
        }
        scope.launch {
            processando = true
            try {
                val resp = WmsRetrofit.api.sincronizarBipagens(
                    ordem.ordemId,
                    PacoteSincronizacaoDto(pendentesOffline)
                )
                filaOffline.limparFila(ordem.ordemId)
                pendentesOffline = emptyList()

                val atualizada = WmsRetrofit.api.listarPendentes().find { it.ordemId == ordem.ordemId }
                if (atualizada != null) itensServidor = atualizada.itens

                val fora = if (resp.eansForaDaNota.isNotEmpty())
                    " | Fora da nota: ${resp.eansForaDaNota.joinToString()}"
                else ""
                mensagemStatus = "Sincronizado! ${resp.bipagensProcessadas} aceitas, ${resp.duplicadasIgnoradas} duplicadas$fora"
                tipoStatus = if (resp.eansForaDaNota.isNotEmpty()) "warning" else "success"
                emitirFeedbackBipe(ToneGenerator.TONE_PROP_ACK, 120L)
            } catch (e: Exception) {
                mensagemStatus = "Sem conexão: bipagens salvas com segurança no celular."
                tipoStatus = "warning"
                emitirFeedbackBipe(ToneGenerator.TONE_PROP_NACK, 200L)
            } finally {
                processando = false
            }
        }
    }

    fun finalizarAgora() {
        scope.launch {
            processando = true
            try {
                if (pendentesOffline.isNotEmpty()) {
                    WmsRetrofit.api.sincronizarBipagens(
                        ordem.ordemId,
                        PacoteSincronizacaoDto(pendentesOffline)
                    )
                    filaOffline.limparFila(ordem.ordemId)
                    pendentesOffline = emptyList()
                }
                val resposta = WmsRetrofit.api.finalizarConferencia(ordem.ordemId)
                resultadoFinal = resposta
                emitirFeedbackBipe(
                    if (resposta.acuracidade100Porcento) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_NACK,
                    150L
                )
            } catch (e: Exception) {
                mensagemStatus = "Erro ao finalizar: ${e.localizedMessage}"
                tipoStatus = "error"
                emitirFeedbackBipe(ToneGenerator.TONE_PROP_NACK, 200L)
            } finally {
                processando = false
            }
        }
    }

    Scaffold(
        containerColor = WmsBg,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = WmsSurface,
                    titleContentColor = WmsTextPrimary
                ),
                navigationIcon = {
                    TextButton(onClick = onVoltar) {
                        Text(
                            text = "← Voltar",
                            color = WmsPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "NF-e ${ordem.numeroNf}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Text(
                            text = ordem.fornecedor,
                            fontSize = 12.sp,
                            color = WmsTextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    TextButton(onClick = { somAtivo = !somAtivo }) {
                        Text(
                            text = if (somAtivo) "🔊" else "🔇",
                            fontSize = 18.sp
                        )
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = WmsSurface,
                border = BorderStroke(1.dp, WmsBorder),
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        enabled = !processando,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.5.dp,
                            if (pendentesOffline.isNotEmpty()) WmsWarning else WmsBorder
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (pendentesOffline.isNotEmpty()) WmsWarning else WmsTextPrimary
                        ),
                        onClick = { sincronizarAgora() }
                    ) {
                        Text(
                            text = "Sincronizar (${pendentesOffline.size})",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Button(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        enabled = !processando,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WmsSuccess,
                            contentColor = Color.White
                        ),
                        onClick = { finalizarAgora() }
                    ) {
                        if (processando) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = "Finalizar NF",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    modifier = Modifier
                        .weight(1.25f)
                        .height(54.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (cameraAberta) WmsError else WmsPrimary
                    ),
                    onClick = {
                        if (temPermissaoCamera) {
                            cameraAberta = !cameraAberta
                        } else {
                            pedirPermissao.launch(Manifest.permission.CAMERA)
                        }
                    }
                ) {
                    Text(
                        text = if (cameraAberta) "Fechar Câmera" else "Abrir Scanner",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }

                OutlinedTextField(
                    value = loteAtual,
                    onValueChange = { loteAtual = it },
                    label = { Text("Lote", fontSize = 12.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(0.95f)
                )
            }

            if (cameraAberta && temPermissaoCamera) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(2.dp, WmsPrimary, RoundedCornerShape(16.dp))
                ) {
                    ScannerCamera(
                        modifier = Modifier.fillMaxSize(),
                        onCodigoLido = { codigo ->
                            registrarBipe(codigo, qtdManual.toIntOrNull() ?: 1)
                        }
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth(0.82f)
                            .height(2.dp)
                            .background(WmsError.copy(alpha = 0.85f))
                    )
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 8.dp),
                        color = Color.Black.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "Aponte para o código EAN-13",
                            color = Color.White,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = WmsSurface),
                border = BorderStroke(1.dp, WmsBorder),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = eanManual,
                        onValueChange = { eanManual = it },
                        label = { Text("EAN-13 manual", fontSize = 12.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(2.2f)
                    )
                    OutlinedTextField(
                        value = qtdManual,
                        onValueChange = { qtdManual = it.filter { c -> c.isDigit() } },
                        label = { Text("Qtd", fontSize = 12.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(0.9f)
                    )
                    Button(
                        onClick = { registrarBipe(eanManual, qtdManual.toIntOrNull() ?: 1) },
                        modifier = Modifier.height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp)
                    ) {
                        Text("+", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (mensagemStatus != null) {
                val corBanner = when (tipoStatus) {
                    "success" -> WmsSuccess
                    "warning" -> WmsWarning
                    "error" -> WmsError
                    else -> WmsPrimary
                }
                Surface(
                    color = corBanner.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, corBanner.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = mensagemStatus!!,
                            color = WmsTextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "✕",
                            color = WmsTextMuted,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable { mensagemStatus = null }
                                .padding(start = 10.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ITENS DA NOTA (${itensServidor.size})",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = WmsTextMuted,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "Toque no item p/ preencher EAN",
                    fontSize = 11.sp,
                    color = WmsTextMuted
                )
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 8.dp)
            ) {
                items(itensServidor) { item ->
                    val qtdNaFila = pendentesOffline
                        .filter { it.ean13 == item.ean13 }
                        .sumOf { it.quantidade }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { eanManual = item.ean13 },
                        colors = CardDefaults.cardColors(containerColor = WmsSurface),
                        border = BorderStroke(
                            1.dp,
                            if (qtdNaFila > 0) WmsWarning.copy(alpha = 0.6f) else WmsBorder
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = item.descricao,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = WmsTextPrimary
                            )
                            Text(
                                text = "SKU: ${item.sku}  •  EAN: ${item.ean13}",
                                fontSize = 12.sp,
                                color = WmsTextMuted
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(
                                    texto = "Bipado: ${item.qtdBipada}",
                                    cor = if (item.qtdBipada > 0) WmsSuccess else WmsPrimary
                                )
                                if (qtdNaFila > 0) {
                                    StatusPill(
                                        texto = "+$qtdNaFila offline",
                                        cor = WmsWarning
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (resultadoFinal != null) {
        val res = resultadoFinal!!
        AlertDialog(
            onDismissRequest = {},
            properties = DialogProperties(
                dismissOnBackPress = false,
                dismissOnClickOutside = false
            ),
            containerColor = WmsSurface,
            shape = RoundedCornerShape(20.dp),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircleBadge(
                        simbolo = if (res.acuracidade100Porcento) "✓" else "!",
                        cor = if (res.acuracidade100Porcento) WmsSuccess else WmsWarning
                    )
                    Text(
                        text = if (res.acuracidade100Porcento) "Conferência 100% OK" else "Conferência com Divergência",
                        fontWeight = FontWeight.Bold,
                        color = WmsTextPrimary,
                        fontSize = 18.sp
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Status final: ${res.statusFinal}",
                        fontSize = 13.sp,
                        color = WmsTextMuted
                    )
                    if (res.acuracidade100Porcento) {
                        Text(
                            text = "Todas as quantidades bipadas bateram exatamente com a NF-e.",
                            color = WmsTextPrimary
                        )
                    } else {
                        res.divergencias.forEach { div ->
                            Surface(
                                color = WmsSurfaceAlt,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "${div.sku} • ${div.tipo} (${div.diferenca})",
                                        fontWeight = FontWeight.Bold,
                                        color = WmsWarning,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = "Nota: ${div.qtdNota} un.  |  Bipado: ${div.qtdBipada} un.",
                                        fontSize = 12.sp,
                                        color = WmsTextMuted
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    onClick = {
                        resultadoFinal = null
                        onVoltar()
                    }
                ) {
                    Text("Concluir e voltar", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun KpiCard(
    titulo: String,
    valor: String,
    corDestaque: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = WmsSurface),
        border = BorderStroke(1.dp, WmsBorder),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = titulo,
                fontSize = 12.sp,
                color = WmsTextMuted
            )
            Text(
                text = valor,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                color = corDestaque
            )
        }
    }
}

@Composable
private fun StatusPill(texto: String, cor: Color) {
    Surface(
        color = cor.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, cor.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(999.dp)
    ) {
        Text(
            text = texto,
            color = cor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun InfoChip(texto: String) {
    Surface(
        color = WmsSurfaceAlt,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = texto,
            color = WmsTextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun CircleBadge(simbolo: String, cor: Color) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(cor.copy(alpha = 0.18f))
            .border(1.5.dp, cor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = simbolo,
            color = cor,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 18.sp
        )
    }
}