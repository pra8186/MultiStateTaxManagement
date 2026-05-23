import { RouterProvider } from 'react-router-dom';
import { Toaster } from 'react-hot-toast';
import { GoogleOAuthProvider } from '@react-oauth/google';
import { QueryProvider } from './providers/QueryProvider';
import { router } from './routes';

const googleClientId = import.meta.env.VITE_GOOGLE_CLIENT_ID as string;

export function App() {
  return (
    <GoogleOAuthProvider clientId={googleClientId}>
      <QueryProvider>
        <RouterProvider router={router} />
        <Toaster
          position="top-right"
          gutter={12}
          containerClassName="app-toast-container"
          toastOptions={{
            className: '',
            duration: 5000,
          }}
        />
      </QueryProvider>
    </GoogleOAuthProvider>
  );
}
