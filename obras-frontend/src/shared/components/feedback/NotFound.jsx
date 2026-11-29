import { Link } from 'react-router-dom';

export default function NotFound() {
  return (
    <div className="mx-auto mt-16 max-w-md text-center">
      <Link to="/" className="mt-3 inline-block text-sm text-brand-claro hover:underline">Voltar ao início</Link>
    </div>
  );
}
