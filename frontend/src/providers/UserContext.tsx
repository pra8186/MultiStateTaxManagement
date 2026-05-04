import { createContext, useMemo, type ReactNode } from 'react';
import { useParams } from 'react-router-dom';

export interface UserContextValue {
  userId: string | undefined;
}

// eslint-disable-next-line react-refresh/only-export-components -- the context object is consumed by the sibling useUserContext hook
export const UserContext = createContext<UserContextValue | undefined>(undefined);

interface UserProviderProps {
  children: ReactNode;
}

export function UserProvider({ children }: UserProviderProps) {
  const { userId } = useParams<{ userId: string }>();
  const value = useMemo<UserContextValue>(() => ({ userId }), [userId]);
  return <UserContext.Provider value={value}>{children}</UserContext.Provider>;
}
