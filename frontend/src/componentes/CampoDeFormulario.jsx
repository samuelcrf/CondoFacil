export default function CampoDeFormulario({
  rotulo,
  nome,
  tipo = "text",
  linhas = 4,
  valor,
  aoAlterar,
  erro,
  obrigatorio = false,
  tamanhoMinimo,
  tamanhoMaximo,
  dica,
  autoCompletar,
}) {
  const identificadorDoCampo = `campo-${nome}`;
  // A classe "is-invalid" do Bootstrap pinta a caixa de vermelho.
  const classeDaCaixa = erro ? "form-control is-invalid" : "form-control";

  return (
    <div className="mb-3">
      <label htmlFor={identificadorDoCampo} className="form-label">
        {rotulo}
        {obrigatorio && <span className="text-danger"> *</span>}
      </label>

      {tipo === "textarea" ? (
        <textarea
          id={identificadorDoCampo}
          name={nome}
          rows={linhas}
          className={classeDaCaixa}
          value={valor}
          onChange={aoAlterar}
          required={obrigatorio}
          minLength={tamanhoMinimo}
          maxLength={tamanhoMaximo}
          autoComplete={autoCompletar}
        />
      ) : (
        <input
          id={identificadorDoCampo}
          name={nome}
          type={tipo}
          className={classeDaCaixa}
          value={valor}
          onChange={aoAlterar}
          required={obrigatorio}
          minLength={tamanhoMinimo}
          maxLength={tamanhoMaximo}
          autoComplete={autoCompletar}
        />
      )}

      {dica && !erro && <div className="form-text">{dica}</div>}
      {erro && <div className="invalid-feedback">{erro}</div>}
    </div>
  );
}
