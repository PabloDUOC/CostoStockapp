package cl.costostock.app.data

import cl.costostock.app.Datos
import cl.costostock.app.SessionManager
import cl.costostock.app.data.remote.TokenStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionManagerTest {
    private val tokens = TokenStore()
    private val session = SessionManager(tokens)

    @Test fun iniciaConUsuarioYSinSesion() {
        assertNull(session.usuario.value)
        session.iniciar(Datos.usuario())
        assertEquals("Ana Pérez", session.usuario.value?.nombre)
    }

    @Test fun cerrarSesionBorraUsuarioYToken() {
        tokens.token = "abc"
        session.iniciar(Datos.usuario())
        session.cerrar()
        assertNull(session.usuario.value)
        assertNull(tokens.token)
    }
}
