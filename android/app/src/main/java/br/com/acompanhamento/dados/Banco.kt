// Banco local (Room): dias e perfil vistos (JSON do servidor) e a fila de envios.
package br.com.acompanhamento.dados

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

/** chave: a data "AAAA-MM-DD" ou PERFIL. */
@Entity(tableName = "guardado")
data class Guardado(@PrimaryKey val chave: String, val json: String)

const val PERFIL = "perfil"

@Dao
interface Consultas : ArmazemFila {
    @Query("SELECT json FROM guardado WHERE chave = :chave")
    fun observarGuardado(chave: String): Flow<String?>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(item: Guardado)
    @Query("DELETE FROM guardado")
    suspend fun apagarGuardados()
    @Query("SELECT * FROM fila ORDER BY id")
    fun observarFila(): Flow<List<ItemFila>>
    @Query("DELETE FROM fila WHERE id = :id AND estado = 2")
    suspend fun apagarRecusa(id: Long)

    @Insert
    override suspend fun inserir(item: ItemFila): Long
    @Query("SELECT * FROM fila WHERE estado = 0 ORDER BY id LIMIT 1")
    override suspend fun proximoPendente(): ItemFila?
    @Query("UPDATE fila SET talvezChegou = 1 WHERE id = :id AND estado = 0")
    override suspend fun marcarSaindo(id: Long): Int
    @Query("UPDATE fila SET talvezChegou = :valor WHERE id = :id")
    override suspend fun marcarTalvezChegou(id: Long, valor: Boolean)
    @Query("UPDATE fila SET estado = 1 WHERE id = :id")
    override suspend fun marcarEnviado(id: Long)
    @Query("UPDATE fila SET estado = 2, erro = :erro WHERE id = :id")
    override suspend fun marcarRecusado(id: Long, erro: String)
    @Query("DELETE FROM fila WHERE id = :id AND estado = 0 AND talvezChegou = 0")
    override suspend fun descartar(id: Long): Int
    @Query("DELETE FROM fila WHERE estado = 1 AND data = :data")
    override suspend fun apagarEnviados(data: String)
}

@Database(entities = [Guardado::class, ItemFila::class], version = 1, exportSchema = false)
abstract class Banco : RoomDatabase() {
    abstract fun consultas(): Consultas
}
