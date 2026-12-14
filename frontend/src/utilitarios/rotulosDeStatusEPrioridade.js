const rotulosPorStatus = {
  ABERTO: "Aberto",
  EM_ANDAMENTO: "Em andamento",
  CONCLUIDO: "Concluído",
  CANCELADO: "Cancelado",
};

const classesDoSeloPorStatus = {
  ABERTO: "text-bg-primary",
  EM_ANDAMENTO: "text-bg-warning",
  CONCLUIDO: "text-bg-success",
  CANCELADO: "text-bg-secondary",
};

const rotulosPorPrioridade = {
  BAIXA: "Baixa",
  MEDIA: "Média",
  ALTA: "Alta",
  URGENTE: "Urgente",
};

export function rotuloDoStatus(status) {
  return rotulosPorStatus[status] ?? status;
}

export function classeDoSeloDeStatus(status) {
  return classesDoSeloPorStatus[status] ?? "text-bg-secondary";
}

export function rotuloDaPrioridade(prioridade) {
  return rotulosPorPrioridade[prioridade] ?? prioridade;
}

export const prioridadesDeChamado = [
  { valor: "BAIXA", rotulo: rotulosPorPrioridade.BAIXA },
  { valor: "MEDIA", rotulo: rotulosPorPrioridade.MEDIA },
  { valor: "ALTA", rotulo: rotulosPorPrioridade.ALTA },
  { valor: "URGENTE", rotulo: rotulosPorPrioridade.URGENTE },
];
