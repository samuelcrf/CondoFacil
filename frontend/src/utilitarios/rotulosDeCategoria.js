export const categoriasDeChamado = [
  { valor: "HIDRAULICA", rotulo: "Hidráulica" },
  { valor: "ELETRICA", rotulo: "Elétrica" },
  { valor: "ELEVADOR", rotulo: "Elevador" },
  { valor: "ESTRUTURA", rotulo: "Estrutura e pintura" },
  { valor: "LIMPEZA", rotulo: "Limpeza" },
  { valor: "SEGURANCA", rotulo: "Segurança" },
  { valor: "OUTROS", rotulo: "Outros" },
];

//Converte a categoria enviada pela API
export function rotuloDaCategoria(categoria) {
  const categoriaEncontrada = categoriasDeChamado.find(
    (item) => item.valor === categoria,
  );
  return categoriaEncontrada ? categoriaEncontrada.rotulo : categoria;
}
