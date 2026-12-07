package com.reduto.pmerj.ui.academy

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.reduto.pmerj.data.*
import kotlinx.coroutines.launch

@Composable
fun AcademyCertificatesScreen(
    policial: Policial,
    administrativo: Boolean,
    onVerify: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var certificados by remember {
        mutableStateOf<List<AcademyCertificate>>(emptyList())
    }
    var selecionado by remember {
        mutableStateOf<AcademyCertificate?>(null)
    }
    var busca by remember { mutableStateOf("") }
    var motivo by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var podeRevogar by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(policial.id, administrativo, reload) {
        loading = true
        erro = null
        certificados = emptyList()
        podeRevogar = false

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            erro = "Sessão expirada."
        } else {
            val result = if (administrativo) {
                AcademyService.listarCertificados(token)
            } else {
                AcademyService.meusCertificados(token)
            }

            if (result.success) {
                certificados = result.data.orEmpty()
            } else {
                erro = result.message
            }

            if (administrativo) {
                val permissoes =
                    PermissionService.minhasPermissoes(token)

                val allowed = permissoes.data.orEmpty()
                    .filter { it.permitido == true }
                    .map { it.codigo }.toSet()

                podeRevogar = permissoes.success &&
                    allowed.containsAll(
                        setOf(
                            "academia.ver",
                            "academia.gerenciar",
                            "academia.formar",
                            "academia.certificados"
                        )
                    )
            }
        }

        loading = false
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AcademyHeader(
            if (administrativo)
                "Central de certificados"
            else "Meus certificados",
            "Documentos oficiais de formação no Reduto Online."
        )

        AcademyExamAction("Verificar autenticidade", !saving) {
            onVerify()
        }

        if (loading) {
            AcademyLoading()
        } else {
            if (administrativo) {
                OutlinedTextField(
                    value = busca,
                    onValueChange = { busca = it.take(100) },
                    label = { Text("Pesquisar certificado") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            val filtrados = certificados.filter {
                it.policialNome.contains(busca, true) ||
                it.turmaNome.contains(busca, true) ||
                it.numero.toString().contains(busca)
            }

            if (filtrados.isEmpty()) {
                AcademyEmpty(
                    "Nenhum certificado",
                    "Os documentos emitidos aparecerão aqui."
                )
            }

            filtrados.forEach { item ->
                AcademyCard {
                    Text(
                        "CERTIFICADO DE FORMAÇÃO",
                        color = AcademyBlue,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "CERT-" +
                            item.numero.toString().padStart(6, '0'),
                        color = AcademySilver
                    )

                    AcademyStatus(item.situacao)

                    HorizontalDivider()

                    Text(
                        item.policialNome,
                        fontWeight = FontWeight.Bold
                    )

                    Text("Turma: ${item.turmaNome}")
                    Text("Média final: ${academyGrade(item.mediaFinal)}")
                    Text(
                        "Frequência: ${academyGrade(item.frequencia)}%"
                    )

                    HorizontalDivider()

                    Text("Autoridade emissora")
                    Text("${item.emitentePatente} ${item.emitenteNome}")

                    Text(
                        "Emissão: ${academyLessonDate(item.emitidoEm)}"
                    )

                    if (item.situacao == "revogado") {
                        Text(
                            "CERTIFICADO REVOGADO",
                            color = AcademyRed,
                            fontWeight = FontWeight.Bold
                        )

                        item.motivoRevogacao?.let {
                            Text("Motivo: $it")
                        }
                    }

                    AcademyExamAction("Copiar código de verificação") {
                        val clipboard = context.getSystemService(
                            Context.CLIPBOARD_SERVICE
                        ) as ClipboardManager

                        clipboard.setPrimaryClip(
                            ClipData.newPlainText(
                                "Código de verificação",
                                item.codigoVerificacao
                            )
                        )

                        Toast.makeText(
                            context,
                            "Código copiado.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }

                    if (administrativo && podeRevogar &&
                        item.situacao == "valido"
                    ) {
                        TextButton(
                            enabled = !saving,
                            onClick = {
                                motivo = ""
                                selecionado = item
                            }
                        ) {
                            Text(
                                "Revogar certificado",
                                color = AcademyRed
                            )
                        }
                    }
                }
            }
        }

        erro?.let { Text(it, color = AcademyRed) }

        AcademyExamAction("Atualizar certificados", !saving) {
            reload++
        }

        AcademyExamAction("Voltar", !saving, onBack)
    }

    val item = selecionado

    if (item != null) {
        AlertDialog(
            onDismissRequest = {
                if (!saving) selecionado = null
            },
            title = { Text("Revogar certificado?") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(item.policialNome)

                    Text(
                        "O certificado perderá sua validade. O histórico de emissão será preservado.",
                        color = AcademyRed
                    )

                    OutlinedTextField(
                        value = motivo,
                        onValueChange = { motivo = it.take(2000) },
                        enabled = !saving,
                        label = { Text("Motivo da revogação") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !saving &&
                        motivo.trim().length >= 10,
                    onClick = {
                        saving = true
                        erro = null

                        scope.launch {
                            try {
                                val token =
                                    SessionManager.getAccessToken(context)

                                if (token.isNullOrBlank()) {
                                    erro = "Sessão expirada."
                                } else {
                                    val result =
                                        AcademyService.revogarCertificado(
                                            token,
                                            item.id,
                                            motivo.trim()
                                        )

                                    if (result.success) reload++
                                    else erro = result.message
                                }

                                selecionado = null
                            } finally {
                                saving = false
                            }
                        }
                    }
                ) {
                    Text(
                        if (saving) "Processando..."
                        else "Confirmar revogação",
                        color = AcademyRed
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !saving,
                    onClick = { selecionado = null }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}
