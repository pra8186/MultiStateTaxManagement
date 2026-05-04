import { useContext } from 'react';
import { UserContext, type UserContextValue } from '@/providers/UserContext';

export function useUserContext(): UserContextValue {
  const ctx = useContext(UserContext);
  if (!ctx) {
    throw new Error('useUserContext must be used within a UserProvider');
  }
  return ctx;
}
