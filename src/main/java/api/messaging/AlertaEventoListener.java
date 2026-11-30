package api.messaging;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import api.config.RabbitConfig;
import api.dto.AlertaEventoDTO;
import api.service.AvisoFamiliaService;

// Consumer: roda numa thread do RabbitMQ, separado da requisição que gerou o alerta.
@Component
public class AlertaEventoListener {

    private final AvisoFamiliaService service;

    public AlertaEventoListener(AvisoFamiliaService service) {
        this.service = service;
    }

    @RabbitListener(queues = RabbitConfig.FILA_AVISOS_FAMILIA)
    public void receber(AlertaEventoDTO evento) {
        service.avisar(evento);
    }
}
