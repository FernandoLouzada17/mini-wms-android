package com.wms.miniwms

import com.google.gson.annotations.SerializedName
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import java.util.concurrent.TimeUnit

data class ItemConferenciaDto(
    @SerializedName("item_id") val itemId: String,
    val sku: String,
    val ean13: String,
    val descricao: String,
    @SerializedName("qtd_bipada") val qtdBipada: Int,
    @SerializedName("qtd_avariada") val qtdAvariada: Int
)

data class OrdemConferenciaDto(
    @SerializedName("ordem_id") val ordemId: String,
    @SerializedName("numero_nf") val numeroNf: String,
    val fornecedor: String,
    val status: String,
    val itens: List<ItemConferenciaDto>
)

data class BipagemOfflineDto(
    @SerializedName("evento_id") val eventoId: String,
    val ean13: String,
    val quantidade: Int,
    val lote: String
)

data class PacoteSincronizacaoDto(
    val bipagens: List<BipagemOfflineDto>
)

data class RespostaSyncDto(
    @SerializedName("ordem_id") val ordemId: String,
    @SerializedName("bipagens_processadas") val bipagensProcessadas: Int,
    @SerializedName("duplicadas_ignoradas") val duplicadasIgnoradas: Int,
    @SerializedName("eans_fora_da_nota") val eansForaDaNota: List<String>
)

data class DivergenciaDto(
    val sku: String,
    val descricao: String,
    @SerializedName("qtd_nota") val qtdNota: Int,
    @SerializedName("qtd_bipada") val qtdBipada: Int,
    val diferenca: Int,
    val tipo: String
)

data class RespostaFinalizarDto(
    @SerializedName("ordem_id") val ordemId: String,
    @SerializedName("status_final") val statusFinal: String,
    @SerializedName("acuracidade_100_porcento") val acuracidade100Porcento: Boolean,
    val divergencias: List<DivergenciaDto>
)

interface WmsApiService {
    @GET("conferencia/pendentes")
    suspend fun listarPendentes(): List<OrdemConferenciaDto>

    @POST("conferencia/{ordem_id}/sincronizar")
    suspend fun sincronizarBipagens(
        @Path("ordem_id") ordemId: String,
        @Body pacote: PacoteSincronizacaoDto
    ): RespostaSyncDto

    @POST("conferencia/{ordem_id}/finalizar")
    suspend fun finalizarConferencia(
        @Path("ordem_id") ordemId: String
    ): RespostaFinalizarDto
}

object WmsRetrofit {
    private const val BASE_URL = "https://mini-wms-api.onrender.com/"

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    val api: WmsApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(WmsApiService::class.java)
    }
}