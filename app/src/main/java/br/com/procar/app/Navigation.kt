// Copyright (c) 2026 ProCar. Todos os direitos reservados. Uso sujeito à licença em LICENSE.

package br.com.procar.app

sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object Permissions : Screen("permissions")
    object Login : Screen("login")
    object EmployeeManagement : Screen("employee_management")
    object Dashboard : Screen("dashboard")
    object BudgetList : Screen("budget_list")
    object ApprovedBudgets : Screen("approved_budgets")
    object ClientSelection : Screen("client_selection")
    object ItemSelection : Screen("item_selection")
    object Review : Screen("review")
    object CashFlow : Screen("cash_flow")
    object Settings : Screen("settings")
    object WorkshopSettings : Screen("workshop_settings")
    object Privacy : Screen("privacy")
    object FinalResult : Screen("final_result/{budgetId}") {
        fun createRoute(budgetId: String) = "final_result/$budgetId"
    }
}
