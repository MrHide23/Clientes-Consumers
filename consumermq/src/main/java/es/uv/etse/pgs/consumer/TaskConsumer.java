package es.uv.etse.pgs.consumer;

import com.rabbitmq.client.*;

import es.uv.etse.pgs.consumer.service.PdfProcessor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URI; // Importación nueva
import java.net.MalformedURLException; // Manejo de la nueva excepción
import java.net.URISyntaxException; // Manejo de la nueva excepción
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicLong;

public class TaskConsumer implements Runnable {
    private static final String RABBIT_HOST = "localhost";
    private static final String QUEUE_NAME = "pdf-processing-queue"; 
     private static final String QUEUE_RESPONSE = "rmq-response";
    private final AtomicLong servedTasksCounter;
    private String processedFilesDir;

    public TaskConsumer(AtomicLong servedTasksCounter, String processedFilesDir) {
        this.servedTasksCounter = servedTasksCounter;
        this.processedFilesDir = processedFilesDir;
    }

    @Override
    public void run() {
        ConnectionFactory factory = new ConnectionFactory();
        factory.setHost(RABBIT_HOST);
        try (Connection connection = factory.newConnection();
                Channel channel = connection.createChannel()) {
            channel.queueDeclare(QUEUE_NAME, true, false, false, null);
            System.out.println(" [*] Esperando mensajes. Para salir, presione CTRL+C");
            DeliverCallback deliverCallback = (consumerTag, delivery) -> {

                String message = new String(delivery.getBody(), StandardCharsets.UTF_8);
                System.out.println(" [x] Recibido: " + message);
                
                // 1. Procesar la tarea
                processTask(message);
                // 2. Incrementar el contador
                servedTasksCounter.incrementAndGet();
                // 3. Reconocimiento (ACK)
                channel.basicAck(delivery.getEnvelope().getDeliveryTag(), false);
            };
            channel.basicConsume(QUEUE_NAME, false, deliverCallback, consumerTag -> {
            });
            // Mantener el hilo del consumidor vivo (ya lo hace el run())
            synchronized (this) {
                while (!Thread.currentThread().isInterrupted()) {
                    wait();
                }
            }
        } catch (Exception e) {
            System.err.println("Error en el consumidor de RabbitMQ: " + e.getMessage());
        }
    }

    private void processTask(String jsonMessage) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            Task task = mapper.readValue(jsonMessage, Task.class);
            PdfProcessor processor = new PdfProcessor();
            // Descargar y parsear datos
            URL url;

            try {
                System.out.println(" [Worker] Procesando tarea: " + task.fileUrl());
                // 1. Convertir la String a URI (lanza URISyntaxException)
                URI uri = new URI(task.fileUrl());
                // 2. Convertir la URI a URL (lanza MalformedURLException)
                url = uri.toURL();
                
            
                String fileName = Paths.get(uri.getPath()).getFileName().toString();
                System.out.println("TEEEEST ---> "+fileName);
                String fileNameString = fileName.split("\\.")[0];
                String savePath = processedFilesDir;
                InputStream fileContent = url.openStream();
                
                try {
                    // El procesamiento real ocurre aquí, en un hilo separado
                    processor.process(fileContent, fileNameString, savePath);

                    ConnectionFactory factoryResponse = new ConnectionFactory();
                    factoryResponse.setHost(RABBIT_HOST);
                    try (Connection connectionResponse = factoryResponse.newConnection();
                        Channel channelResponse = connectionResponse.createChannel()) {
                        
                        String thumbnailUrl= "http://localhost:8081" + savePath+"/" + fileNameString+".jpg";

                        ObjectNode jsonMessageRes = mapper.createObjectNode(); 
                        jsonMessageRes.put("fileUrl", thumbnailUrl);
                        jsonMessageRes.put("sessionId", task.sessionId());
                        String jsonResponse = mapper.writeValueAsString(jsonMessageRes);

                        channelResponse.queueDeclare(QUEUE_RESPONSE, true, false, false, null);
                        channelResponse.basicPublish("", QUEUE_RESPONSE, null, jsonResponse.getBytes("UTF-8"));
                        System.out.println(" [Worker] Thumbnail enviado. URL: " + thumbnailUrl);
                    } catch (IOException | TimeoutException e) {
                        System.err.println("Error al conectar o publicar en RabbitMQ (response): " + e.getMessage());
                    }
                } catch (Exception e) {
                    // En una aplicación real, aquí deberías usar un logger (SLF4J, Log4j2, etc.)
                    System.err.println("Error procesando el archivo " + fileNameString + " en segundo plano.");
                    e.printStackTrace();
                } finally {
                    try {
                        fileContent.close();
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                }

            } catch (URISyntaxException | MalformedURLException e) {
                System.err.println(" [Worker] Error en la URL proporcionada: " + task.fileUrl());
                // Relanzamos como IOException para mantener la firma del método con un error de
                // I/O
                throw new IOException("La URL no es válida o tiene un formato incorrecto.", e);
            }

        } catch (Exception e) {
            System.err.println(" [Worker] Error al procesar la tarea: " + e.getMessage());
        }

    }

    // Clase interna (o Record en Java 16+) para mapear el JSON del mensaje
    public record Task(String fileUrl, String contentType, String sessionId, int jobNumber) {
    }
}
