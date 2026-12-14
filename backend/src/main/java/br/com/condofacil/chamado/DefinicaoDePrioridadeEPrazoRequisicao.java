package br.com.condofacil.chamado;

import java.time.LocalDate;

import jakarta.validation.constraints.NotNull;

public record DefinicaoDePrioridadeEPrazoRequisicao(
		@NotNull(message = "Escolha a prioridade.") PrioridadeDoChamado prioridade,

		LocalDate prazo) {
}