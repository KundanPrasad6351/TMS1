import { Component, OnInit, TemplateRef, ViewChild } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, Validators, ReactiveFormsModule } from '@angular/forms';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatSelectModule } from '@angular/material/select';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { Router } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { AdminService } from '../../core/services/admin.service';
import { AccountService } from '../../core/services/account.service';
import { UserService } from '../../core/services/user.service';
import { AuthService } from '../../core/services/auth.service';
import { User, Account } from '../../core/models';
import { PageHeaderComponent } from '../../shared/components/page-header/page-header.component';
import { ConfirmDialogComponent } from '../../shared/components/confirm-dialog/confirm-dialog.component';

@Component({
  selector: 'app-users-management',
  standalone: true,
  imports: [
    CommonModule, ReactiveFormsModule, FormsModule,
    MatFormFieldModule, MatInputModule, MatButtonModule, MatSelectModule,
    MatIconModule, MatSnackBarModule, MatProgressSpinnerModule, MatDialogModule,
    PageHeaderComponent
  ],
  templateUrl: './users-management.component.html',
  styleUrl: './users-management.component.scss'
})
export class UsersManagementComponent implements OnInit {
  users: User[] = [];
  loading = true;
  expandedUserId: number | null = null;
  userAccounts: { [key: number]: Account[] } = {};
  loadingAccounts: { [key: number]: boolean } = {};
  
  editForm: FormGroup;
  selectedUser: User | null = null;
  updatingUser = false;

  searchAccountNumber = '';
  isSearched = false;
  originalUsers: User[] = [];

  @ViewChild('editDialog') editDialog!: TemplateRef<any>;

  constructor(
    private adminService: AdminService,
    private accountService: AccountService,
    private userService: UserService,
    private auth: AuthService,
    private router: Router,
    private fb: FormBuilder,
    private snackBar: MatSnackBar,
    private dialog: MatDialog
  ) {
    this.editForm = this.fb.group({
      fullName: ['', [Validators.required, Validators.maxLength(150)]],
      email: ['', [Validators.required, Validators.email, Validators.maxLength(255)]],
      phone: ['', [Validators.required, Validators.pattern(/^\+?[0-9\-\s]{7,15}$/)]],
      dateOfBirth: [''],
      gender: [''],
      address: [''],
      aadhaarNumber: ['', Validators.pattern(/^\d{12}$/)],
      panNumber: ['', Validators.pattern(/^[A-Z]{5}[0-9]{4}[A-Z]{1}$/)]
    });

    this.editForm.get('aadhaarNumber')?.valueChanges.subscribe(val => {
      if (val) {
        const cleaned = val.replace(/\D/g, '');
        if (val !== cleaned) {
          this.editForm.get('aadhaarNumber')?.setValue(cleaned, { emitEvent: false });
        }
      }
    });

    this.editForm.get('panNumber')?.valueChanges.subscribe(val => {
      if (val) {
        const cleaned = val.toUpperCase().replace(/[^A-Z0-9]/g, '');
        if (val !== cleaned) {
          this.editForm.get('panNumber')?.setValue(cleaned, { emitEvent: false });
        }
      }
    });
  }

  ngOnInit(): void {
    this.loadUsers();
  }

  loadUsers(): void {
    this.loading = true;
    this.adminService.getAllUsers().subscribe({
      next: (res) => {
        // Exclude admins from users management
        this.users = res.filter(u => u.role !== 'ADMIN');
        this.loading = false;
      },
      error: () => {
        this.snackBar.open('Failed to load users', 'Close', { duration: 4000 });
        this.loading = false;
      }
    });
  }

  searchUser(): void {
    if (this.searchAccountNumber.length !== 14) {
      this.snackBar.open('Please enter a 14-digit account number', 'Close', { duration: 4000 });
      return;
    }
    this.loading = true;
    this.adminService.getUserByAccountNumber(this.searchAccountNumber).subscribe({
      next: (user) => {
        if (this.originalUsers.length === 0) {
          this.originalUsers = [...this.users];
        }
        this.users = [user];
        this.isSearched = true;
        this.expandedUserId = user.id;
        this.loadUserAccounts(user.id);
        this.loading = false;
      },
      error: (err) => {
        this.snackBar.open(err.error?.message || 'No user found with this account number', 'Close', { duration: 4000, panelClass: 'snack-error' });
        this.loading = false;
      }
    });
  }

  clearSearch(): void {
    this.searchAccountNumber = '';
    this.isSearched = false;
    if (this.originalUsers.length > 0) {
      this.users = [...this.originalUsers];
      this.originalUsers = [];
    } else {
      this.loadUsers();
    }
    this.expandedUserId = null;
  }

  accessUserAccount(user: User): void {
    const accounts = this.userAccounts[user.id] || [];
    const primaryAccountNumber = accounts.length > 0 ? accounts[0].accountNumber : undefined;
    
    this.adminService.logAccess(primaryAccountNumber, user.username).subscribe({
      next: () => {
        this.auth.accessUser(user);
        this.snackBar.open(`Accessing ${user.fullName}'s account.`, 'Close', { duration: 3000 });
        this.router.navigate(['/dashboard']);
      },
      error: () => {
        // Fallback even if logAccess call fails
        this.auth.accessUser(user);
        this.router.navigate(['/dashboard']);
      }
    });
  }

  toggleUser(userId: number): void {
    if (this.expandedUserId === userId) {
      this.expandedUserId = null;
      return;
    }
    
    this.expandedUserId = userId;
    if (!this.userAccounts[userId]) {
      this.loadUserAccounts(userId);
    }
  }

  loadUserAccounts(userId: number): void {
    this.loadingAccounts[userId] = true;
    this.accountService.getUserAccounts(userId).subscribe({
      next: (accounts) => {
        this.userAccounts[userId] = accounts;
        this.loadingAccounts[userId] = false;
      },
      error: () => {
        this.snackBar.open('Failed to load user accounts', 'Close', { duration: 4000 });
        this.loadingAccounts[userId] = false;
      }
    });
  }

  freezeAccount(account: Account, userId: number): void {
    this.accountService.freezeAccount(account.id).subscribe({
      next: () => {
        this.snackBar.open(`Account ${account.accountNumber} has been frozen.`, 'Close', { duration: 4000 });
        this.loadUserAccounts(userId);
      },
      error: (err) => {
        this.snackBar.open(err.error?.message || 'Failed to freeze account', 'Close', { duration: 4000 });
      }
    });
  }

  unfreezeAccount(account: Account, userId: number): void {
    this.accountService.unfreezeAccount(account.id).subscribe({
      next: () => {
        this.snackBar.open(`Account ${account.accountNumber} has been unfrozen.`, 'Close', { duration: 4000 });
        this.loadUserAccounts(userId);
      },
      error: (err) => {
        this.snackBar.open(err.error?.message || 'Failed to unfreeze account', 'Close', { duration: 4000 });
      }
    });
  }

  deleteAccount(account: Account, userId: number): void {
    const dialogRef = this.dialog.open(ConfirmDialogComponent, {
      width: '400px',
      data: {
        title: 'Delete Account Permanently',
        message: `Are you sure you want to permanently delete account ${account.accountNumber}? This will disassociate transaction history and cannot be undone.`,
        confirmText: 'Delete Permanently',
        cancelText: 'Cancel'
      }
    });

    dialogRef.afterClosed().subscribe(result => {
      if (result) {
        this.accountService.deleteAccount(account.id).subscribe({
          next: () => {
            this.snackBar.open(`Account ${account.accountNumber} deleted permanently.`, 'Close', { duration: 4000 });
            this.loadUserAccounts(userId);
          },
          error: (err) => {
            this.snackBar.open(err.error?.message || 'Failed to delete account', 'Close', { duration: 4000 });
          }
        });
      }
    });
  }

  openEditDialog(user: User): void {
    this.selectedUser = user;
    this.editForm.patchValue({
      fullName: user.fullName,
      email: user.email,
      phone: user.phone,
      dateOfBirth: user.dateOfBirth ? user.dateOfBirth.substring(0, 10) : '',
      gender: user.gender || '',
      address: user.address || '',
      aadhaarNumber: user.aadhaarNumber || '',
      panNumber: user.panNumber || ''
    });

    this.dialog.open(this.editDialog, {
      width: '600px',
      maxHeight: '90vh'
    });
  }

  submitEdit(dialogRef: any): void {
    if (this.editForm.invalid || !this.selectedUser) return;
    this.updatingUser = true;

    this.userService.adminUpdateUserProfile(this.selectedUser.id, this.editForm.value).subscribe({
      next: () => {
        this.snackBar.open('User profile updated successfully.', 'Close', { duration: 4000 });
        dialogRef.close();
        this.loadUsers();
        this.updatingUser = false;
        this.selectedUser = null;
      },
      error: (err) => {
        this.snackBar.open(err.error?.message || 'Failed to update user profile', 'Close', { duration: 4000 });
        this.updatingUser = false;
      }
    });
  }
}
