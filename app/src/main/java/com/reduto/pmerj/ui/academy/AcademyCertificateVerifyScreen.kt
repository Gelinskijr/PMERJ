package com.reduto.pmerj.ui.academy

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.reduto.pmerj.data.*
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.UUID

@Composable
fun AcademyCertificateVerifyScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var codigo by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }
    var resultado by remember {
        mutableStateOf<JSONObject?>(null)
    }

    val codigoValido = remember(codigo) {
        try {
            UUID.fromString(codigo.trim())
                .toString()
                .equals(codigo.trim(), ignoreCase = true)
        } catch (e: IllegalArgumentException) {
            false
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AcademyHeader(
            "Verificar autenticidade",
            "Consulta oficial de certificados da Academia Policial."
        )

        AcademyCard {
            Text(
                "Código de verificação",
                fontWeight = FontWeight.Bold
            )

            Text(
                "Informe o código disponível no certificado digital."
            )

            OutlinedTextField(
                value = codigo,
                onValueChange = {
                    codigo = it.take(100)
                    resultado = null
                    erro = null
                },
                enabled = !loading,
                label = { Text("Código do certificado") },
                modifier = Modifier.fillMaxWidth()
            )

            if (codigo.isNotBlank() && !codigoValido) {
                Text(
                    "Código de verificação inválido.",
                    color = AcademyYellow
                )
            }

            Button(
                enabled = codigoValido && !loading,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    loading = true
                    erro = null
                    resultado = null

                    scope.launch {
                        try {
                            val token =
                                SessionManager.getAccessToken(context)

                            if (token.isNullOrBlank()) {
                                erro = "Sessão expirada."
                            } else {
                                val result =
                                    AcademyCertificateService
                                        .verificarCertificado(
                                            token,
                                            codigo.trim()
                                        )

                                if (result.success) {
                                    resultado = result.data
                                } else {
                                    erro = result.message
                                }
                            }
                        } finally {
                            loading = false
                        }
                    }
                }
            ) {
                Text(
                    if (loading) "Consultando..."
                    else "Verificar certificado"
                )
            }
        }

        if (loading) {
            AcademyLoading("Consultando registro oficial...")
        }

        val item = resultado

        if (item != null) {
            if (!item.optBoolean("encontrado")) {
                AcademyCard {
                    Text(
                        "CERTIFICADO NÃO ENCONTRADO",
                        color = AcademyYellow,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "Nenhum registro corresponde ao código informado."
                    )
                }
            } else {
                val status = item.optString("situacao")
                val valido = status == "valido"

                AcademyCard {
                    Text(
                        when (status) {
                            "valido" -> "CERTIFICADO AUTÊNTICO"
                            "revogado" -> "CERTIFICADO REVOGADO"
                            else -> "SITUAÇÃO INDETERMINADA"
                        },
                        color = if (valido)
                            AcademyGreen else AcademyRed,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        if (valido)
                            "Documento localizado e válido."
                        else
                            "Documento localizado, sem validade confirmada."
                    )

                    HorizontalDivider()

                    Text(
                        "CERT-" + item.optLong("numero")
                            .toString().padStart(6, '0'),
                        color = AcademyBlue
                    )

                    AcademyStatus(status)

                    Text(
                        item.optString("policial_nome"),
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "Turma: ${item.optString("turma_nome")}"
                    )

                    Text(
                        "Emissão: " + academyLessonDate(
                            item.optString("emitido_em")
                        )
                    )

                    HorizontalDivider()

                    Text("Autoridade emissora")

                    Text(
                        item.optString("emitente_patente") +
                            " " +
                            item.optString("emitente_nome")
                    )

                    Text(
                        "Informações consultadas diretamente no registro da Academia.",
                        color = AcademySilver
                    )
                }
            }
        }

        erro?.let {
            Text(it, color = AcademyRed)
        }

        AcademyExamAction("Nova consulta", !loading) {
            codigo = ""
            resultado = null
            erro = null
        }

        AcademyExamAction("Voltar", !loading, onBack)
    }
}
