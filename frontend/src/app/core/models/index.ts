export interface ApiResponse<T> {
  success: boolean;
  message?: string;
  data: T;
}

export interface User {
  id: number;
  username: string;
  fullName: string;
  email: string;
  phone: string;
  role: 'USER' | 'ADMIN';
  enabled: boolean;
  dateOfBirth?: string;
  gender?: string;
  address?: string;
  aadhaarNumber?: string;
  panNumber?: string;
  createdAt: string;
}

export interface AuthResponse {
  token: string;
  tokenType: string;
  expiresIn: number;
  user: User;
}

export interface Account {
  id: number;
  accountNumber: string;
  accountType: AccountType;
  balance: number;
  status: 'ACTIVE' | 'FROZEN' | 'CLOSED';
  userId: number;
  createdAt: string;
}

export type AccountType = 'SAVINGS' | 'CURRENT' | 'BUSINESS' | 'SALARY';

export interface Transaction {
  id: number;
  referenceNumber: string;
  senderAccount?: string;
  receiverAccount?: string;
  transactionType: 'TRANSFER' | 'SELF_TRANSFER' | 'DEPOSIT' | 'WITHDRAWAL';
  amount: number;
  transactionStatus: 'SUCCESS' | 'FAILED' | 'PENDING';
  description?: string;
  createdAt: string;
}

export interface Beneficiary {
  id: number;
  nickname: string;
  beneficiaryAccountNumber: string;
  bankName: string;
  ifscCode: string;
}

export interface BalanceResponse {
  accountNumber: string;
  balance: number;
  currency: string;
  asOf: string;
}

export interface UserProfileResponse {
  id: number;
  username: string;
  fullName: string;
  email: string;
  phone: string;
  role: 'USER' | 'ADMIN';
  enabled: boolean;
  dateOfBirth?: string;
  gender?: string;
  address?: string;
  aadhaarNumber?: string;
  panNumber?: string;
  createdAt: string;
  totalAccounts: number;
  totalBalance: number;
}

export interface AccountApplication {
  id: number;
  userId: number;
  username: string;
  fullName: string;
  address: string;
  aadhaarNumber: string;
  panNumber: string;
  email: string;
  phone: string;
  dateOfBirth: string;
  gender: string;
  accountType: AccountType;
  status: 'PENDING' | 'APPROVED' | 'REJECTED';
  reviewedBy?: number;
  reviewedAt?: string;
  remarks?: string;
  createdAt: string;
}
