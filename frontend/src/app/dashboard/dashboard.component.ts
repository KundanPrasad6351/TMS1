import { Component, OnInit } from '@angular/core';
import { CommonModule, CurrencyPipe, DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { MatIconModule } from '@angular/material/icon';
import { MatButtonModule } from '@angular/material/button';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatTableModule } from '@angular/material/table';
import { AuthService } from '../core/services/auth.service';
import { AccountService } from '../core/services/account.service';
import { TransactionService } from '../core/services/transaction.service';
import { AdminService } from '../core/services/admin.service';
import { Account, Transaction } from '../core/models';
import { AccountCardComponent } from '../shared/components/account-card/account-card.component';
import { getStatusClass, getTransactionIcon } from '../shared/utils/account-type.util';
import { forkJoin, of } from 'rxjs';
import { catchError } from 'rxjs/operators';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [
    CommonModule, RouterLink, CurrencyPipe, DatePipe,
    MatIconModule, MatButtonModule, MatProgressSpinnerModule,
    MatTableModule, AccountCardComponent
  ],
  templateUrl: './dashboard.component.html',
  styleUrl: './dashboard.component.scss'
})
export class DashboardComponent implements OnInit {
  userName = '';
  currentDate = new Date();
  accounts: Account[] = [];
  recentTransactions: Transaction[] = [];
  totalBalance = 0;
  loading = true;
  txnColumns = ['icon', 'referenceNumber', 'transactionType', 'amount', 'transactionStatus', 'createdAt'];

  isAdmin = false;
  isAccessedMode = false;
  stats: any = null;

  getStatusClass = getStatusClass;
  getTransactionIcon = getTransactionIcon;

  constructor(
    private auth: AuthService,
    private accountService: AccountService,
    private transactionService: TransactionService,
    private adminService: AdminService
  ) {}

  ngOnInit(): void {
    const currentUser = this.auth.getCurrentUser();
    if (!currentUser) return;

    this.isAdmin = currentUser.role === 'ADMIN';
    this.isAccessedMode = this.auth.isAccessedMode();

    if (this.isAdmin && !this.isAccessedMode) {
      this.adminService.getDashboardStats().subscribe({
        next: (stats) => {
          this.stats = stats;
          this.loading = false;
        },
        error: () => {
          this.loading = false;
        }
      });
      return;
    }

    const user = this.auth.getEffectiveUser();
    if (!user) return;
    this.userName = user.fullName.split(' ')[0];

    this.accountService.getUserAccounts(user.id).subscribe({
      next: (accounts) => {
        this.accounts = accounts;
        this.totalBalance = accounts.reduce((s, a) => s + Number(a.balance), 0);
        if (accounts.length > 0) {
          const historyRequests = accounts.map(account =>
            this.transactionService.getHistory(account.accountNumber).pipe(catchError(() => of([] as Transaction[])))
          );
          forkJoin(historyRequests).subscribe({
            next: histories => {
              const byReference = new Map<string, Transaction>();
              histories.flat().forEach(txn => byReference.set(txn.referenceNumber, txn));
              this.recentTransactions = [...byReference.values()]
                .sort((a, b) => new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime())
                .slice(0, 8);
              this.loading = false;
            },
            error: () => { this.loading = false; }
          });
        } else {
          this.loading = false;
        }
      },
      error: () => { this.loading = false; }
    });
  }

  getGreeting(): string {
    const h = new Date().getHours();
    if (h < 12) return 'morning';
    if (h < 17) return 'afternoon';
    return 'evening';
  }
}
