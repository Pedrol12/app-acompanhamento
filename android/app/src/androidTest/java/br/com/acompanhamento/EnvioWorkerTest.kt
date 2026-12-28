// Agendamento do envio (WorkManager de teste): o que acontece com um lançamento novo depois de uma falha.
package br.com.acompanhamento

import android.annotation.SuppressLint
import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkQuery
import androidx.work.impl.WorkManagerImpl
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import br.com.acompanhamento.dados.Envio
import br.com.acompanhamento.dados.EnvioWorker
import java.util.concurrent.atomic.AtomicInteger
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@SuppressLint("RestrictedApi")
class EnvioWorkerTest {
    private val contexto: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val original = EnvioWorker.enviar
    private val chamadas = AtomicInteger()
    @Volatile private var resultado = Envio.TENTAR_DEPOIS
    private lateinit var trabalhos: WorkManager

    @Before fun antes() {
        WorkManagerTestInitHelper.initializeTestWorkManager(contexto, Configuration.Builder().setExecutor(SynchronousExecutor()).build())
        trabalhos = WorkManager.getInstance(contexto)
        EnvioWorker.enviar = { chamadas.incrementAndGet(); resultado }
    }

    @After fun depois() {
        EnvioWorker.enviar = original
        trabalhos.cancelAllWork().result.get()
        WorkManagerImpl.setDelegate(null) // volta o WorkManager de verdade para os outros testes
    }

    private fun todos(): List<WorkInfo> =
        trabalhos.getWorkInfos(WorkQuery.fromStates(WorkInfo.State.entries)).get()

    // Há rede para o que ainda não foi tentado. O que já falhou está em recuo (o teste não o adianta).
    private fun comRede() {
        val teste = WorkManagerTestInitHelper.getTestDriver(contexto)!!
        todos().filter { it.state == WorkInfo.State.ENQUEUED && it.runAttemptCount == 0 && it.initialDelayMillis == 0L }.forEach { teste.setAllConstraintsMet(it.id) }
    }

    private fun esperar(certo: () -> Boolean): Boolean {
        repeat(100) {
            if (certo()) return true
            Thread.sleep(50)
        }
        return false
    }

    @Test fun lancamentoNovoFicaPresoAtrasDoEnvioEmRecuo() {
        EnvioWorker.agendar(contexto)
        comRede()
        assertTrue(esperar { chamadas.get() == 1 })
        Thread.sleep(500) // o worker termina de registrar o resultado
        resultado = Envio.CONCLUIDO
        EnvioWorker.agendar(contexto)
        comRede()
        assertTrue("o lançamento novo tem que tentar logo", esperar { chamadas.get() == 2 })
    }

    @Test fun recuoSemTetoDepoisDeMuitasFalhas() {
        assertEquals(10_000L, EnvioWorker.recuoMs(0))
        assertEquals(20_000L, EnvioWorker.recuoMs(1))
        assertEquals(15 * 60_000L, EnvioWorker.recuoMs(30))
    }

    @Test fun falhaAgendaNovaTentativaComRecuoLimitado() {
        EnvioWorker.agendar(contexto)
        comRede()
        assertTrue("fica uma tentativa marcada", esperar {
            todos().any { it.state == WorkInfo.State.ENQUEUED && it.initialDelayMillis in 1..15 * 60_000L }
        })
    }
}
