// Copyright (c) 2026 ProCar. Todos os direitos reservados. Uso sujeito à licença em LICENSE.

package br.com.procar.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.compose.runtime.DisposableEffect
import br.com.procar.app.ui.theme.AppTheme
import br.com.procar.app.ui.theme.ThemePreferences
import br.com.procar.app.ui.theme.isAppInDarkTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ThemePreferences.load(this)
        setContent {
            val darkTheme = isAppInDarkTheme()
            // A barra superior do app é sempre grafite: relógio e ícones de status ficam claros.
            // A barra de navegação acompanha o fundo: ícones claros no escuro, escuros no claro.
            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                    navigationBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    }
                )
                onDispose {}
            }
            AppTheme(darkTheme = darkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()
                    val budgetViewModel: BudgetViewModel = viewModel()
                    val context = LocalContext.current

                    // Com alguém logado, mantém a logo da oficina sincronizada no cache usado pelo PDF
                    val loggedUser by budgetViewModel.currentUser.collectAsState()
                    if (loggedUser != null) budgetViewModel.workshopLogo.collectAsState()

                    // Erros de regra de negócio e de escrita chegam do ViewModel e são mostrados ao usuário
                    LaunchedEffect(budgetViewModel) {
                        budgetViewModel.errors.collect { message ->
                            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = Screen.Splash.route
                    ) {
                        composable(Screen.Splash.route) {
                            SplashScreen(onAnimationFinished = {
                                // Primeira vez neste aparelho: explica e pede as permissões antes do login
                                val next = if (PermissionOnboarding.isDone(context)) Screen.Login else Screen.Permissions
                                navController.navigate(next.route) {
                                    popUpTo(Screen.Splash.route) { inclusive = true }
                                }
                            })
                        }

                        composable(Screen.Permissions.route) {
                            PermissionsOnboardingScreen(onFinished = {
                                navController.navigate(Screen.Login.route) {
                                    popUpTo(Screen.Permissions.route) { inclusive = true }
                                }
                            })
                        }

                        composable(Screen.Login.route) {
                            LoginScreen(
                                viewModel = budgetViewModel,
                                onLoginSuccess = {
                                    navController.navigate(Screen.Dashboard.route) {
                                        popUpTo(Screen.Login.route) { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable(Screen.Settings.route) {
                            SettingsScreen(
                                viewModel = budgetViewModel,
                                onBack = { navController.popBackStack() },
                                onWorkshop = { navController.navigate(Screen.WorkshopSettings.route) },
                                onEmployees = { navController.navigate(Screen.EmployeeManagement.route) },
                                onPrivacy = { navController.navigate(Screen.Privacy.route) }
                            )
                        }

                        composable(Screen.Privacy.route) {
                            PrivacyScreen(viewModel = budgetViewModel, onBack = { navController.popBackStack() })
                        }

                        // RN-008: cada rota restrita confere a permissão antes de exibir a tela
                        composable(Screen.EmployeeManagement.route) {
                            PermissionGate(budgetViewModel, Permission.MANAGE_USERS, onBack = { navController.popBackStack() }) {
                                EmployeeManagementScreen(
                                    viewModel = budgetViewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }

                        composable(Screen.WorkshopSettings.route) {
                            PermissionGate(budgetViewModel, Permission.EDIT_WORKSHOP, onBack = { navController.popBackStack() }) {
                                WorkshopSettingsScreen(
                                    viewModel = budgetViewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }

                        composable(Screen.Dashboard.route) {
                            DashboardScreen(
                                viewModel = budgetViewModel,
                                onNavigateToNewBudget = { 
                                    budgetViewModel.startNewBudget()
                                    navController.navigate(Screen.ClientSelection.route) 
                                },
                                onNavigateToList = { navController.navigate(Screen.BudgetList.route) },
                                onNavigateToApproved = { navController.navigate(Screen.ApprovedBudgets.route) },
                                onNavigateToCashFlow = { navController.navigate(Screen.CashFlow.route) },
                                onNavigateToSettings = { navController.navigate(Screen.Settings.route) },
                                onLogout = {
                                    budgetViewModel.logout()
                                    navController.navigate(Screen.Login.route) {
                                        popUpTo(Screen.Dashboard.route) { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable(Screen.BudgetList.route) {
                            BudgetListScreen(
                                viewModel = budgetViewModel,
                                onBack = { navController.popBackStack() },
                                onSelectBudget = { id -> 
                                    navController.navigate(Screen.FinalResult.createRoute(id))
                                },
                                onEditBudget = {
                                    navController.navigate(Screen.ClientSelection.route)
                                }
                            )
                        }

                        composable(Screen.ApprovedBudgets.route) {
                            ApprovedBudgetsScreen(
                                viewModel = budgetViewModel,
                                onBack = { navController.popBackStack() },
                                onSelectBudget = { id -> 
                                    navController.navigate(Screen.FinalResult.createRoute(id))
                                },
                                onEditBudget = {
                                    navController.navigate(Screen.ClientSelection.route)
                                }
                            )
                        }

                        composable(Screen.CashFlow.route) {
                            PermissionGate(budgetViewModel, Permission.CASH_FLOW, onBack = { navController.popBackStack() }) {
                                CashFlowScreen(
                                    viewModel = budgetViewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }

                        composable(Screen.ClientSelection.route) {
                            PermissionGate(budgetViewModel, Permission.MANAGE_BUDGETS, onBack = { navController.popBackStack() }) {
                                ClientSelectionScreen(
                                    viewModel = budgetViewModel,
                                    onBack = { navController.popBackStack() },
                                    onNext = { navController.navigate(Screen.ItemSelection.route) }
                                )
                            }
                        }

                        composable(Screen.ItemSelection.route) {
                            PermissionGate(budgetViewModel, Permission.MANAGE_BUDGETS, onBack = { navController.popBackStack() }) {
                                ItemSelectionScreen(
                                    viewModel = budgetViewModel,
                                    onBack = { navController.popBackStack() },
                                    onNext = { navController.navigate(Screen.Review.route) }
                                )
                            }
                        }

                        composable(Screen.Review.route) {
                            PermissionGate(budgetViewModel, Permission.MANAGE_BUDGETS, onBack = { navController.popBackStack() }) {
                            ReviewScreen(
                                viewModel = budgetViewModel,
                                onBack = { navController.popBackStack() },
                                onConfirm = {
                                    val budgetId = budgetViewModel.currentBudget.value.id
                                    budgetViewModel.finalizeBudget()
                                    navController.navigate(Screen.FinalResult.createRoute(budgetId)) {
                                        popUpTo(Screen.Dashboard.route) { inclusive = false }
                                    }
                                }
                            )
                            }
                        }

                        composable(
                            route = Screen.FinalResult.route,
                            arguments = listOf(
                                navArgument("budgetId") { type = NavType.StringType }
                            )
                        ) { backStackEntry ->
                            val budgetId = backStackEntry.arguments?.getString("budgetId") ?: ""
                            FinalResultScreen(
                                budgetId = budgetId,
                                viewModel = budgetViewModel,
                                onBackToDashboard = {
                                    navController.navigate(Screen.Dashboard.route) {
                                        popUpTo(Screen.Dashboard.route) { inclusive = true }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
