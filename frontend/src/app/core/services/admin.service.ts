import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { map } from 'rxjs/operators';
import { environment } from '../../../environments/environment';
import { ApiResponse, User, Transaction, AccountApplication } from '../models';

@Injectable({ providedIn: 'root' })
export class AdminService {
  constructor(private http: HttpClient) {}

  getAllUsers(): Observable<User[]> {
    return this.http.get<ApiResponse<User[]>>(`${environment.apiUrl}/admin/users`)
      .pipe(map(res => res.data));
  }

  getAllTransactions(): Observable<Transaction[]> {
    return this.http.get<ApiResponse<Transaction[]>>(`${environment.apiUrl}/admin/transactions`)
      .pipe(map(res => res.data));
  }

  getAllApplications(): Observable<AccountApplication[]> {
    return this.http.get<ApiResponse<AccountApplication[]>>(`${environment.apiUrl}/admin/applications`)
      .pipe(map(res => res.data));
  }

  approveApplication(id: number): Observable<AccountApplication> {
    return this.http.post<ApiResponse<AccountApplication>>(`${environment.apiUrl}/admin/applications/${id}/approve`, {})
      .pipe(map(res => res.data));
  }

  rejectApplication(id: number, remarks: string): Observable<AccountApplication> {
    return this.http.post<ApiResponse<AccountApplication>>(`${environment.apiUrl}/admin/applications/${id}/reject`, { remarks })
      .pipe(map(res => res.data));
  }

  getDashboardStats(): Observable<any> {
    return this.http.get<ApiResponse<any>>(`${environment.apiUrl}/admin/stats`)
      .pipe(map(res => res.data));
  }

  getUserByAccountNumber(accountNumber: string): Observable<User> {
    return this.http.get<ApiResponse<User>>(`${environment.apiUrl}/admin/users/search`, { params: { accountNumber } })
      .pipe(map(res => res.data));
  }

  logAccess(accountNumber?: string, username?: string): Observable<any> {
    const payload: any = {};
    if (accountNumber) payload.accountNumber = accountNumber;
    if (username) payload.username = username;
    return this.http.post<ApiResponse<any>>(`${environment.apiUrl}/admin/log-access`, payload)
      .pipe(map(res => res.data));
  }
}
