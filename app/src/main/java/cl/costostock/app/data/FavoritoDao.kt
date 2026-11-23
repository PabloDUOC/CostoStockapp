package cl.costostock.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoritoDao {
    @Query("SELECT * FROM favoritos WHERE usuarioId = :usuarioId ORDER BY fechaMillis DESC")
    fun observar(usuarioId: Long): Flow<List<Favorito>>

    @Query("SELECT ofertaId FROM favoritos WHERE usuarioId = :usuarioId")
    fun observarIds(usuarioId: Long): Flow<List<Long>>

    @Query("SELECT COUNT(*) FROM favoritos WHERE usuarioId = :usuarioId AND ofertaId = :ofertaId")
    suspend fun contar(usuarioId: Long, ofertaId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(favorito: Favorito)

    @Query("DELETE FROM favoritos WHERE usuarioId = :usuarioId AND ofertaId = :ofertaId")
    suspend fun eliminar(usuarioId: Long, ofertaId: Long)
}
