// Sessão cifrada (AES-GCM) com uma chave que só existe no Android Keystore. A senha nunca é guardada.
package br.com.acompanhamento.dados

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val NOME = "sessao_acompanhamento"
private const val DURACAO_MS = 30L * 24 * 60 * 60 * 1000

class CofreKeystore(context: Context) : Cofre {
    private val guardado = context.getSharedPreferences(NOME, Context.MODE_PRIVATE)

    private fun chave(): SecretKey {
        val cofre = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (cofre.getKey(NOME, null) as? SecretKey)?.let { return it }
        val gerador = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gerador.init(
            KeyGenParameterSpec.Builder(NOME, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256).build(),
        )
        return gerador.generateKey()
    }

    override fun gravar(sessao: String) {
        val cifra = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, chave()) }
        val dados = cifra.doFinal(sessao.toByteArray())
        guardado.edit()
            .putString("iv", Base64.encodeToString(cifra.iv, Base64.NO_WRAP))
            .putString("dados", Base64.encodeToString(dados, Base64.NO_WRAP))
            .putLong("ate", System.currentTimeMillis() + DURACAO_MS)
            .apply()
    }

    override fun ler(): String? {
        val iv = guardado.getString("iv", null) ?: return null
        val dados = guardado.getString("dados", null) ?: return null
        if (System.currentTimeMillis() >= guardado.getLong("ate", 0)) return null
        return runCatching {
            val cifra = Cipher.getInstance("AES/GCM/NoPadding")
            cifra.init(Cipher.DECRYPT_MODE, chave(), GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP)))
            String(cifra.doFinal(Base64.decode(dados, Base64.NO_WRAP)))
        }.getOrNull()
    }

    override fun apagar() = guardado.edit().clear().apply()
}
