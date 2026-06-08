import { Component, ViewChild, OnInit, OnDestroy } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { BreakpointObserver } from '@angular/cdk/layout';
import { CommonModule } from '@angular/common';
import { MatToolbarModule } from '@angular/material/toolbar';
import { MatSidenavModule, MatSidenav } from '@angular/material/sidenav';
import { MatIconModule } from '@angular/material/icon';
import { MatButtonModule } from '@angular/material/button';
import { MatListModule } from '@angular/material/list';
import { MatMenuModule } from '@angular/material/menu';
import { MatDividerModule } from '@angular/material/divider';
import { MatSlideToggleModule } from '@angular/material/slide-toggle';
import { Subject, takeUntil } from 'rxjs';
import { AuthService } from '../../core/services/auth.service';
import { User } from '../../core/models';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';

interface NavItem {
  label: string;
  icon: string;
  route: string;
}

@Component({
  selector: 'app-main-layout',
  standalone: true,
  imports: [
    CommonModule, RouterOutlet, RouterLink, RouterLinkActive,
    MatToolbarModule, MatSidenavModule, MatIconModule,
    MatButtonModule, MatListModule, MatMenuModule, MatDividerModule,
    MatSnackBarModule, MatSlideToggleModule
  ],
  templateUrl: './main-layout.component.html',
  styleUrl: './main-layout.component.scss'
})
export class MainLayoutComponent implements OnInit, OnDestroy {
  @ViewChild('drawer') drawer!: MatSidenav;

  user: User | null = null;
  accessedUser: User | null = null;
  isMobile = false;
  sidenavMode: 'side' | 'over' = 'side';
  sidenavOpened = true;
  currentDate = new Date();
  isDarkTheme = true;
  private destroy$ = new Subject<void>();

  navItems: NavItem[] = [];

  constructor(
    private auth: AuthService,
    private router: Router,
    private breakpoint: BreakpointObserver,
    private snackBar: MatSnackBar
  ) {}

  ngOnInit(): void {
    this.user = this.auth.getCurrentUser();
    this.accessedUser = this.auth.getAccessedUser();
    this.initTheme();
    this.setNavItems();
    
    this.auth.currentUser$.pipe(takeUntil(this.destroy$)).subscribe(u => {
      this.user = u;
      this.setNavItems();
    });

    this.auth.accessedUser$.pipe(takeUntil(this.destroy$)).subscribe(u => {
      this.accessedUser = u;
      this.setNavItems();
    });

    this.breakpoint.observe(['(max-width: 992px)'])
      .pipe(takeUntil(this.destroy$))
      .subscribe(result => {
        this.isMobile = result.matches;
        this.sidenavMode = this.isMobile ? 'over' : 'side';
        this.sidenavOpened = !this.isMobile;
      });
  }

  setNavItems(): void {
    if (this.user?.role === 'ADMIN') {
      if (this.isAccessedMode()) {
        this.navItems = [
          { label: 'User Dashboard', icon: 'dashboard', route: '/dashboard' },
          { label: 'Accounts', icon: 'account_balance_wallet', route: '/accounts' },
          { label: 'Transfer', icon: 'swap_horiz', route: '/transactions/transfer' },
          { label: 'Deposit Money', icon: 'add_circle_outline', route: '/transactions/deposit' },
          { label: 'Withdraw Money', icon: 'remove_circle_outline', route: '/transactions/withdraw' },
          { label: 'Transaction History', icon: 'receipt_long', route: '/transactions/history' },
          { label: 'Profile & Settings', icon: 'manage_accounts', route: '/profile' }
        ];
      } else {
        this.navItems = [
          { label: 'Admin Dashboard', icon: 'dashboard', route: '/dashboard' },
          { label: 'Users Management', icon: 'people', route: '/admin/users' },
          { label: 'Applications', icon: 'assignment', route: '/admin/applications' },
          { label: 'Profile & Settings', icon: 'manage_accounts', route: '/profile' }
        ];
      }
    } else {
      this.navItems = [
        { label: 'Dashboard', icon: 'dashboard', route: '/dashboard' },
        { label: 'Accounts', icon: 'account_balance_wallet', route: '/accounts' },
        { label: 'Transfer', icon: 'swap_horiz', route: '/transactions/transfer' },
        { label: 'Self Transfer', icon: 'sync_alt', route: '/transactions/self-transfer' },
        { label: 'Beneficiaries', icon: 'people_outline', route: '/beneficiaries' },
        { label: 'Transaction History', icon: 'receipt_long', route: '/transactions/history' },
        { label: 'Profile & Settings', icon: 'manage_accounts', route: '/profile' }
      ];
    }
  }

  toggleTheme(): void {
    this.isDarkTheme = !this.isDarkTheme;
    this.applyTheme();
  }

  private initTheme(): void {
    const savedTheme = localStorage.getItem('aegis-theme');
    this.isDarkTheme = savedTheme ? savedTheme === 'dark' : true;
    this.applyTheme();
  }

  private applyTheme(): void {
    document.body.classList.toggle('light-theme', !this.isDarkTheme);
    document.body.classList.toggle('dark-theme', this.isDarkTheme);
    localStorage.setItem('aegis-theme', this.isDarkTheme ? 'dark' : 'light');
  }

  isAccessedMode(): boolean {
    return this.auth.isAccessedMode();
  }

  exitAccessMode(): void {
    this.auth.exitAccess();
    this.snackBar.open('Exited accessed account view.', 'Close', { duration: 3000 });
    this.router.navigate(['/admin/users']);
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  closeDrawerOnMobile(): void {
    if (this.isMobile && this.drawer) {
      this.drawer.close();
    }
  }

  navigate(route: string): void {
    this.router.navigateByUrl(route);
    this.closeDrawerOnMobile();
  }

  isActive(route: string): boolean {
    return this.router.url === route || this.router.url.startsWith(`${route}/`);
  }

  logout(): void {
    this.auth.logout();
    this.router.navigate(['/auth/login']);
  }
}
