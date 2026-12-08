// Copyright (c) 2026 ProCar. Todos os direitos reservados. Uso sujeito à licença em LICENSE.

package br.com.procar.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** RN-008: matriz de acesso por perfil. */
class PermissionsTest {

    private fun user(role: UserRole, active: Boolean = true) = User(id = "u", name = "Teste", role = role, active = active)

    @Test
    fun proprietarioPodeTudo() {
        Permission.entries.forEach { assertTrue(it.name, UserRole.PROPRIETARIO.can(it)) }
    }

    @Test
    fun gerentePodeTudoMenosUsuariosELogo() {
        assertEquals(
            Permission.entries.toSet() - Permission.MANAGE_USERS - Permission.EDIT_BRANDING,
            UserRole.GERENTE.permissions
        )
    }

    @Test
    fun atendenteSoCuidaDeClientesOrcamentosEEnvio() {
        assertEquals(setOf(Permission.MANAGE_BUDGETS), UserRole.ATENDENTE.permissions)
        assertFalse(UserRole.ATENDENTE.can(Permission.CASH_FLOW))
        assertFalse(UserRole.ATENDENTE.can(Permission.DECIDE_BUDGETS))
        assertFalse(UserRole.ATENDENTE.can(Permission.VIEW_COST_PROFIT))
        assertFalse(UserRole.ATENDENTE.can(Permission.EDIT_WORKSHOP))
    }

    @Test
    fun semUsuarioOuInativoNadaEPermitido() {
        val nobody: User? = null
        Permission.entries.forEach {
            assertFalse(nobody.can(it))
            assertFalse(user(UserRole.PROPRIETARIO, active = false).can(it))
        }
    }

    @Test
    fun exclusaoDeOrcamentoRespeitaStatusEPerfil() {
        val aberto = Budget(status = BudgetStatus.PENDENTE)
        val aprovado = Budget(status = BudgetStatus.APROVADO)
        val concluido = Budget(status = BudgetStatus.CONCLUIDO)

        assertTrue(user(UserRole.ATENDENTE).canDelete(aberto))
        assertFalse(user(UserRole.ATENDENTE).canDelete(aprovado))
        assertTrue(user(UserRole.GERENTE).canDelete(aprovado))
        // RN-007: concluído já gerou entrada no caixa, ninguém exclui
        assertFalse(user(UserRole.PROPRIETARIO).canDelete(concluido))
    }
}
