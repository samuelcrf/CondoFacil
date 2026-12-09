package br.com.condofacil.erro;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import br.com.condofacil.usuario.EmailJaCadastradoExcecao;

@RestControllerAdvice
public class TratadorDeErros {


    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public RespostaDeErro tratarDadosInvalidos(MethodArgumentNotValidException excecao) {
        Map<String, String> erroDeCadaCampo = new LinkedHashMap<>();
        for (FieldError erroDeCampo : excecao.getBindingResult().getFieldErrors()) {
            // Se um campo tiver várias falhas, guardamos só a primeira.
            erroDeCadaCampo.putIfAbsent(erroDeCampo.getField(), erroDeCampo.getDefaultMessage());
        }
        return new RespostaDeErro("Existem campos inválidos.", erroDeCadaCampo);
    }


    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public RespostaDeErro tratarCorpoIlegivel(HttpMessageNotReadableException excecao) {
        return new RespostaDeErro("O formato dos dados enviados é inválido.", Map.of());
    }


    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public RespostaDeErro tratarParametroInvalido(MethodArgumentTypeMismatchException excecao) {
        return new RespostaDeErro(
                "O valor informado para \"" + excecao.getName() + "\" é inválido.",
                Map.of(excecao.getName(), "Valor inválido."));
    }


    @ExceptionHandler(EmailJaCadastradoExcecao.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public RespostaDeErro tratarEmailJaCadastrado(EmailJaCadastradoExcecao excecao) {
        return new RespostaDeErro(
                "Já existe um usuário cadastrado com este e-mail.",
                Map.of(excecao.getNomeDoCampo(), "Este e-mail já está em uso."));
    }


    @ExceptionHandler(DadosInvalidosExcecao.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public RespostaDeErro tratarDadosInvalidosDeNegocio(DadosInvalidosExcecao excecao) {
        return new RespostaDeErro(excecao.getMessage(), excecao.getErrosPorCampo());
    }


    @ExceptionHandler(RecursoNaoEncontradoExcecao.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public RespostaDeErro tratarRecursoNaoEncontrado(RecursoNaoEncontradoExcecao excecao) {
        return new RespostaDeErro(excecao.getMessage(), Map.of());
    }
}