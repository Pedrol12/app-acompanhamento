// Envia a fila quando houver rede, mesmo com o app fechado. Falha vira nova tentativa com recuo de até 15 minutos.
// O recuo tem trabalho próprio: assim um lançamento novo nunca fica esperando atrás dele, e nada é cancelado.
package br.com.acompanhamento.dados

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import br.com.acompanhamento.App
import java.util.concurrent.TimeUnit

private const val TENTATIVA = "tentativa"
private const val TETO_MS = 15 * 60_000L

class EnvioWorker(context: Context, parametros: WorkerParameters) : CoroutineWorker(context, parametros) {
    override suspend fun doWork(): Result {
        if (enviar(applicationContext) == Envio.TENTAR_DEPOIS) recuar(applicationContext, inputData.getInt(TENTATIVA, 0))
        return Result.success()
    }

    companion object {
        /** Trocado só nos testes. */
        var enviar: suspend (Context) -> Envio = { (it as App).repositorio.enviarPendentes().envio }

        fun recuoMs(tentativa: Int): Long = minOf(10_000L shl minOf(tentativa, 10), TETO_MS)

        private fun pedido(tentativa: Int, atrasoMs: Long): OneTimeWorkRequest = OneTimeWorkRequestBuilder<EnvioWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setInitialDelay(atrasoMs, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(TENTATIVA to tentativa))
            .build()

        /** Lançamento novo: tenta assim que houver rede. */
        fun agendar(context: Context) {
            WorkManager.getInstance(context).enqueueUniqueWork("fila", ExistingWorkPolicy.APPEND_OR_REPLACE, pedido(0, 0))
        }

        private fun recuar(context: Context, feitas: Int) {
            // Vindo do próprio recuo, a próxima entra depois desta; vindo de um lançamento, a já marcada basta.
            val politica = if (feitas > 0) ExistingWorkPolicy.APPEND_OR_REPLACE else ExistingWorkPolicy.KEEP
            WorkManager.getInstance(context).enqueueUniqueWork("fila-recuo", politica, pedido(feitas + 1, recuoMs(feitas)))
        }
    }
}
