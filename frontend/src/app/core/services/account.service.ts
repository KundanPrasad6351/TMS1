import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { map } from 'rxjs/operators';
import { environment } from '../../../environments/environment';
import { Account, ApiResponse, BalanceResponse, AccountApplication } from '../models';

@Injectable({ providedIn: 'root' })
export class AccountService {
  constructor(private http: HttpClient) {}

  applyForAccount(payload: any): Observable<AccountApplication> {
    return this.http.post<ApiResponse<AccountApplication>>(`${environment.apiUrl}/accounts/apply`, payload)
      .pipe(map(res => res.data));
  }

  getApplications(): Observable<AccountApplication[]> {
    return this.http.get<ApiResponse<AccountApplication[]>>(`${environment.apiUrl}/accounts/applications`)
      .pipe(map(res => res.data));
  }

  getAccount(accountNumber: string): Observable<Account> {
    return this.http.get<ApiResponse<Account>>(`${environment.apiUrl}/accounts/${accountNumber}`)
      .pipe(map(res => res.data));
  }

  getBalance(accountNumber: string): Observable<BalanceResponse> {
    return this.http.get<ApiResponse<BalanceResponse>>(`${environment.apiUrl}/accounts/balance/${accountNumber}`)
      .pipe(map(res => res.data));
  }

  getUserAccounts(userId: number): Observable<Account[]> {
    return this.http.get<ApiResponse<Account[]>>(`${environment.apiUrl}/accounts/user/${userId}`)
      .pipe(map(res => res.data));
  }

  deleteAccount(id: number): Observable<ApiResponse<void>> {
    return this.http.delete<ApiResponse<void>>(`${environment.apiUrl}/accounts/${id}`);
  }

  freezeAccount(id: number): Observable<ApiResponse<void>> {
    return this.http.put<ApiResponse<void>>(`${environment.apiUrl}/accounts/freeze/${id}`, {});
  }

  unfreezeAccount(id: number): Observable<ApiResponse<void>> {
    return this.http.put<ApiResponse<void>>(`${environment.apiUrl}/accounts/unfreeze/${id}`, {});
  }
}
