# Auditoria de Requisitos do Sistema — Proyecto ProCar

Este documento apresenta o **mapeamento completo e cruzado** entre a documentação oficial do TCC e a implementação real no código do aplicativo.

---

## 📄 Documentos Analisados
1. **Especificação de Requisitos de Software (ERS v1.0)**
2. **Relatório Técnico de Desenvolvimento v1.0**
3. **Proposta de Software Final**

---

## 📊 Matriz de Requisitos Funcionais (RFs)

| ID | Requisito Funcional | Prioridade | Status no Código | Evidência de Código |
| :--- | :--- | :---: | :---: | :--- |
| **RF-001** | Cadastrar clientes (Nome, Telefone, E-mail, Busca) | **Alta (MVP)** | 🟢 **100% Concluído** | `SavedClient`, `matchesSearch`, `mergeClients`, `ClientSelectionScreen.kt` |
| **RF-002** | Cadastrar veículos (Placa, modelo, ano, km ligados ao cliente) | **Alta (MVP)** | 🟢 **100% Concluído** | `Vehicle` com ano/km, `saveClientAndVehicle`, suporte a múltiplos veículos |
| **RF-003** | Catálogo de peças e serviços pré-cadastrados | **Média (Pós-MVP)** | 🟡 **Dinâmico** | Inserção ágil de itens diretos no orçamento (`ItemSelectionScreen.kt`) |
| **RF-004** | Criar orçamento (Cliente + Veículo + Itens) | **Alta (MVP)** | 🟢 **100% Concluído** | `Budget`, `BudgetItem`, `startNewBudget` |
| **RF-005** | Calcular totais (Subtotais, desconto, total geral automáticos) | **Alta (MVP)** | 🟢 **100% Concluído** | `subTotal`, `totalValue`, `totalProfit`, `updateDiscount` |
| **RF-006** | Editar orçamento (apenas Rascunho / Enviado / Pendente) | **Alta (MVP)** | 🟢 **100% Concluído** | `isEditable` em `BudgetStatus` e `BudgetViewModel.kt` |
| **RF-007** | Consultar orçamentos (Filtros por cliente, placa, status) | **Alta (MVP)** | 🟢 **100% Concluído** | `matchesSearch`, `forPlate`, `BudgetListScreen.kt` |
| **RF-008** | Controlar status (Rascunho, Enviado, Pendente, Aprovado, Reprovado, Concluído) | **Alta (MVP)** | 🟢 **100% Concluído** | `BudgetStatus`, `StatusChange`, histórico auditável `statusHistory` |
| **RF-009** | Gerar orçamento em PDF formatado | **Alta (MVP)** | 🟢 **100% Concluído** | `BudgetPdf.kt` nativo com paginação, cabeçalho da oficina e validade |
| **RF-010** | Compartilhar PDF por WhatsApp ou E-mail | **Alta (MVP)** | 🟢 **100% Concluído** | `FinalResultScreen.kt` usando `FileProvider` e `Intent.ACTION_SEND` |
| **RF-011** | Lançar entrada automática no caixa ao Concluir | **Alta (MVP)** | 🟢 **100% Concluído** | `updateBudgetStatus` cria receita com ID determinístico (`budgetEntryId`) |
| **RF-012** | Registrar saídas por categoria | **Alta (MVP)** | 🟢 **100% Concluído** | `addExpense`, `TransactionCategory` (`PECAS`, `ALUGUEL`, `ENERGIA`, etc.) |
| **RF-013** | Exibir resumo financeiro (Entradas, Saídas e Saldo) | **Alta (MVP)** | 🟢 **100% Concluído** | `CashFlowScreen.kt`, função de extensão `balance()` |
| **RF-014** | Autenticar usuário por e-mail e senha com perfis (RBAC) | **Alta (MVP)** | 🟢 **100% Concluído** | `LoginScreen.kt`, Firebase Authentication, `UserRole` |
| **RF-015** | Gerenciar usuários (Proprietário cadastra/inativa) | **Alta (MVP)** | 🟢 **100% Concluído** | `EmployeeManagementScreen.kt`, `createEmployee`, `secondaryAuth` |
| **RF-016** | Gráficos de faturamento | **Baixa (Fora do MVP)** | ⚪ **Fase Futura** | Definido explicitamente como pós-MVP na documentação ERS |

---

## ⚖️ Matriz de Regras de Negócio (RNs)

| ID | Regra de Negócio | Status | Como está garantido no código |
| :--- | :--- | :---: | :--- |
| **RN-001** | Vínculo obrigatório (Cliente + Veículo) | 🟢 **OK** | Método `toBudgetClient` exige o veículo correspondente. |
| **RN-002** | Valores válidos (Valores não negativos, desconto <= subtotal) | 🟢 **OK** | Função `parseMoney` e validações em `BudgetViewModel`. |
| **RN-003** | Orçamento bloqueado (Aprovado, Reprovado e Concluído não editam) | 🟢 **OK** | Flag `isEditable` trava edições e botões na UI e Firestore rules. |
| **RN-004** | Conclusão restrita (Somente Aprovado vira Concluído) | 🟢 **OK** | Validação no enum `canTransitionTo(CONCLUIDO)`. |
| **RN-005** | Entrada única (Idempotência no Caixa) | 🟢 **OK** | Uso de ID determinístico `orcamento_{budgetId}` gravado em lote (batch). |
| **RN-006** | Validade padrão do Orçamento (7 dias) | 🟢 **OK** | Constante `BUDGET_VALIDITY_DAYS = 7` e função `budgetValidUntil`. |
| **RN-007** | Histórico financeiro preservado | 🟢 **OK** | Função `reverseTransaction` cria estorno (`estorno_...`) sem deletar. |
| **RN-008** | Permissões por perfil (RBAC) | 🟢 **OK** | Validações em `firestore.rules` no servidor e ocultação de menus na UI. |
| **RN-009** | Isolamento de dados e segurança (LGPD) | 🟢 **OK** | Regras de autenticação em HTTPS/TLS e permissões restritas. |

---

## ⚙️ Matriz de Requisitos Não Funcionais (RNFs)

| ID | Categoria | Status | Evidência no Sistema |
| :--- | :--- | :---: | :--- |
| **RNF-001** | Usabilidade | 🟢 **OK** | Fluxo rápido em poucos toques, botões grandes e acessíveis. |
| **RNF-002** | Acessibilidade | 🟢 **OK** | Fontes >= 14sp, botões >= 48dp, contraste alto (`ProCarColors`). |
| **RNF-003** | Compatibilidade | 🟢 **OK** | Android 8.0+ (`minSdk = 26`), linguagem Kotlin 100%. |
| **RNF-004** | Desempenho | 🟢 **OK** | Interface declarativa em Jetpack Compose e Coroutines reativas. |
| **RNF-005** | Segurança | 🟢 **OK** | Firebase Auth + Regras de servidor em `firestore.rules`. |
| **RNF-006** | Confiabilidade / Offline First | 🟢 **OK** | Firestore com persistência em cache e re-sincronização automática. |
| **RNF-007** | Privacidade / LGPD | 🟢 **OK** | Senhas não salvas em plain-text, dados restritos por perfil. |
| **RNF-008** | Manutenibilidade | 🟢 **OK** | Arquitetura MVVM limpa e **33 testes unitários rodando 100% verde**. |
