package com.example.provabaiocomomatheus

sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object Login : Screen("login")
    object EmployeeManagement : Screen("employee_management")
    object Dashboard : Screen("dashboard")
    object BudgetList : Screen("budget_list")
    object ApprovedBudgets : Screen("approved_budgets")
    object ClientSelection : Screen("client_selection")
    object BudgetCreation : Screen("budget_creation")
    object ItemSelection : Screen("item_selection")
    object Review : Screen("review")
    object CashFlow : Screen("cash_flow")
    object FinalResult : Screen("final_result/{budgetId}") {
        fun createRoute(budgetId: String) = "final_result/$budgetId"
    }
}
