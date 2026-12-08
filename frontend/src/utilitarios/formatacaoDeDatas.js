export function formatarDataEHora(instanteEmTexto) {
  if (!instanteEmTexto) {
    return "-";
  }
  return new Date(instanteEmTexto).toLocaleString("pt-BR", {
    dateStyle: "short",
    timeStyle: "short",
  });
}

export function formatarData(dataEmTexto) {
  if (!dataEmTexto) {
    return "-";
  }
  const [ano, mes, dia] = dataEmTexto.split("-");
  return `${dia}/${mes}/${ano}`;
}
