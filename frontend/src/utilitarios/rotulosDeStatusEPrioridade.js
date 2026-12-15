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

const acoesPorStatusDeDestino = {
  EM_ANDAMENTO: { rotulo: "Iniciar atendimento", classe: "btn-warning" },
  CONCLUIDO: { rotulo: "Concluir chamado", classe: "btn-success" },
  CANCELADO: { rotulo: "Cancelar chamado", classe: "btn-outline-danger" },
};

export function rotuloDaAcaoDeStatus(statusAtual, statusDeDestino) {
  if (statusAtual === "CONCLUIDO" && statusDeDestino === "EM_ANDAMENTO") {
    return "Reabrir chamado";
  }
  return acoesPorStatusDeDestino[statusDeDestino]?.rotulo ?? statusDeDestino;
}

export function classeDoBotaoDeStatus(statusDeDestino) {
  return acoesPorStatusDeDestino[statusDeDestino]?.classe ?? "btn-secondary";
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
