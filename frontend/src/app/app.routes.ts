import { Routes } from '@angular/router';
import { authGuard, guestGuard, adminGuard, userGuard } from './core/guards/auth.guard';
import { MainLayoutComponent } from './layouts/main-layout/main-layout.component';
import { AuthLayoutComponent } from './layouts/auth-layout/auth-layout.component';

export const routes: Routes = [
  { path: '', redirectTo: 'dashboard', pathMatch: 'full' },
  {
    path: 'auth',
    component: AuthLayoutComponent,
    canActivate: [guestGuard],
    children: [
      { path: 'login', loadComponent: () => import('./auth/login/login.component').then(m => m.LoginComponent) },
      { path: 'register', loadComponent: () => import('./auth/register/register.component').then(m => m.RegisterComponent) },
      { path: 'forgot-password', loadComponent: () => import('./auth/forgot-password/forgot-password.component').then(m => m.ForgotPasswordComponent) },
      { path: 'reset-password', loadComponent: () => import('./auth/forgot-password/forgot-password.component').then(m => m.ForgotPasswordComponent) },
      { path: '', redirectTo: 'login', pathMatch: 'full' }
    ]
  },
  {
    path: '',
    component: MainLayoutComponent,
    canActivate: [authGuard],
    children: [
      { path: 'dashboard', loadComponent: () => import('./dashboard/dashboard.component').then(m => m.DashboardComponent) },
      { path: 'profile', loadComponent: () => import('./profile/profile.component').then(m => m.ProfileComponent) },
      { path: 'accounts', loadComponent: () => import('./accounts/accounts.component').then(m => m.AccountsComponent) },
      { path: 'admin/users', loadComponent: () => import('./admin/users-management/users-management.component').then(m => m.UsersManagementComponent), canActivate: [adminGuard] },
      { path: 'admin/applications', loadComponent: () => import('./admin/applications-management/applications-management.component').then(m => m.ApplicationsManagementComponent), canActivate: [adminGuard] },
      { path: 'transactions/deposit', loadComponent: () => import('./transactions/deposit/deposit.component').then(m => m.DepositComponent), canActivate: [adminGuard] },
      { path: 'transactions/withdraw', loadComponent: () => import('./transactions/withdraw/withdraw.component').then(m => m.WithdrawComponent), canActivate: [adminGuard] },
      { path: 'transactions/transfer', loadComponent: () => import('./transactions/transfer/transfer.component').then(m => m.TransferComponent) },
      { path: 'transactions/self-transfer', loadComponent: () => import('./transactions/self-transfer/self-transfer.component').then(m => m.SelfTransferComponent), canActivate: [userGuard] },
      { path: 'transactions/history', loadComponent: () => import('./transactions/history/history.component').then(m => m.HistoryComponent) },
      { path: 'beneficiaries', loadComponent: () => import('./beneficiaries/beneficiaries.component').then(m => m.BeneficiariesComponent), canActivate: [userGuard] }
    ]
  },
  { path: '**', redirectTo: 'dashboard' }
];
