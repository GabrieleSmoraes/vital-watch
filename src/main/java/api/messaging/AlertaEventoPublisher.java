package api.messaging;

import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import api.config.RabbitConfig;
import api.dto.AlertaEventoDTO;
import api.model.Alerta;
import api.model.Idoso;
import api.model.Medicao;

// Producer: publica "alerta gerado" no RabbitMQ e volta na hora. Quem faz o
// trabalho é o AlertaEventoListener, depois.
@Component
public class AlertaEventoPublisher {

    private static final Logger log = LoggerFactory.getLogger(AlertaEventoPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public AlertaEventoPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publicarAlertaGerado(Alerta alerta) {
        Medicao medicao = alerta.getMedicao();
        Idoso idoso = medicao.getIdoso();
        AlertaEventoDTO evento = new AlertaEventoDTO(alerta.getId(), idoso.getId(), idoso.getNome(), alerta.getTipo(),
                medicao.getBatimentos(), alerta.getLimite(), medicao.getDataHoraMedicao(), Instant.now());

        // Só publica depois do commit: antes disso o consumer não acharia o alerta no banco.
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    enviar(evento);
                }
            });
        } else {
            enviar(evento);
        }
    }

    // RabbitMQ fora do ar não pode derrubar o POST /medicoes: a medição e o
    // alerta já estão gravados, só o aviso à família fica sem sair.
    private void enviar(AlertaEventoDTO evento) {
        try {
            rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.ALERTA_GERADO, evento);
            log.info("Evento publicado: {} (alerta {})", RabbitConfig.ALERTA_GERADO, evento.alertaId());
        } catch (AmqpException e) {
            log.warn("Não foi possível publicar {} (alerta {}): RabbitMQ indisponível ({})", RabbitConfig.ALERTA_GERADO,
                    evento.alertaId(), e.getClass().getSimpleName());
        }
    }
}
