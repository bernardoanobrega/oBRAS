import { RouterProvider } from 'react-router-dom';
import { ConfirmacaoProvider } from '../shared/components/feedback/Confirmacao.jsx';
import AuthProvider from './providers/AuthProvider.jsx';
import { router } from './router.jsx';

export default function App() {
  return (
    <AuthProvider>
      <ConfirmacaoProvider>
        <RouterProvider router={router} />
      </ConfirmacaoProvider>
    </AuthProvider>
  );
}
