package com.reduto.pmerj.data

import org.json.JSONObject

object AcademyCertificateService {

    suspend fun verificarCertificado(
        token: String,
        codigo: String
    ): PermissionResult<JSONObject> {

        return AcademyService.rpc(
            token,
            "academia_verificar_certificado",
            JSONObject().put("p_codigo", codigo)
        ) { response ->
            JSONObject(response)
        }
    }
}
