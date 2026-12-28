// Cria, uma vez só, o banco, o cofre e o repositório.
package br.com.acompanhamento

import android.app.Application
import androidx.room.Room
import br.com.acompanhamento.dados.Banco
import br.com.acompanhamento.dados.CofreKeystore
import br.com.acompanhamento.dados.EnvioWorker
import br.com.acompanhamento.dados.Plano
import br.com.acompanhamento.dados.Repositorio

class App : Application() {
    val repositorio by lazy {
        require(BuildConfig.DEBUG || BuildConfig.SERVIDOR.startsWith("https://")) { "Release só aceita HTTPS" }
        Repositorio(
            endereco = BuildConfig.SERVIDOR,
            cofre = CofreKeystore(this),
            banco = Room.databaseBuilder(this, Banco::class.java, "acompanhamento.db").build().consultas(),
            plano = Plano.ler(assets.open("plano.json").bufferedReader().use { it.readText() }),
            agendarEnvio = { EnvioWorker.agendar(this) },
        )
    }
}
