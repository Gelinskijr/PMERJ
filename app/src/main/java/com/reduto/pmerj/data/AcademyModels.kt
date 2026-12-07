package com.reduto.pmerj.data

data class AcademyClass(
    val id: String,
    val numero: Long,
    val nome: String,
    val descricao: String,
    val situacao: String,
    val coordenadorId: String,
    val coordenadorNome: String,
    val limiteAlunos: Int,
    val dataInicio: String?,
    val dataPrevisaoFim: String?
)

data class AcademyEnrollment(
    val id: String,
    val numero: Long,
    val turmaId: String,
    val turmaNome: String,
    val turmaSituacao: String,
    val coordenadorNome: String,
    val coordenadorPatente: String,
    val situacao: String,
    val matriculadoEm: String,
    val dataInicio: String?,
    val dataPrevisaoFim: String?
)

data class AcademyInstructor(
    val id: String,
    val policialId: String,
    val nome: String,
    val patente: String,
    val funcao: String,
    val ativo: Boolean
)

data class AcademyStudent(
    val matriculaId: String,
    val policialId: String,
    val nome: String,
    val matricula: String,
    val situacao: String,
    val observacoes: String?
)

data class AcademyReportItem(
    val id: String,
    val numero: Long,
    val titulo: String,
    val notaMinima: Double,
    val notaOriginal: Double?,
    val notaRecuperacao: Double?,
    val melhorNota: Double?,
    val tentativas: Int,
    val situacao: String
)

data class AcademyReport(
    val matriculaId: String,
    val policialNome: String,
    val turmaNome: String,
    val situacao: String,
    val mediaGeral: Double?,
    val frequencia: Double?,
    val totalProvas: Int,
    val provasRealizadas: Int?,
    val provasAprovadas: Int?,
    val provasReprovadas: Int?,
    val provasPendentes: Int?,
    val presencas: Int,
    val atrasos: Int,
    val ausencias: Int,
    val justificadas: Int,
    val frequenciasPendentes: Int,
    val resultadosBloqueados: Boolean,
    val avaliacoes: List<AcademyReportItem>
)

data class AcademyCertificate(
    val id: String,
    val numero: Long,
    val policialNome: String,
    val turmaNome: String,
    val mediaFinal: Double,
    val frequencia: Double,
    val emitenteNome: String,
    val emitentePatente: String,
    val codigoVerificacao: String,
    val situacao: String,
    val emitidoEm: String,
    val motivoRevogacao: String?
)

data class AcademyExamAlternative(
    val id: String,
    val ordem: Int,
    val texto: String
)

data class AcademyExamQuestion(
    val id: String,
    val ordem: Int,
    val enunciado: String,
    val respostaId: String?,
    val alternativas: List<AcademyExamAlternative>
)

data class AcademyExamAttempt(
    val id: String,
    val numero: Long,
    val provaId: String,
    val titulo: String,
    val instrucoes: String,
    val tentativa: Int,
    val situacao: String,
    val totalQuestoes: Int,
    val iniciadaEm: String,
    val prazoFinal: String,
    val horarioServidor: String,
    val tempoRestanteSegundos: Long,
    val respondidas: Int,
    val questoes: List<AcademyExamQuestion>
)

data class AcademyExamHistory(
    val id: String,
    val numero: Long,
    val provaId: String,
    val provaTitulo: String,
    val tentativa: Int,
    val situacao: String,
    val totalQuestoes: Int,
    val respondidas: Int,
    val totalAcertos: Int?,
    val nota: Double?,
    val aprovado: Boolean?,
    val entregueEm: String?
)
