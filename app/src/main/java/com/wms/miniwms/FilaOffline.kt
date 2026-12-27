package com.wms.miniwms

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.UUID

class FilaOffline(context: Context) {
    private val prefs = context.getSharedPreferences("mini_wms_offline", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun listarPendentes(ordemId: String): List<BipagemOfflineDto> {
        val json = prefs.getString("fila_$ordemId", null) ?: return emptyList()
        val tipo = object : TypeToken<List<BipagemOfflineDto>>() {}.type
        return gson.fromJson(json, tipo)
    }

    fun adicionarBipagem(ordemId: String, ean13: String, quantidade: Int, lote: String): List<BipagemOfflineDto> {
        val atual = listarPendentes(ordemId).toMutableList()
        atual.add(
            BipagemOfflineDto(
                eventoId = UUID.randomUUID().toString(),
                ean13 = ean13.trim(),
                quantidade = quantidade,
                lote = lote.ifBlank { "LOTE-PADRAO" }
            )
        )
        prefs.edit().putString("fila_$ordemId", gson.toJson(atual)).apply()
        return atual
    }

    fun limparFila(ordemId: String) {
        prefs.edit().remove("fila_$ordemId").apply()
    }
}