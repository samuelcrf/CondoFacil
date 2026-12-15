const anoAtual = new Date().getFullYear();

export default function RodapeDoSistema() {
  return (
    <footer className="rodape-do-sistema py-3">
      <div className="container text-center text-muted small">
        CondoFácil © {anoAtual}
      </div>
    </footer>
  );
}
