package cl.costostock.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Base de datos LOCAL: solo contiene los favoritos (RNF-08 para este dato).
 * Usuarios, ofertas y compras están en el servidor de AWS EC2.
 * Sin fallbackToDestructiveMigration a propósito: un cambio de esquema futuro debe traer su
 * migración para no borrar los favoritos del usuario.
 */
@Database(entities = [Favorito::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun favoritoDao(): FavoritoDao

    companion object {
        const val NOMBRE = "costostock_favoritos.db"
        /** Base local de versiones anteriores (usuarios, ofertas y compras): ya no se usa. */
        const val NOMBRE_ANTIGUO = "costostock.db"

        @Volatile private var instancia: AppDatabase? = null

        fun obtener(context: Context): AppDatabase = instancia ?: synchronized(this) {
            instancia ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, NOMBRE)
                .build().also { instancia = it }
        }
    }
}
