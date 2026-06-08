import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { map } from 'rxjs/operators';
import { environment } from '../../../environments/environment';
import { ApiResponse, UserProfileResponse } from '../models';

@Injectable({ providedIn: 'root' })
export class UserService {
  constructor(private http: HttpClient) {}

  getUserProfile(userId?: number): Observable<UserProfileResponse> {
    const url = userId ? `${environment.apiUrl}/users/profile/${userId}` : `${environment.apiUrl}/users/profile`;
    return this.http.get<ApiResponse<UserProfileResponse>>(url)
      .pipe(map(res => res.data));
  }

  updateUserProfile(payload: any): Observable<UserProfileResponse> {
    return this.http.put<ApiResponse<UserProfileResponse>>(`${environment.apiUrl}/users/profile`, payload)
      .pipe(map(res => res.data));
  }

  adminUpdateUserProfile(userId: number, payload: any): Observable<UserProfileResponse> {
    return this.http.put<ApiResponse<UserProfileResponse>>(`${environment.apiUrl}/users/profile/admin/${userId}`, payload)
      .pipe(map(res => res.data));
  }

  changePassword(payload: { currentPassword: string; newPassword: string }): Observable<void> {
    return this.http.put<ApiResponse<void>>(`${environment.apiUrl}/users/change-password`, payload)
      .pipe(map(res => res.data));
  }

  changeTransactionPin(payload: { accountNumber: string; oldPin: string; newPin: string; confirmPin: string }): Observable<void> {
    return this.http.put<ApiResponse<void>>(`${environment.apiUrl}/users/change-transaction-pin`, payload)
      .pipe(map(res => res.data));
  }

  forgotTransactionPin(payload: { email: string; phone: string; accountNumber: string }): Observable<string> {
    return this.http.post<ApiResponse<string>>(`${environment.apiUrl}/users/forgot-transaction-pin`, payload)
      .pipe(map(res => res.message || ''));
  }

  resetTransactionPin(payload: { token: string; newPin: string; confirmPin: string }): Observable<void> {
    return this.http.post<ApiResponse<void>>(`${environment.apiUrl}/users/reset-transaction-pin`, payload)
      .pipe(map(res => res.data));
  }
}
