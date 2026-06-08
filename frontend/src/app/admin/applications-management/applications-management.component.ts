import { Component, OnInit, TemplateRef, ViewChild } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, Validators, ReactiveFormsModule } from '@angular/forms';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatDialog, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { AdminService } from '../../core/services/admin.service';
import { AccountApplication } from '../../core/models';
import { PageHeaderComponent } from '../../shared/components/page-header/page-header.component';

@Component({
  selector: 'app-applications-management',
  standalone: true,
  imports: [
    CommonModule, ReactiveFormsModule,
    MatFormFieldModule, MatInputModule, MatButtonModule,
    MatIconModule, MatSnackBarModule, MatProgressSpinnerModule, MatDialogModule,
    PageHeaderComponent
  ],
  templateUrl: './applications-management.component.html',
  styleUrl: './applications-management.component.scss'
})
export class ApplicationsManagementComponent implements OnInit {
  applications: AccountApplication[] = [];
  loading = true;
  actioningId: number | null = null;
  rejectForm: FormGroup;
  selectedApp: AccountApplication | null = null;
  pendingOnly = false;
  private rejectDialogRef?: MatDialogRef<any>;

  @ViewChild('rejectDialog') rejectDialog!: TemplateRef<any>;

  constructor(
    private adminService: AdminService,
    private fb: FormBuilder,
    private snackBar: MatSnackBar,
    private dialog: MatDialog
  ) {
    this.rejectForm = this.fb.group({
      remarks: ['', [Validators.required, Validators.maxLength(255)]]
    });
  }

  ngOnInit(): void {
    this.loadApplications();
  }

  loadApplications(): void {
    this.loading = true;
    this.adminService.getAllApplications().subscribe({
      next: (apps) => {
        this.applications = this.sortApplications(apps);
        this.loading = false;
      },
      error: () => {
        this.snackBar.open('Failed to load applications', 'Close', { duration: 4000 });
        this.loading = false;
      }
    });
  }

  approve(app: AccountApplication): void {
    this.actioningId = app.id;
    this.adminService.approveApplication(app.id).subscribe({
      next: (updatedApp) => {
        this.updateApplication(updatedApp || { ...app, status: 'APPROVED', remarks: 'Approved' });
        this.snackBar.open(`Application for ${app.fullName} approved successfully.`, 'Close', { duration: 4000, panelClass: 'snack-success' });
        this.actioningId = null;
      },
      error: (err) => {
        this.snackBar.open(err.error?.message || 'Failed to approve application', 'Close', { duration: 4000 });
        this.actioningId = null;
      }
    });
  }

  openRejectDialog(app: AccountApplication): void {
    this.selectedApp = app;
    this.rejectForm.reset();
    this.rejectDialogRef = this.dialog.open(this.rejectDialog, {
      width: '450px'
    });

    this.rejectDialogRef.afterClosed().subscribe(() => {
      this.rejectDialogRef = undefined;
      if (this.actioningId !== app.id) {
        this.selectedApp = null;
      }
    });
  }

  submitRejection(): void {
    if (this.rejectForm.invalid || !this.selectedApp) return;
    const app = this.selectedApp;
    this.actioningId = app.id;
    const remarks = this.rejectForm.value.remarks;
    
    this.adminService.rejectApplication(app.id, remarks).subscribe({
      next: (updatedApp) => {
        this.updateApplication(updatedApp || { ...app, status: 'REJECTED', remarks });
        this.snackBar.open(`Application for ${app.fullName} rejected.`, 'Close', { duration: 4000, panelClass: 'snack-success' });
        this.rejectDialogRef?.close();
        this.actioningId = null;
        this.selectedApp = null;
      },
      error: (err) => {
        this.snackBar.open(err.error?.message || 'Failed to reject application', 'Close', { duration: 4000 });
        this.actioningId = null;
      }
    });
  }

  closeRejectDialog(): void {
    this.rejectDialogRef?.close();
  }

  get visibleApplications(): AccountApplication[] {
    return this.pendingOnly
      ? this.applications.filter(app => app.status === 'PENDING')
      : this.applications;
  }

  trackByApplicationId(_: number, app: AccountApplication): number {
    return app.id;
  }

  private updateApplication(updatedApp: AccountApplication): void {
    this.applications = this.sortApplications(
      this.applications.map(app => app.id === updatedApp.id ? { ...app, ...updatedApp } : app)
    );
  }

  private sortApplications(apps: AccountApplication[]): AccountApplication[] {
    return [...apps].sort((a, b) => {
      if (a.status === 'PENDING' && b.status !== 'PENDING') return -1;
      if (a.status !== 'PENDING' && b.status === 'PENDING') return 1;
      return new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime();
    });
  }
}
