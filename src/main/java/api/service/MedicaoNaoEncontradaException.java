package api.service;

// CAMADA: Service
// RESPONSABILIDADE: avisar que uma medição não existe. Herda de
//                   RecursoNaoEncontradoException, por isso vira 404.
// SITUAÇÃO: implementada.
public class MedicaoNaoEncontradaException extends RecursoNaoEncontradoException {

    public MedicaoNaoEncontradaException(Long id) {
        super("Medição não encontrada: " + id);
    }
}
