package br.com.condofacil.chamado;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AberturaDeChamadoRequisicao(
        @NotNull(message = "Escolha a categoria.")
        CategoriaDoChamado categoria,

        @NotBlank(message = "Informe o título.")
        @Size(max = 150, message = "O título pode ter no máximo 150 caracteres.")
        String titulo,

        @NotBlank(message = "Descreva o problema.")
        @Size(max = 2000, message = "A descrição pode ter no máximo 2000 caracteres.")
        String descricao,

        @NotBlank(message = "Informe o local do problema.")
        @Size(max = 150, message = "O local pode ter no máximo 150 caracteres.")
        String localDoProblema
) {
}