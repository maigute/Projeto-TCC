# Análise Técnica do Projeto ProCar (AppOficina)

Esta análise foi realizada comparando o **Relatório Técnico (Versão 1.0)** fornecido com o **código-fonte atual** presente no repositório do projeto. Como Desenvolvedor Sênior Android, avaliei a arquitetura, o atendimento aos requisitos, as divergências entre o planejamento e a implementação atual, e os próximos passos cruciais para a entrega do TCC.

---

## 1. Divergência Crítica: Arquitetura Planejada vs. Implementada

| Aspecto | Relatório Técnico (Planejado) | Código Atual (Implementado) |
| :--- | :--- | :--- |
| **Banco de Dados** | Cloud Firestore (Nuvem + Offline First) | **Room Database** (SQLite local) |
| **Autenticação** | Firebase Authentication | **Local** (Tabela `users` no Room + Acesso mestre hardcoded) |
| **Tipos de Dados Monetários** | `Long` (em centavos) para evitar arredondamentos | `Double` (em reais) nas entidades e modelos |
| **Segurança** | Firebase Security Rules no servidor | Validações puramente locais em ViewModel/UI |

> [!IMPORTANT]
> **Ponto de Atenção para o TCC:** O relatório oficial especifica uma arquitetura baseada em **Firebase (Firestore + Auth)**, incluindo regras de segurança no servidor, idempotência em batch e persistência em nuvem. No entanto, o código atual está totalmente implementado com **Room (banco de dados local SQLite)**.
>
> *Recomendação:* Os autores precisam decidir se vão **atualizar o relatório técnico** para refletir a arquitetura local (Room), ou se vão **migrar a aplicação para o Firebase** conforme especificado no documento.

---

## 2. Status dos Requisitos (Relatório vs. Código)

### Requisitos Atendidos no Código Atual:
* **RF-001 / RF-002 (Clientes e Veículos):** Implementado em [Models.kt](file:///mnt/hd500/AndroidDev/Projetos/Projeto-TCC/app/src/main/java/com/example/provabaiocomomatheus/Models.kt) e [Database.kt](file:///mnt/hd500/AndroidDev/Projetos/Projeto-TCC/app/src/main/java/com/example/provabaiocomomatheus/Database.kt). *(Observação: Faltam campos de e-mail no cliente e ano/quilometragem no veículo mencionados no relatório).*
* **RF-004 a RF-007 (Orçamentos e Itens):** Totalmente funcionais com cálculo de subtotais, descontos e margens de lucro ([BudgetViewModel.kt](file:///mnt/hd500/AndroidDev/Projetos/Projeto-TCC/app/src/main/java/com/example/provabaiocomomatheus/BudgetViewModel.kt)).
* **RF-008 (Status do Orçamento):** Implementado (`PENDENTE`, `APROVADO`, `REPROVADO`). *(O relatório cita: Rascunho, Enviado, Aprovado, Recusado, Concluído).*
* **RF-011 a RF-013 (Fluxo de Caixa):** Implementado em [CashFlowScreen.kt](file:///mnt/hd500/AndroidDev/Projetos/Projeto-TCC/app/src/main/java/com/example/provabaiocomomatheus/CashFlowScreen.kt) com inserção automática ao aprovar orçamento.
* **RF-014 / RF-015 (Perfis):** Implementado com `ADMIN` e `FUNCIONARIO`. *(O relatório cita Proprietário, Gerente e Atendente).*

### Requisitos Pendentes / Ausentes no Código Atual:
1. **RF-009 e RF-010 (Geração de PDF e Envio via WhatsApp / E-mail):**
   * **Status:** Não implementado no código atual. Não há rotina de criação de PDF com `PdfDocument` nem `Intent` de compartilhamento.
2. **Campos detalhados do Veículo (Ano e Quilometragem):**
   * **Status:** A modelagem atual (`Client` em [Models.kt](file:///mnt/hd500/AndroidDev/Projetos/Projeto-TCC/app/src/main/java/com/example/provabaiocomomatheus/Models.kt)) possui apenas `vehicle` e `plate`, faltando ano e km citados no RF-002.
3. **Catálogo de Peças e Serviços (RF-003):**
   * **Status:** O relatório lista como "se houver tempo no MVP", e atualmente os itens são digitados diretamente no orçamento, sem um cadastro centralizado de produtos/serviços pré-cadastrados.

---

## 3. Avaliação Técnica e Qualidade de Código

* **Pontos Fortes:**
  * O aplicativo compila sem erros (`assembleDebug` verde).
  * Separação limpa em camadas (Telas Compose, ViewModels, Room DAOs).
  * Uso reativo de coroutines e `StateFlow`.
* **Riscos Identificados:**
  * **Uso de `Double` para Moeda:** O relatório menciona que os valores são salvos em centavos (`Long`), mas o código utiliza `Double` (`value: Double`, `costPrice: Double`). Em cálculos financeiros, `Double` pode causar erros de arredondamento de centavos.
  * **Falta de Testes Unitários e de UI:** Conforme a Seção 5 do relatório, há meta de 80% de cobertura de testes, mas o projeto possui apenas os testes padrão de boilerplate (`ExampleUnitTest.kt` e `ExampleInstrumentedTest.kt`).

---

## 4. O que falta fazer para a Versão Final (Próximos Passos Prioritários)

1. **Decisão Arquitetural:** Alinhar o Relatório Técnico com a realidade do código (ou adotar Room local na documentação, ou implementar o Firebase). Se o TCC aceitar banco local Room, atualize o documento da Versão 1.0.
2. **Implementar Geração de PDF e Compartilhamento (RF-009 / RF-010):**
   * Criar um utilitário para gerar o PDF do orçamento formatado e disparar a `Intent` de envio via WhatsApp / E-mail.
3. **Ajustes na Modelagem de Dados:**
   * Incluir `year` e `mileage` na entidade/modelo de veículo, e `email` no cliente para atender 100% aos requisitos RF-001/RF-002.
4. **Escrever Testes Unitários:**
   * Cobrir a lógica do `BudgetViewModel` (cálculo de totais, margem de lucro e transações de caixa) com testes JUnit.
5. **Polimento e Validações de Entrada:**
   * Adicionar validações contra valores negativos, campos em branco e tratamento de exceções na interface.
