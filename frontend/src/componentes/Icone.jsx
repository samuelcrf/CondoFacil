const desenhosDosIcones = {
  predio: (
    <>
      <rect x="4" y="3" width="16" height="18" rx="2" />
      <path d="M9 7h2M13 7h2M9 11h2M13 11h2M10 21v-4h4v4" />
    </>
  ),

  chamados: (
    <>
      <rect x="6" y="4" width="12" height="17" rx="2" />
      <path d="M9 4h6v2H9zM9 11h6M9 15h4" />
    </>
  ),

  usuarios: (
    <>
      <circle cx="9" cy="8" r="3" />
      <path d="M3 20c0-3.3 2.7-6 6-6s6 2.7 6 6" />
      <circle cx="17" cy="9" r="2.5" />
      <path d="M17 14c2.5 0 4.5 2 4.5 4.5" />
    </>
  ),

  mais: (
    <>
      <circle cx="12" cy="12" r="9" />
      <path d="M12 8v8M8 12h8" />
    </>
  ),

  relogio: (
    <>
      <circle cx="12" cy="12" r="9" />
      <path d="M12 7v5l3 2" />
    </>
  ),

  check: (
    <>
      <circle cx="12" cy="12" r="9" />
      <path d="M8 12.5l2.7 2.7L16 9.5" />
    </>
  ),

  alerta: (
    <>
      <circle cx="12" cy="12" r="9" />
      <path d="M12 7v6M12 16.5v.5" />
    </>
  ),

  caixa: (
    <>
      <path d="M3 13h5l1.5 3h5l1.5-3h5" />
      <path d="M5 5h14l2 8v6H3v-6z" />
    </>
  ),
};

export default function Icone({ nome }) {
  return (
    <svg
      className="icone"
      viewBox="0 0 24 24"
      aria-hidden="true"
      focusable="false"
    >
      {desenhosDosIcones[nome]}
    </svg>
  );
}
