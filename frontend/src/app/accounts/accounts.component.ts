import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, Validators, ReactiveFormsModule } from '@angular/forms';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatSelectModule } from '@angular/material/select';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { MatInputModule } from '@angular/material/input';
import { Router } from '@angular/router';
import { AuthService } from '../core/services/auth.service';
import { AccountService } from '../core/services/account.service';
import { Account, AccountType } from '../core/models';
import { PageHeaderComponent } from '../shared/components/page-header/page-header.component';
import { AccountCardComponent } from '../shared/components/account-card/account-card.component';
import { ConfirmDialogComponent } from '../shared/components/confirm-dialog/confirm-dialog.component';
import { getAccountMeta } from '../shared/utils/account-type.util';

@Component({
  selector: 'app-accounts',
  standalone: true,
  imports: [
    CommonModule, ReactiveFormsModule,
    MatFormFieldModule, MatSelectModule, MatButtonModule, MatInputModule,
    MatIconModule, MatSnackBarModule, MatProgressSpinnerModule, MatDialogModule,
    PageHeaderComponent, AccountCardComponent
  ],
  templateUrl: './accounts.component.html',
  styleUrl: './accounts.component.scss'
})
export class AccountsComponent implements OnInit {
  accounts: Account[] = [];
  createForm: FormGroup; // Left for backward compatibility / preview
  applicationForm: FormGroup;
  accountTypes: AccountType[] = ['SAVINGS', 'CURRENT', 'BUSINESS', 'SALARY'];
  creating = false;
  submittingApp = false;
  loading = true;
  selectedTypeMeta = getAccountMeta('SAVINGS');

  getAccountMeta = getAccountMeta;

  constructor(
    private fb: FormBuilder,
    private auth: AuthService,
    private accountService: AccountService,
    private router: Router,
    private snackBar: MatSnackBar,
    private dialog: MatDialog
  ) {
    this.createForm = this.fb.group({ accountType: ['SAVINGS', Validators.required] });
    this.createForm.get('accountType')?.valueChanges.subscribe((t: AccountType) => {
      this.selectedTypeMeta = getAccountMeta(t);
    });

    this.applicationForm = this.fb.group({
      fullName: ['', [Validators.required, Validators.maxLength(150)]],
      email: ['', [Validators.required, Validators.email]],
      phone: ['', [Validators.required, Validators.pattern(/^\+?[0-9\-\s]{7,15}$/)]],
      dateOfBirth: ['', Validators.required],
      gender: ['', Validators.required],
      address: ['', Validators.required],
      aadhaarNumber: ['', [Validators.required, Validators.pattern(/^\d{12}$/)]],
      panNumber: ['', [Validators.required, Validators.pattern(/^[A-Z]{5}[0-9]{4}[A-Z]{1}$/)]],
      accountType: ['SAVINGS', Validators.required]
    });

    this.applicationForm.get('accountType')?.valueChanges.subscribe((t: AccountType) => {
      this.selectedTypeMeta = getAccountMeta(t);
    });

    this.applicationForm.get('aadhaarNumber')?.valueChanges.subscribe(val => {
      if (val) {
        const cleaned = val.replace(/\D/g, '');
        if (val !== cleaned) {
          this.applicationForm.get('aadhaarNumber')?.setValue(cleaned, { emitEvent: false });
        }
      }
    });

    this.applicationForm.get('panNumber')?.valueChanges.subscribe(val => {
      if (val) {
        const cleaned = val.toUpperCase().replace(/[^A-Z0-9]/g, '');
        if (val !== cleaned) {
          this.applicationForm.get('panNumber')?.setValue(cleaned, { emitEvent: false });
        }
      }
    });
  }

  ngOnInit(): void {
    if (this.auth.getCurrentUser()?.role === 'ADMIN' && !this.auth.isAccessedMode()) {
      this.router.navigate(['/dashboard']);
      return;
    }
    this.loadAccounts();
  }

  loadAccounts(): void {
    const user = this.auth.getEffectiveUser();
    if (!user) return;
    this.loading = true;
    this.accountService.getUserAccounts(user.id).subscribe({
      next: (a) => { this.accounts = a; this.loading = false; },
      error: () => { this.loading = false; }
    });
  }

  openApplicationModal(templateRef: any): void {
    const user = this.auth.getEffectiveUser();
    if (user) {
      this.applicationForm.patchValue({
        fullName: user.fullName || '',
        email: user.email || '',
        phone: user.phone || '',
        dateOfBirth: user.dateOfBirth ? user.dateOfBirth.substring(0, 10) : '',
        gender: user.gender || '',
        accountType: 'SAVINGS'
      });
    }
    this.dialog.open(templateRef, {
      width: '600px',
      maxHeight: '90vh'
    });
  }

  submitApplication(dialogRef: any): void {
    if (this.applicationForm.invalid) {
      this.applicationForm.markAllAsTouched();
      return;
    }
    this.submittingApp = true;
    this.accountService.applyForAccount(this.applicationForm.value).subscribe({
      next: () => {
        this.snackBar.open('Account application submitted successfully! Pending admin review.', 'Close', { duration: 5000, panelClass: 'snack-success' });
        dialogRef.close();
        this.submittingApp = false;
      },
      error: (err) => {
        this.snackBar.open(err.error?.message || 'Failed to submit application', 'Close', { duration: 4000, panelClass: 'snack-error' });
        this.submittingApp = false;
      }
    });
  }

  deleteAccount(id: number): void {
    const account = this.accounts.find(a => a.id === id);
    if (!account) return;

    const dialogRef = this.dialog.open(ConfirmDialogComponent, {
      width: '400px',
      data: {
        title: 'Close Account',
        message: `Are you sure you want to close account ${account.accountNumber}? This action cannot be undone.`,
        confirmText: 'Close Account',
        cancelText: 'Cancel'
      }
    });

    dialogRef.afterClosed().subscribe(result => {
      if (result) {
        this.accountService.deleteAccount(id).subscribe({
          next: () => {
            this.snackBar.open('Account closed successfully', 'Close', { duration: 3000, panelClass: 'snack-success' });
            this.loadAccounts();
          },
          error: (err) => {
            this.snackBar.open(err.error?.message || 'Failed to close account', 'Close', { duration: 4000, panelClass: 'snack-error' });
          }
        });
      }
    });
  }
}
