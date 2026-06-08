import { AccountType } from '../../core/models';

export interface AccountTypeMeta {
  label: string;
  icon: string;
  accent: string;
  gradient: string;
  description: string;
  rules: string[];
  canWithdraw: boolean;
  canTransfer: boolean;
  balanceLabel: string;
}

export const ACCOUNT_TYPE_META: Record<AccountType, AccountTypeMeta> = {
  SAVINGS: {
    label: 'Savings',
    icon: 'savings',
    accent: '#0d9f6e',
    gradient: 'linear-gradient(135deg, #0d9f6e 0%, #0a7a55 100%)',
    description: 'Earn interest with daily withdrawal limits',
    rules: ['Minimum balance applies', 'Daily withdrawal limits are enforced'],
    canWithdraw: true,
    canTransfer: true,
    balanceLabel: 'Available balance'
  },
  CURRENT: {
    label: 'Current',
    icon: 'account_balance',
    accent: '#2d5a9e',
    gradient: 'linear-gradient(135deg, #2d5a9e 0%, #1a3a6b 100%)',
    description: 'Standard current account for everyday business transactions',
    rules: ['Standard transaction limits', 'No minimum balance requirement'],
    canWithdraw: true,
    canTransfer: true,
    balanceLabel: 'Available balance'
  },
  BUSINESS: {
    label: 'Business',
    icon: 'business',
    accent: '#ef4444',
    gradient: 'linear-gradient(135deg, #ef4444 0%, #991b1b 100%)',
    description: 'High daily limits for corporate entities',
    rules: ['High daily transfer limits', 'Requires corporate registration documents'],
    canWithdraw: true,
    canTransfer: true,
    balanceLabel: 'Available balance'
  },
  SALARY: {
    label: 'Salary',
    icon: 'work',
    accent: '#a855f7',
    gradient: 'linear-gradient(135deg, #a855f7 0%, #6b21a8 100%)',
    description: 'Special zero-balance account for salaried professionals',
    rules: ['No minimum balance required', 'Comes with complimentary insurance'],
    canWithdraw: true,
    canTransfer: true,
    balanceLabel: 'Available balance'
  }
};

export function getAccountMeta(type: AccountType): AccountTypeMeta {
  return ACCOUNT_TYPE_META[type] ?? ACCOUNT_TYPE_META['SAVINGS'];
}

export function getTransactionIcon(type: string): string {
  switch (type) {
    case 'DEPOSIT': return 'arrow_downward';
    case 'WITHDRAWAL': return 'arrow_upward';
    case 'WITHDRAW': return 'arrow_upward';
    case 'TRANSFER': return 'swap_horiz';
    case 'SELF_TRANSFER': return 'sync_alt';
    default: return 'receipt_long';
  }
}

export function getStatusClass(status: string): string {
  switch (status) {
    case 'SUCCESS': return 'badge-success';
    case 'FAILED': return 'badge-error';
    case 'PENDING': return 'badge-warning';
    case 'REVERSED': return 'badge-info';
    default: return 'badge-default';
  }
}

export function formatAccountType(type: AccountType): string {
  return getAccountMeta(type).label;
}
