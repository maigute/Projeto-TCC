// Copyright (c) 2026 ProCar. Todos os direitos reservados. Uso sujeito à licença em LICENSE.

package br.com.procar.app

/**
 * Níveis de acesso do ProCar (RF-014, RF-015 e RN-008). É a ÚNICA fonte da regra no app:
 * telas, navegação e ViewModel perguntam aqui o que cada perfil pode fazer.
 * As mesmas regras são repetidas no servidor (firestore.rules), que é quem tem a palavra final.
 *
 * Matriz de acesso:
 *
 * | Ação                                           | Proprietário | Gerente | Atendente |
 * |------------------------------------------------|:------------:|:-------:|:---------:|
 * | Clientes, orçamentos, PDF e envio              | Sim          | Sim     | Sim       |
 * | Aprovar, reprovar e concluir orçamento         | Sim          | Sim     | Não       |
 * | Caixa: ver, lançar saídas e estornar           | Sim          | Sim     | Não       |
 * | Ver custo e lucro de cada peça                 | Sim          | Sim     | Não       |
 * | Editar os dados da oficina (cabeçalho do PDF)  | Sim          | Sim     | Não       |
 * | Alterar a logo da oficina no PDF               | Sim          | Não     | Não       |
 * | Cadastrar, mudar perfil e inativar usuários    | Sim          | Não     | Não       |
 */
enum class Permission(val label: String) {
    /** Cadastrar clientes/veículos, criar e editar orçamentos em aberto, gerar e enviar PDF. */
    MANAGE_BUDGETS("Clientes, orçamentos, PDF e envio"),
    /** Aprovar, reprovar e concluir orçamentos (a conclusão lança a entrada no caixa). */
    DECIDE_BUDGETS("Aprovar, reprovar e concluir orçamentos"),
    /** Ver o caixa e o saldo, lançar saídas e estornar lançamentos. */
    CASH_FLOW("Caixa: ver saldo, lançar saídas e estornar"),
    /** Ver custo, lucro e margem de peças e orçamentos. */
    VIEW_COST_PROFIT("Ver custo e lucro de cada peça"),
    /** Excluir orçamentos já decididos (aprovados ou reprovados). Em aberto, todos podem excluir. */
    DELETE_DECIDED_BUDGETS("Excluir orçamentos aprovados ou reprovados"),
    /** Editar nome, telefone e endereço da oficina, que saem no PDF. */
    EDIT_WORKSHOP("Editar os dados da oficina (cabeçalho do PDF)"),
    /** Trocar a logo da oficina que sai no PDF (identidade visual da empresa). */
    EDIT_BRANDING("Alterar a logo da oficina no PDF"),
    /** Cadastrar funcionários, mudar o perfil e inativar/reativar. */
    MANAGE_USERS("Cadastrar, mudar perfil e inativar usuários")
}

/** O que cada perfil pode fazer. */
val UserRole.permissions: Set<Permission>
    get() = when (this) {
        UserRole.PROPRIETARIO -> Permission.entries.toSet()
        UserRole.GERENTE -> Permission.entries.toSet() - Permission.MANAGE_USERS - Permission.EDIT_BRANDING
        UserRole.ATENDENTE -> setOf(Permission.MANAGE_BUDGETS)
    }

/** Resumo curto do perfil, mostrado ao escolher o perfil de um funcionário. */
val UserRole.description: String
    get() = when (this) {
        UserRole.PROPRIETARIO -> "Acesso total, inclusive cadastrar e inativar funcionários."
        UserRole.GERENTE -> "Aprova e conclui orçamentos, cuida do caixa e dos dados da oficina."
        UserRole.ATENDENTE -> "Atende o balcão: clientes, orçamentos e envio do PDF. Não vê o financeiro."
    }

fun UserRole.can(permission: Permission): Boolean = permission in permissions

/**
 * Regra de acesso para um usuário logado. Sem usuário (sessão perdida) ou usuário inativo, nada é
 * permitido: na dúvida o app NEGA, nunca libera.
 */
fun User?.can(permission: Permission): Boolean = this != null && active && role.can(permission)

/** RN-007/RN-008: quem pode excluir este orçamento. Concluído nunca é excluído (já gerou caixa). */
fun User?.canDelete(budget: Budget): Boolean = when {
    this == null || !active -> false
    budget.status == BudgetStatus.CONCLUIDO -> false
    budget.status.isEditable -> can(Permission.MANAGE_BUDGETS)
    else -> can(Permission.DELETE_DECIDED_BUDGETS)
}

/** Mensagem padrão quando alguém tenta uma ação que o perfil não permite. */
fun Permission.deniedMessage(): String = when (this) {
    Permission.MANAGE_USERS -> "Só o proprietário pode gerenciar funcionários."
    Permission.EDIT_BRANDING -> "Só o proprietário pode alterar a logo da oficina."
    else -> "Seu perfil não permite: ${label.replaceFirstChar { it.lowercase() }}. Fale com o gerente ou o proprietário."
}
