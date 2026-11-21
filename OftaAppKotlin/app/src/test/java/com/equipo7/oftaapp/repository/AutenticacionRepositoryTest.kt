package com.equipo7.oftaapp.repository

import com.equipo7.oftaapp.data.local.AppDatabase
import com.equipo7.oftaapp.data.local.dao.UsuarioDao
import com.equipo7.oftaapp.data.local.entity.UsuarioEntity
import com.equipo7.oftaapp.model.Rol
import com.equipo7.oftaapp.util.Seguridad
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AutenticacionRepositoryTest {
    private val database = mockk<AppDatabase>()
    private val dao = mockk<UsuarioDao>()
    private val repositorio = AutenticacionRepository(database)

    private fun cuenta(password: String = "1234") = UsuarioEntity(
        id = "usr-tens",
        username = "tens.martinez",
        passwordHash = Seguridad.hash(password, "salt-fijo"),
        passwordSalt = "salt-fijo",
        nombreCompleto = "TENS Martínez",
        correo = "tens@example.com",
        rol = Rol.TENS.name
    )

    @Test
    fun credencialesVaciasNoConsultanBaseDeDatos() = runTest {
        val resultado = repositorio.autenticar("  ", "1234")

        assertEquals("Ingresa tu usuario y contraseña.", resultado.error)
        assertNull(resultado.usuario)
        coVerify(exactly = 0) { database.usuarioDao() }

        val sinClave = repositorio.autenticar("tens.martinez", " ")
        assertEquals("Ingresa tu usuario y contraseña.", sinClave.error)
    }

    @Test
    fun usuarioInexistenteMuestraErrorGenerico() = runTest {
        coEvery { database.usuarioDao() } returns dao
        coEvery { dao.obtenerPorUsername("desconocido") } returns null

        val resultado = repositorio.autenticar("desconocido", "1234")

        assertEquals("Usuario o contraseña incorrectos.", resultado.error)
        assertNull(resultado.usuario)
    }

    @Test
    fun claveErroneaNoAutentica() = runTest {
        coEvery { database.usuarioDao() } returns dao
        coEvery { dao.obtenerPorUsername("tens.martinez") } returns cuenta()

        val resultado = repositorio.autenticar("tens.martinez", "9999")

        assertEquals("Usuario o contraseña incorrectos.", resultado.error)
        assertNull(resultado.usuario)
    }

    @Test
    fun credencialesValidasDevuelvenUsuarioDominio() = runTest {
        coEvery { database.usuarioDao() } returns dao
        coEvery { dao.obtenerPorUsername("tens.martinez") } returns cuenta()

        val resultado = repositorio.autenticar("tens.martinez", "1234")

        assertNull(resultado.error)
        assertNotNull(resultado.usuario)
        assertEquals("usr-tens", resultado.usuario?.id)
        assertEquals(Rol.TENS, resultado.usuario?.rol)
        coVerify { dao.obtenerPorUsername("tens.martinez") }
    }
}
