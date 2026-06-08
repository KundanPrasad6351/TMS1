import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, Validators, ReactiveFormsModule } from '@angular/forms';
import { Router, RouterLink, ActivatedRoute } from '@angular/router';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { AuthService } from '../../core/services/auth.service';
import { CommonModule } from '@angular/common';
import {
  passwordMatchValidator,
  passwordStrengthValidator,
  evaluatePasswordStrength,
  PasswordStrength
} from '../../shared/validators/password.validators';

@Component({
  selector: 'app-forgot-password',
  standalone: true,
  imports: [
    CommonModule, ReactiveFormsModule, RouterLink,
    MatFormFieldModule, MatInputModule, MatButtonModule,
    MatIconModule, MatSnackBarModule, MatProgressSpinnerModule
  ],
  templateUrl: './forgot-password.component.html',
  styleUrl: './forgot-password.component.scss'
})
export class ForgotPasswordComponent implements OnInit {
  identityForm: FormGroup;
  resetForm: FormGroup;
  
  step = 1; // 1 = Verify Identity, 2 = Reset Password
  loading = false;
  hidePassword = true;
  passwordStrength: PasswordStrength = { score: 0, label: '', color: '#8b95a5', width: '0%' };

  constructor(
    private fb: FormBuilder,
    private auth: AuthService,
    private router: Router,
    private snackBar: MatSnackBar,
    private route: ActivatedRoute
  ) {
    this.identityForm = this.fb.group({
      email: ['', [Validators.required, Validators.email]],
      phone: ['', [Validators.required, Validators.pattern(/^\+?[0-9\-\s]{7,15}$/)]]
    });

    this.resetForm = this.fb.group({
      token: ['', Validators.required],
      password: ['', [Validators.required, Validators.minLength(8), passwordStrengthValidator]],
      confirmPassword: ['', Validators.required]
    }, { validators: passwordMatchValidator });

    this.resetForm.get('password')?.valueChanges.subscribe(v => {
      this.passwordStrength = evaluatePasswordStrength(v || '');
    });
  }

  ngOnInit(): void {
    this.route.queryParams.subscribe(params => {
      if (params['token']) {
        this.step = 2;
        this.resetForm.patchValue({ token: params['token'] });
      }
    });
  }

  onSendToken(): void {
    if (this.identityForm.invalid) {
      this.identityForm.markAllAsTouched();
      return;
    }
    this.loading = true;
    const payload = this.identityForm.value;
    
    // Step 1: Verify Identity and Send Email
    this.auth.forgotPasswordSendEmail(payload).subscribe({
      next: (res) => {
        this.loading = false;
        this.snackBar.open(res.message || 'Verification token sent to your registered email (simulated in server log).', 'Close', { duration: 6000 });
        this.step = 2;
      },
      error: (err) => {
        this.loading = false;
        this.snackBar.open(err.error?.message || 'Verification failed. Please check your credentials.', 'Close', { duration: 4000 });
      }
    });
  }

  onResetPassword(): void {
    if (this.resetForm.invalid) {
      this.resetForm.markAllAsTouched();
      return;
    }
    this.loading = true;
    const payload = {
      token: this.resetForm.get('token')?.value,
      newPassword: this.resetForm.get('password')?.value
    };

    this.auth.forgotPasswordReset(payload).subscribe({
      next: () => {
        this.loading = false;
        this.snackBar.open('Password reset successful! Please login with your new password.', 'Close', { duration: 4000 });
        this.router.navigate(['/auth/login']);
      },
      error: (err) => {
        this.loading = false;
        this.snackBar.open(err.error?.message || 'Failed to reset password. Token may be invalid or expired.', 'Close', { duration: 4000 });
      }
    });
  }
}
