package com.equipo7.oftaapp.repository

import com.equipo7.oftaapp.data.local.AppDatabase
import com.equipo7.oftaapp.data.local.dao.UsuarioDao
import com.equipo7.oftaapp.data.local.entity.UsuarioEntity
import com.equipo7.oftaapp.model.Rol
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class UsuarioRepositoryTest {
    private val dao = mockk<UsuarioDao>(relaxed = true)
    private val database = mockk<AppDatabase> {
        every { usuarioDao() } returns dao
    }
    private val repositorio = UsuarioRepository(database)

    private fun entidad() = UsuarioEntity(
        id = "usr-1",
        username = "usuario.demo",
        passwordHash = "hash",
        passwordSalt = "salt",
        nombreCompleto = "Dra. Paz",
        correo = "paz@example.com",
        rol = Rol.OFTALMOLOGO.name,
        pacienteId = null
    )

    @Test
    fun observarPorRolMapeaEntidadesADominio() = runTest {
        every { dao.observarPorRol("OFTALMOLOGO") } returns flowOf(listOf(entidad()))

        val usuarios = repositorio.observarPorRol(Rol.OFTALMOLOGO).first()

        assertEquals("usr-1", usuarios.first().id)
        assertEquals("usuario.demo", usuarios.first().usuario)
        assertEquals("Dra. Paz", usuarios.first().nombreCompleto)
        assertEquals(Rol.OFTALMOLOGO, usuarios.first().rol)
    }

    @Test
    fun listarDevuelveUsuariosDelDao() = runTest {
        coEvery { dao.listar() } returns listOf(entidad())

        val usuarios = repositorio.listar()

        assertEquals(1, usuarios.size)
        assertEquals(Rol.OFTALMOLOGO, usuarios.first().rol)
    }
}
