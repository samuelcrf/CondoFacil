package br.com.condofacil.chamado;

import java.util.List;
import java.util.Map;

import br.com.condofacil.usuario.PerfilDeUsuario;

public final class RegrasDeTransicaoDeStatus {

    private static final Map<StatusDoChamado, List<StatusDoChamado>> TRANSICOES_DO_SINDICO = Map.of(
            StatusDoChamado.ABERTO, List.of(StatusDoChamado.EM_ANDAMENTO, StatusDoChamado.CANCELADO),
            StatusDoChamado.EM_ANDAMENTO, List.of(StatusDoChamado.CONCLUIDO, StatusDoChamado.CANCELADO),
            StatusDoChamado.CONCLUIDO, List.of(StatusDoChamado.EM_ANDAMENTO));

    private static final Map<StatusDoChamado, List<StatusDoChamado>> TRANSICOES_DO_PRESTADOR = Map.of(
            StatusDoChamado.ABERTO, List.of(StatusDoChamado.EM_ANDAMENTO),
            StatusDoChamado.EM_ANDAMENTO, List.of(StatusDoChamado.CONCLUIDO));

    private static final Map<StatusDoChamado, List<StatusDoChamado>> TRANSICOES_DO_MORADOR = Map.of(
            StatusDoChamado.ABERTO, List.of(StatusDoChamado.CANCELADO));

    private static final Map<PerfilDeUsuario, Map<StatusDoChamado, List<StatusDoChamado>>> TRANSICOES_POR_PERFIL = Map.of(
            PerfilDeUsuario.SINDICO, TRANSICOES_DO_SINDICO,
            PerfilDeUsuario.PRESTADOR, TRANSICOES_DO_PRESTADOR,
            PerfilDeUsuario.MORADOR, TRANSICOES_DO_MORADOR);

    
    private RegrasDeTransicaoDeStatus() {
    }


    public static List<StatusDoChamado> statusPermitidos(PerfilDeUsuario perfil, StatusDoChamado statusAtual) {
        return TRANSICOES_POR_PERFIL.get(perfil).getOrDefault(statusAtual, List.of());
    }

  
    public static boolean perfilPodeMudar(PerfilDeUsuario perfil, StatusDoChamado statusAtual, StatusDoChamado novoStatus) {
        return statusPermitidos(perfil, statusAtual).contains(novoStatus);
    }

    public static boolean algumPerfilPodeMudar(StatusDoChamado statusAtual, StatusDoChamado novoStatus) {
        return TRANSICOES_POR_PERFIL.keySet().stream()
                .anyMatch(perfil -> perfilPodeMudar(perfil, statusAtual, novoStatus));
    }

    public static String rotuloDoStatus(StatusDoChamado status) {
        return switch (status) {
            case ABERTO -> "Aberto";
            case EM_ANDAMENTO -> "Em andamento";
            case CONCLUIDO -> "Concluído";
            case CANCELADO -> "Cancelado";
        };
    }
}
