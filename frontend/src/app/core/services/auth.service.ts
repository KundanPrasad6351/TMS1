import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { BehaviorSubject, Observable, tap } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ApiResponse, AuthResponse, User } from '../models';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly TOKEN_KEY = 'aegis_token';
  private readonly USER_KEY = 'aegis_user';
  private readonly EXPIRES_KEY = 'aegis_token_expires';

  private currentUserSubject = new BehaviorSubject<User | null>(this.getStoredUser());
  readonly currentUser$ = this.currentUserSubject.asObservable();

  private accessedUserSubject = new BehaviorSubject<User | null>(this.getStoredAccessedUser());
  readonly accessedUser$ = this.accessedUserSubject.asObservable();

  constructor(private http: HttpClient) {}

  register(payload: any): Observable<ApiResponse<AuthResponse>> {
    return this.http
      .post<ApiResponse<AuthResponse>>(`${environment.apiUrl}/auth/register`, payload)
      .pipe(tap(res => this.handleAuth(res.data)));
  }

  login(payload: { username: string; password: string }): Observable<ApiResponse<AuthResponse>> {
    return this.http
      .post<ApiResponse<AuthResponse>>(`${environment.apiUrl}/auth/login`, payload)
      .pipe(tap(res => this.handleAuth(res.data)));
  }

  forgotPasswordVerify(payload: { email: string; phone: string }): Observable<ApiResponse<boolean>> {
    return this.http.post<ApiResponse<boolean>>(`${environment.apiUrl}/auth/forgot-password/verify`, payload);
  }

  forgotPasswordSendEmail(payload: { email: string; phone: string }): Observable<ApiResponse<string>> {
    return this.http.post<ApiResponse<string>>(`${environment.apiUrl}/auth/forgot-password/send-email`, payload);
  }

  forgotPasswordReset(payload: any): Observable<ApiResponse<void>> {
    return this.http.post<ApiResponse<void>>(`${environment.apiUrl}/auth/forgot-password/reset`, payload);
  }

  logout(): void {
    localStorage.removeItem(this.TOKEN_KEY);
    localStorage.removeItem(this.USER_KEY);
    localStorage.removeItem(this.EXPIRES_KEY);
    localStorage.removeItem('aegis_accessed_user');
    this.currentUserSubject.next(null);
    this.accessedUserSubject.next(null);
  }

  getToken(): string | null {
    if (this.isTokenExpired()) {
      this.logout();
      return null;
    }
    return localStorage.getItem(this.TOKEN_KEY);
  }

  isAuthenticated(): boolean {
    return !!localStorage.getItem(this.TOKEN_KEY) && !this.isTokenExpired();
  }

  getCurrentUser(): User | null {
    return this.currentUserSubject.value;
  }

  accessUser(user: User): void {
    localStorage.setItem('aegis_accessed_user', JSON.stringify(user));
    this.accessedUserSubject.next(user);
  }

  exitAccess(): void {
    localStorage.removeItem('aegis_accessed_user');
    this.accessedUserSubject.next(null);
  }

  getAccessedUser(): User | null {
    return this.accessedUserSubject.value;
  }

  getEffectiveUser(): User | null {
    const accessed = this.getAccessedUser();
    if (this.getCurrentUser()?.role === 'ADMIN' && accessed) {
      return accessed;
    }
    return this.getCurrentUser();
  }

  isAccessedMode(): boolean {
    return this.getCurrentUser()?.role === 'ADMIN' && !!this.getAccessedUser();
  }

  private handleAuth(data: AuthResponse): void {
    localStorage.setItem(this.TOKEN_KEY, data.token);
    localStorage.setItem(this.USER_KEY, JSON.stringify(data.user));
    localStorage.setItem(this.EXPIRES_KEY, String(Date.now() + data.expiresIn));
    this.currentUserSubject.next(data.user);
  }

  private isTokenExpired(): boolean {
    const expires = localStorage.getItem(this.EXPIRES_KEY);
    if (!expires) return false;
    return Date.now() > Number(expires);
  }

  private getStoredUser(): User | null {
    if (this.isTokenExpired()) {
      this.logout();
      return null;
    }
    const raw = localStorage.getItem(this.USER_KEY);
    return raw ? JSON.parse(raw) : null;
  }

  private getStoredAccessedUser(): User | null {
    const raw = localStorage.getItem('aegis_accessed_user');
    return raw ? JSON.parse(raw) : null;
  }
}
