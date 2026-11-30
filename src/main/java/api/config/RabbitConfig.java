package api.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Carta bônus: a exchange, a fila e a ligação entre elas. A API cria tudo no
// RabbitMQ sozinha quando conecta.
//
//   AlertaEventoPublisher --"alerta.gerado"--> vitalwatch.eventos --> vitalwatch.avisos-familia --> AlertaEventoListener
@Configuration
public class RabbitConfig {

    public static final String EXCHANGE = "vitalwatch.eventos";
    public static final String FILA_AVISOS_FAMILIA = "vitalwatch.avisos-familia";
    public static final String ALERTA_GERADO = "alerta.gerado";

    @Bean
    public TopicExchange eventosExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    public Queue avisosFamiliaQueue() {
        return QueueBuilder.durable(FILA_AVISOS_FAMILIA).build();
    }

    @Bean
    public Binding avisosFamiliaBinding(Queue avisosFamiliaQueue, TopicExchange eventosExchange) {
        return BindingBuilder.bind(avisosFamiliaQueue).to(eventosExchange).with(ALERTA_GERADO);
    }

    // As mensagens viajam em JSON.
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
