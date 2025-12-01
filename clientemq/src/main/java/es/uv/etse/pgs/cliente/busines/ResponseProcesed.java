package es.uv.etse.pgs.cliente.busines;

import java.nio.charset.StandardCharsets;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;
import com.rabbitmq.client.DeliverCallback;

public class ResponseProcesed implements Runnable {

    private static final String RABBIT_HOST = "localhost";
    private static final String QUEUE_RESPONSE = "rmq-response";

    private final FactoryThumbSessiones thumFactory;
    private Channel channel;
    private Connection connection;

    public ResponseProcesed(FactoryThumbSessiones thumFactory) {
        this.thumFactory = thumFactory;
    }

    @Override
    public void run() {

        ConnectionFactory factory = new ConnectionFactory();
        factory.setHost(RABBIT_HOST);
        try (Connection connection = factory.newConnection();
                Channel channel = connection.createChannel()) {
            this.connection = factory.newConnection();
            this.channel = connection.createChannel();

            channel.queueDeclare(QUEUE_RESPONSE, true, false, false, null);

            DeliverCallback deliverCallback = (consumerTag, delivery) -> {
                System.out.println("[C] Recibido Thumbnails en Cliente");
                ObjectMapper mapper = new ObjectMapper();
                String message = new String(delivery.getBody(), StandardCharsets.UTF_8);
                Thumbs task = mapper.readValue(message, Thumbs.class);
                thumFactory.addThumbsSession(task.sessionId(), task.fileUrl());
                channel.basicAck(delivery.getEnvelope().getDeliveryTag(), false);
            };

            channel.basicConsume(QUEUE_RESPONSE, false, deliverCallback, consumerTag -> {
                System.out.println("Consumidor Cliente cancelado: " + consumerTag);
            });

            synchronized (this) {
                while (!Thread.currentThread().isInterrupted()) {
                    wait();
                }
            }

            // drawInit(response, request, thumFactory);

        } catch (Exception e) {
            System.err.println("Error en el consumidor de RabbitMQ: " + e.getMessage());
        }

    }

    public void cleanup() {
        try {
            if (channel != null && channel.isOpen()) {
                channel.close();
            }
            if (connection != null && connection.isOpen()) {
                connection.close();
            }
            System.out.println("✅ Consumidor RabbitMQ detenido");
        } catch (Exception e) {
            System.err.println("Error limpiando recursos RabbitMQ: " + e.getMessage());
        }
    }

    public record Thumbs(String fileUrl, String sessionId) {
    }

}
