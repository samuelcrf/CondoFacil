import { Route, Routes } from "react-router-dom";

import LayoutBase from "./componentes/LayoutBase.jsx";
import RotaProtegida from "./componentes/RotaProtegida.jsx";
import PaginaDeLogin from "./paginas/PaginaDeLogin.jsx";
import PaginaDeAberturaDeChamado from "./paginas/PaginaDeAberturaDeChamado.jsx";
import PaginaDeAcessoNegado from "./paginas/PaginaDeAcessoNegado.jsx";
import PaginaDeCadastroDeCondominio from "./paginas/PaginaDeCadastroDeCondominio.jsx";
import PaginaDeCadastroDeUsuario from "./paginas/PaginaDeCadastroDeUsuario.jsx";
import PaginaDeChamadosDoCondominio from "./paginas/PaginaDeChamadosDoCondominio.jsx";
import PaginaDeDetalheDoChamado from "./paginas/PaginaDeDetalheDoChamado.jsx";
import PaginaDeMeusChamados from "./paginas/PaginaDeMeusChamados.jsx";
import PaginaDeUsuariosDoCondominio from "./paginas/PaginaDeUsuariosDoCondominio.jsx";
import PaginaInicial from "./paginas/PaginaInicial.jsx";
import PaginaNaoEncontrada from "./paginas/PaginaNaoEncontrada.jsx";

export default function App() {
  return (
    <Routes>
      <Route element={<LayoutBase />}>
        <Route path="/" element={<PaginaInicial />} />

        <Route path="/cadastro" element={<PaginaDeCadastroDeCondominio />} />

        <Route path="/login" element={<PaginaDeLogin />} />

        <Route path="/acesso-negado" element={<PaginaDeAcessoNegado />} />

        <Route element={<RotaProtegida perfisPermitidos={["SINDICO"]} />}>
          <Route path="/usuarios" element={<PaginaDeUsuariosDoCondominio />} />
          <Route
            path="/usuarios/novo"
            element={<PaginaDeCadastroDeUsuario />}
          />
          <Route
            path="/chamados-do-condominio"
            element={<PaginaDeChamadosDoCondominio />}
          />
        </Route>

        <Route
          element={
            <RotaProtegida perfisPermitidos={["MORADOR", "PRESTADOR"]} />
          }
        >
          <Route path="/chamados" element={<PaginaDeMeusChamados />} />
        </Route>

        <Route element={<RotaProtegida perfisPermitidos={["MORADOR"]} />}>
          <Route
            path="/chamados/novo"
            element={<PaginaDeAberturaDeChamado />}
          />
        </Route>

        <Route
          element={
            <RotaProtegida
              perfisPermitidos={["MORADOR", "SINDICO", "PRESTADOR"]}
            />
          }
        >
          <Route
            path="/chamados/:idDoChamado"
            element={<PaginaDeDetalheDoChamado />}
          />
        </Route>

        <Route path="*" element={<PaginaNaoEncontrada />} />
      </Route>
    </Routes>
  );
}
