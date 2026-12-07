package com.reduto.pmerj.ui.occurrences

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reduto.pmerj.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun OccurrenceEvidencePanel(
    occurrence: OccurrenceDetail,
    onChanged: () -> Unit,
    enabled: Boolean = true,
    onBusyChanged: (Boolean) -> Unit = {}
) {

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var ocupado by remember(occurrence.id) {
        mutableStateOf(false)
    }

    var mensagem by remember(occurrence.id) {
        mutableStateOf<String?>(null)
    }

    var sucesso by remember {
        mutableStateOf(false)
    }

    var imagem by remember(occurrence.id) {
        mutableStateOf<Bitmap?>(null)
    }

    var nomeImagem by remember {
        mutableStateOf("")
    }

    var remover by remember(occurrence.id) {
        mutableStateOf<OccurrenceEvidence?>(null)
    }

    val podeEditar =
        occurrence.podeEditar && enabled && !ocupado

    val seletor = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->

        if (
            uri != null &&
            podeEditar &&
            occurrence.evidencias.size <
                OccurrenceLimits.MAX_EVIDENCIAS
        ) {

            ocupado = true
                                onBusyChanged(true)
            mensagem = null

            scope.launch {

                try {

                    val token =
                        SessionManager.getAccessToken(context)

                    if (token.isNullOrBlank()) {
                        sucesso = false
                        mensagem = "Sessão expirada."
                        return@launch
                    }

                    val resultado =
                        EvidenceManager.adicionarEvidencia(
                            context = context,
                            token = token,
                            ocorrenciaId = occurrence.id,
                            uri = uri
                        )

                    sucesso = resultado.success
                    mensagem = resultado.message

                    onChanged()

                } finally {
                    ocupado = false
                                onBusyChanged(false)
                }
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = OccurrencePanel
        )
    ) {

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Text(
                text = "Evidências da ocorrência",
                color = OccurrenceWhite,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "${occurrence.evidencias.size}/5 imagens anexadas",
                color = OccurrenceBlue,
                fontSize = 13.sp
            )

            LinearProgressIndicator(
                progress = {
                    occurrence.evidencias.size
                        .coerceIn(0, 5) / 5f
                },
                modifier = Modifier.fillMaxWidth(),
                color = OccurrenceBlue
            )

            if (occurrence.evidencias.isEmpty()) {

                Text(
                    text = "Nenhuma evidência anexada.",
                    color = OccurrenceSilver,
                    fontSize = 13.sp
                )
            }

            occurrence.evidencias
                .sortedBy { it.ordem }
                .forEach { evidencia ->

                    HorizontalDivider(
                        color = OccurrenceSilver.copy(
                            alpha = 0.15f
                        )
                    )

                    Text(
                        text = "Print ${evidencia.ordem}",
                        color = OccurrenceWhite,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = evidencia.nomeArquivo,
                        color = OccurrenceSilver,
                        fontSize = 12.sp
                    )

                    Text(
                        text = "${(evidencia.tamanhoBytes + 1023) / 1024} KB",
                        color = OccurrenceSilver,
                        fontSize = 12.sp
                    )

                    val status = when {
                        evidencia.removendo ->
                            "REMOÇÃO PENDENTE"

                        evidencia.confirmado ->
                            "CONFIRMADA"

                        else ->
                            "ENVIO PENDENTE"
                    }

                    Text(
                        text = status,
                        color = if (
                            evidencia.confirmado &&
                            !evidencia.removendo
                        ) {
                            OccurrenceGreen
                        } else {
                            OccurrenceYellow
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )

                    if (
                        evidencia.confirmado &&
                        !evidencia.removendo
                    ) {

                        OutlinedButton(
                            onClick = {

                                ocupado = true
                                onBusyChanged(true)
                                mensagem = null

                                scope.launch {

                                    try {

                                        val token =
                                            SessionManager
                                                .getAccessToken(context)

                                        if (token.isNullOrBlank()) {
                                            sucesso = false
                                            mensagem = "Sessão expirada."
                                            return@launch
                                        }

                                        val resultado =
                                            EvidenceManager
                                                .carregarEvidencia(
                                                    token,
                                                    evidencia
                                                )

                                        val bytes = resultado.data

                                        if (
                                            resultado.success &&
                                            bytes != null
                                        ) {

                                            val bitmap =
                                                withContext(
                                                    Dispatchers.Default
                                                ) {

                                                    val bounds =
                                                        BitmapFactory.Options()
                                                            .apply {
                                                                inJustDecodeBounds = true
                                                            }

                                                    BitmapFactory.decodeByteArray(
                                                        bytes,
                                                        0,
                                                        bytes.size,
                                                        bounds
                                                    )

                                                    if (
                                                        bounds.outWidth <= 0 ||
                                                        bounds.outHeight <= 0
                                                    ) {
                                                        null
                                                    } else {

                                                        var sample = 1

                                                        while (
                                                            bounds.outWidth / sample > 2048 ||
                                                            bounds.outHeight / sample > 2048
                                                        ) {
                                                            sample *= 2
                                                        }

                                                        BitmapFactory.decodeByteArray(
                                                            bytes,
                                                            0,
                                                            bytes.size,
                                                            BitmapFactory.Options().apply {
                                                                inSampleSize = sample
                                                            }
                                                        )
                                                    }
                                                }

                                            if (bitmap != null) {
                                                nomeImagem =
                                                    evidencia.nomeArquivo

                                                imagem = bitmap
                                            } else {
                                                sucesso = false
                                                mensagem =
                                                    "Não foi possível visualizar a imagem."
                                            }

                                        } else {
                                            sucesso = false
                                            mensagem = resultado.message
                                        }

                                    } finally {
                                        ocupado = false
                                onBusyChanged(false)
                                    }
                                }
                            },
                            enabled = enabled && !ocupado,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Visualizar print")
                        }
                    }

                    if (
                        occurrence.podeEditar &&
                        !evidencia.confirmado &&
                        !evidencia.removendo
                    ) {

                        OutlinedButton(
                            onClick = {

                                ocupado = true
                                onBusyChanged(true)
                                mensagem = null

                                scope.launch {

                                    try {

                                        val token =
                                            SessionManager
                                                .getAccessToken(context)

                                        if (token.isNullOrBlank()) {
                                            sucesso = false
                                            mensagem = "Sessão expirada."
                                            return@launch
                                        }

                                        val resultado =
                                            EvidenceManager
                                                .confirmarPendente(
                                                    token,
                                                    evidencia.id
                                                )

                                        sucesso = resultado.success
                                        mensagem = resultado.message

                                        onChanged()

                                    } finally {
                                        ocupado = false
                                onBusyChanged(false)
                                    }
                                }
                            },
                            enabled = podeEditar,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Tentar confirmar envio")
                        }
                    }

                    if (occurrence.podeEditar) {

                        TextButton(
                            onClick = {
                                remover = evidencia
                            },
                            enabled = podeEditar
                        ) {

                            Text(
                                text = if (evidencia.removendo) {
                                    "Continuar remoção"
                                } else {
                                    "Remover print"
                                },
                                color = OccurrenceRed
                            )
                        }
                    }
                }

            if (occurrence.podeEditar) {

                Button(
                    onClick = {
                        seletor.launch("image/*")
                    },
                    enabled = podeEditar &&
                        occurrence.evidencias.size < 5,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OccurrenceBlue
                    )
                ) {
                    Text("+ Adicionar print")
                }

                Text(
                    text = "JPG, PNG ou WEBP. Até 5 MB por imagem.",
                    color = OccurrenceSilver,
                    fontSize = 11.sp
                )

                Text(
                    text = "É obrigatório anexar pelo menos um print confirmado para publicar.",
                    color = OccurrenceYellow,
                    fontSize = 12.sp
                )
            }

            if (ocupado) {

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {

                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = OccurrenceBlue,
                        strokeWidth = 2.dp
                    )

                    Text(
                        text = "Processando evidência...",
                        color = OccurrenceSilver,
                        fontSize = 12.sp
                    )
                }
            }

            mensagem?.let {

                Text(
                    text = it,
                    color = if (sucesso) {
                        OccurrenceGreen
                    } else {
                        OccurrenceRed
                    },
                    fontSize = 13.sp
                )
            }
        }
    }

    imagem?.let { bitmap ->

        AlertDialog(
            onDismissRequest = {
                imagem = null
            },
            title = {
                Text(nomeImagem)
            },
            text = {

                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = nomeImagem,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    contentScale = ContentScale.Fit
                )
            },
            confirmButton = {

                TextButton(
                    onClick = {
                        imagem = null
                    }
                ) {
                    Text("Fechar")
                }
            }
        )
    }

    remover?.let { evidencia ->

        AlertDialog(
            onDismissRequest = {
                remover = null
            },
            title = {
                Text("Remover evidência")
            },
            text = {
                Text(
                    "Deseja remover o print ${evidencia.ordem} desta ocorrência?"
                )
            },
            confirmButton = {

                TextButton(
                    enabled = podeEditar,
                    onClick = {

                        remover = null
                        ocupado = true
                                onBusyChanged(true)
                        mensagem = null

                        scope.launch {

                            try {

                                val token =
                                    SessionManager
                                        .getAccessToken(context)

                                if (token.isNullOrBlank()) {
                                    sucesso = false
                                    mensagem = "Sessão expirada."
                                    return@launch
                                }

                                val resultado =
                                    EvidenceManager
                                        .removerEvidencia(
                                            token,
                                            evidencia.id
                                        )

                                sucesso = resultado.success
                                mensagem = resultado.message

                                onChanged()

                            } finally {
                                ocupado = false
                                onBusyChanged(false)
                            }
                        }
                    }
                ) {
                    Text(
                        "Remover",
                        color = OccurrenceRed
                    )
                }
            },
            dismissButton = {

                TextButton(
                    onClick = {
                        remover = null
                    }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}
