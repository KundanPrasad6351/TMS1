import { Component, OnInit, TemplateRef, ViewChild } from '@angular/core';
import { CommonModule, CurrencyPipe, DatePipe } from '@angular/common';
import { FormBuilder, FormGroup, Validators, ReactiveFormsModule } from '@angular/forms';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { UserService } from '../core/services/user.service';
import { AccountService } from '../core/services/account.service';
import { AuthService } from '../core/services/auth.service';
import { ActivatedRoute } from '@angular/router';
import { UserProfileResponse, Account } from '../core/models';
import { PageHeaderComponent } from '../shared/components/page-header/page-header.component';

@Component({
  selector: 'app-profile',
  standalone: true,
  imports: [
    CommonModule, ReactiveFormsModule, CurrencyPipe, DatePipe,
    MatFormFieldModule, MatInputModule, MatSelectModule, MatButtonModule, MatIconModule,
    MatSnackBarModule, MatProgressSpinnerModule, MatDialogModule, PageHeaderComponent
  ],
  templateUrl: './profile.component.html',
  styleUrl: './profile.component.scss'
})
export class ProfileComponent implements OnInit {
  profile: UserProfileResponse | null = null;
  accounts: Account[] = [];
  
  profileForm!: FormGroup;
  passwordForm!: FormGroup;
  changePinForm!: FormGroup;
  forgotPinForm!: FormGroup;
  resetPinForm!: FormGroup;

  loading = true;
  savingProfile = false;
  savingPassword = false;
  savingPin = false;
  requestingForgotPin = false;
  resettingPin = false;

  forgotPinStep = 1; // 1 = input identity, 2 = input reset token & new pin

  @ViewChild('changePinDialog') changePinDialog!: TemplateRef<any>;
  @ViewChild('forgotPinDialog') forgotPinDialog!: TemplateRef<any>;

  constructor(
    private fb: FormBuilder,
    private userService: UserService,
    private accountService: AccountService,
    private auth: AuthService,
    private snackBar: MatSnackBar,
    private dialog: MatDialog,
    private route: ActivatedRoute
  ) {}

  ngOnInit(): void {
    this.initForms();
    this.loadProfile();
    this.checkQueryParams();
  }

  private checkQueryParams(): void {
    this.route.queryParams.subscribe(params => {
      if (params['action'] === 'reset-pin' && params['token']) {
        const token = params['token'];
        const account = params['account'] || '';
        setTimeout(() => {
          this.openResetPinDialogWithToken(token, account);
        }, 500);
      }
    });
  }

  private openResetPinDialogWithToken(token: string, account: string): void {
    this.forgotPinStep = 2;
    this.forgotPinForm.reset();
    this.resetPinForm.reset();
    this.resetPinForm.patchValue({ token: token });
    this.dialog.open(this.forgotPinDialog, { width: '400px', disableClose: true });
  }

  private initForms(): void {
    // Note: Username is read-only.
    // For standard USER, fullName, dateOfBirth, gender, address, aadhaar, pan are disabled on load.
    // For ADMIN, they are all enabled.
    this.profileForm = this.fb.group({
      username: [{ value: '', disabled: true }],
      fullName: ['', Validators.required],
      email: ['', [Validators.required, Validators.email]],
      phone: ['', [Validators.required, Validators.pattern(/^\+?[0-9\-\s]{7,15}$/)]],
      dateOfBirth: [''],
      gender: [''],
      address: [''],
      aadhaarNumber: ['', Validators.pattern(/^\d{12}$/)],
      panNumber: ['', Validators.pattern(/^[A-Z]{5}[0-9]{4}[A-Z]{1}$/)]
    });

    this.profileForm.get('aadhaarNumber')?.valueChanges.subscribe(val => {
      if (val) {
        const cleaned = val.replace(/\D/g, '');
        if (val !== cleaned) {
          this.profileForm.get('aadhaarNumber')?.setValue(cleaned, { emitEvent: false });
        }
      }
    });

    this.profileForm.get('panNumber')?.valueChanges.subscribe(val => {
      if (val) {
        const cleaned = val.toUpperCase().replace(/[^A-Z0-9]/g, '');
        if (val !== cleaned) {
          this.profileForm.get('panNumber')?.setValue(cleaned, { emitEvent: false });
        }
      }
    });

    this.passwordForm = this.fb.group({
      currentPassword: ['', Validators.required],
      newPassword: ['', [
        Validators.required,
        Validators.minLength(8),
        Validators.pattern('^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&#])[A-Za-z\\d@$!%*?&#]{8,}$')
      ]],
      confirmPassword: ['', Validators.required]
    }, { validators: this.passwordMatchValidator });

    this.changePinForm = this.fb.group({
      accountNumber: ['', Validators.required],
      oldPin: ['', [Validators.required, Validators.pattern(/^\d{4}$/)]],
      newPin: ['', [Validators.required, Validators.pattern(/^\d{4}$/)]],
      confirmPin: ['', Validators.required]
    }, { validators: this.pinMatchValidator });

    this.forgotPinForm = this.fb.group({
      accountNumber: ['', Validators.required],
      email: ['', [Validators.required, Validators.email]],
      phone: ['', [Validators.required, Validators.pattern(/^\+?[0-9\-\s]{7,15}$/)]]
    });

    this.resetPinForm = this.fb.group({
      token: ['', Validators.required],
      newPin: ['', [Validators.required, Validators.pattern(/^\d{4}$/)]],
      confirmPin: ['', Validators.required]
    }, { validators: this.pinMatchValidatorForReset });
  }

  private passwordMatchValidator(g: FormGroup) {
    return g.get('newPassword')?.value === g.get('confirmPassword')?.value
      ? null : { mismatch: true };
  }

  private pinMatchValidator(g: FormGroup) {
    return g.get('newPin')?.value === g.get('confirmPin')?.value
      ? null : { mismatch: true };
  }

  private pinMatchValidatorForReset(g: FormGroup) {
    return g.get('newPin')?.value === g.get('confirmPin')?.value
      ? null : { mismatch: true };
  }

  loadProfile(): void {
    this.loading = true;
    
    const effectiveUser = this.auth.getEffectiveUser();
    const isAccessed = this.auth.isAccessedMode();
    const profileObservable = isAccessed && effectiveUser
      ? this.userService.getUserProfile(effectiveUser.id)
      : this.userService.getUserProfile();

    profileObservable.subscribe({
      next: (data) => {
        this.profile = data;
        
        // Populate profile form
        this.profileForm.patchValue({
          username: data.username,
          fullName: data.fullName,
          email: data.email,
          phone: data.phone,
          dateOfBirth: data.dateOfBirth ? data.dateOfBirth.substring(0, 10) : '',
          gender: data.gender || '',
          address: data.address || '',
          aadhaarNumber: data.aadhaarNumber || '',
          panNumber: data.panNumber || ''
        });

        // Restrict standard USER fields only if logged-in user is not Admin
        const currentUser = this.auth.getCurrentUser();
        if (currentUser?.role !== 'ADMIN') {
          this.profileForm.get('fullName')?.disable();
          this.profileForm.get('dateOfBirth')?.disable();
          this.profileForm.get('gender')?.disable();
          this.profileForm.get('address')?.disable();
          this.profileForm.get('aadhaarNumber')?.disable();
          this.profileForm.get('panNumber')?.disable();
        } else {
          this.profileForm.get('fullName')?.enable();
          this.profileForm.get('dateOfBirth')?.enable();
          this.profileForm.get('gender')?.enable();
          this.profileForm.get('address')?.enable();
          this.profileForm.get('aadhaarNumber')?.enable();
          this.profileForm.get('panNumber')?.enable();
        }

        // Fetch User accounts for PIN management dropdowns
        this.accountService.getUserAccounts(data.id).subscribe({
          next: (accs) => {
            this.accounts = accs.filter(a => a.status === 'ACTIVE');
          }
        });

        this.loading = false;
      },
      error: () => {
        this.loading = false;
        this.snackBar.open('Failed to load profile details', 'Close', { duration: 4000, panelClass: 'snack-error' });
      }
    });
  }

  updateProfile(): void {
    if (this.profileForm.invalid) return;
    this.savingProfile = true;
    
    // We send getRawValue because some fields might be disabled for USER
    const payload = this.profileForm.getRawValue();

    const isAccessed = this.auth.isAccessedMode();
    const effectiveUser = this.auth.getEffectiveUser();

    const updateObservable = isAccessed && effectiveUser
      ? this.userService.adminUpdateUserProfile(effectiveUser.id, payload)
      : this.userService.updateUserProfile(payload);

    updateObservable.subscribe({
      next: (updated) => {
        this.profile = updated;
        this.snackBar.open('Profile updated successfully', 'Close', { duration: 3000, panelClass: 'snack-success' });
        this.savingProfile = false;
      },
      error: (err) => {
        this.snackBar.open(err.error?.message || 'Failed to update profile', 'Close', { duration: 4000, panelClass: 'snack-error' });
        this.savingProfile = false;
      }
    });
  }

  changePassword(): void {
    if (this.passwordForm.invalid) return;
    this.savingPassword = true;
    this.userService.changePassword(this.passwordForm.value).subscribe({
      next: () => {
        this.snackBar.open('Password changed successfully', 'Close', { duration: 3000, panelClass: 'snack-success' });
        this.passwordForm.reset();
        this.savingPassword = false;
      },
      error: (err) => {
        this.snackBar.open(err.error?.message || 'Failed to change password', 'Close', { duration: 4000, panelClass: 'snack-error' });
        this.savingPassword = false;
      }
    });
  }

  openChangePinDialog(): void {
    this.changePinForm.reset();
    if (this.accounts.length > 0) {
      this.changePinForm.patchValue({ accountNumber: this.accounts[0].accountNumber });
    }
    this.dialog.open(this.changePinDialog, { width: '400px' });
  }

  submitChangePin(dialogRef: any): void {
    if (this.changePinForm.invalid) return;
    this.savingPin = true;
    this.userService.changeTransactionPin(this.changePinForm.value).subscribe({
      next: () => {
        this.snackBar.open('Transaction PIN changed successfully', 'Close', { duration: 4000, panelClass: 'snack-success' });
        dialogRef.close();
        this.savingPin = false;
      },
      error: (err) => {
        this.snackBar.open(err.error?.message || 'Failed to change PIN', 'Close', { duration: 4000, panelClass: 'snack-error' });
        this.savingPin = false;
      }
    });
  }

  openForgotPinDialog(): void {
    this.forgotPinStep = 1;
    this.forgotPinForm.reset();
    this.resetPinForm.reset();
    if (this.profile) {
      this.forgotPinForm.patchValue({
        email: this.profile.email,
        phone: this.profile.phone
      });
    }
    if (this.accounts.length > 0) {
      this.forgotPinForm.patchValue({ accountNumber: this.accounts[0].accountNumber });
    }
    this.dialog.open(this.forgotPinDialog, { width: '400px', disableClose: true });
  }

  requestForgotPinToken(): void {
    if (this.forgotPinForm.invalid) return;
    this.requestingForgotPin = true;
    this.userService.forgotTransactionPin(this.forgotPinForm.value).subscribe({
      next: (msg) => {
        this.snackBar.open(msg || 'Reset token generated (check server output).', 'Close', { duration: 6000 });
        this.forgotPinStep = 2;
        this.requestingForgotPin = false;
      },
      error: (err) => {
        this.snackBar.open(err.error?.message || 'Failed to request PIN reset token', 'Close', { duration: 4000, panelClass: 'snack-error' });
        this.requestingForgotPin = false;
      }
    });
  }

  submitResetPin(dialogRef: any): void {
    if (this.resetPinForm.invalid) return;
    this.resettingPin = true;
    this.userService.resetTransactionPin(this.resetPinForm.value).subscribe({
      next: () => {
        this.snackBar.open('Transaction PIN reset successfully', 'Close', { duration: 4000, panelClass: 'snack-success' });
        dialogRef.close();
        this.resettingPin = false;
      },
      error: (err) => {
        this.snackBar.open(err.error?.message || 'Failed to reset PIN', 'Close', { duration: 4000, panelClass: 'snack-error' });
        this.resettingPin = false;
      }
    });
  }
}
