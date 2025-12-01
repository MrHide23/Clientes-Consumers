package es.uv.etse.pgs.cliente;

import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;
import jakarta.servlet.http.HttpSession;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.UUID;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.ArrayList;
import java.util.Arrays;

// Configura el servlet para manejar la subida de archivos (multipart/form-data)
@MultipartConfig(
    fileSizeThreshold = 1024 * 1024 * 1, // 1 MB
    maxFileSize = 1024 * 1024 * 10,      // 10 MB (Máximo por archivo)
    maxRequestSize = 1024 * 1024 * 50    // 50 MB (Máximo total de la petición)
)
@WebServlet("/upload")
public class TareaServlet extends HttpServlet {

    private static final String RABBIT_HOST = "localhost";
    private static final String QUEUE_NAME_JPG = "jpg-processing-queue"; 
    private static final String QUEUE_NAME_PDF = "pdf-processing-queue"; 
    private static final String EXCHANGE_NAME = "topicMQ";
    private static final ArrayList<String> ALLOWED_TYPEFILES = new ArrayList<>(Arrays.asList("image/jpeg","application/pdf"));
   
    
    private final AtomicInteger jobs;
    private static final String UPLOAD_SUBDIRECTORY = "uploads"; 

    public TareaServlet() {
        jobs = new AtomicInteger(0);

    }


    /**
     * Maneja las peticiones POST, procesa la subida del archivo,
     * y envía la URL a RabbitMQ.
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        String fileUrl = null;
        HttpSession session = request.getSession(true);
        File destinationFile = null;
        Part filePart = request.getPart("fileUpload");
        String sessionId = session.getId();
        String clientId = (String) session.getAttribute("clientId");

        //Validacion de informacion y formato 

        if (clientId == null) {
            clientId = UUID.randomUUID().toString();
            session.setAttribute("clientId", clientId);
        }

        if (filePart.getSize() == 0 || filePart == null) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "El archivo está vacío.");
            return;
        }

        if(!ALLOWED_TYPEFILES.contains(filePart.getContentType().toLowerCase())) {
            response.sendError(HttpServletResponse.SC_UNSUPPORTED_MEDIA_TYPE, "Tipo de archivo no soportado. Solo se permiten JPG y PDF.");
            return;
        }

        try {            
            // Obtener la ruta física del directorio webapp (ej: .../tmp/vfs/.../twcam-client.war/ )
            String applicationPath = request.getServletContext().getRealPath("");
            File uploadDir = new File(applicationPath + File.separator + UPLOAD_SUBDIRECTORY);
            
            // Crear el directorio 'uploads' si no existe
            if (!uploadDir.exists()) {
                uploadDir.mkdirs();
            }
            
            // Generar un nombre de archivo único para evitar colisiones
            String fileName = UUID.randomUUID().toString() + "_" + getFileName(filePart);
            destinationFile = new File(uploadDir, fileName);
            
            // Escribir el archivo en el disco
            filePart.write(destinationFile.getAbsolutePath());
            
            // 4. CONSTRUIR LA URL WEB para el Worker
            String serverAddress = request.getServerName(); 
            int serverPort = request.getServerPort();
            String contextPath = request.getContextPath(); // Ej: /twcam-client
            
            jobs.incrementAndGet();
            int jobNumber = jobs.get();

            // La URL completa que el Worker usará para descargar el archivo
            // Ej: http://localhost:8080/twcam-client/uploads/nombre_unico.txt
            fileUrl = "http://" + serverAddress + ":" + serverPort + contextPath + "/" + UPLOAD_SUBDIRECTORY + "/" + fileName;

            // 5. Crear el mensaje JSON para el Worker (incluye clientId y sessionId)
            String contentType = filePart.getContentType();
            String jsonMessage = String.format(
                "{\"fileUrl\":\"%s\", \"contentType\":\"%s\", \"sessionId\":\"%s\", \"jobNumber\":%d}",
                fileUrl,
                contentType,
                sessionId,
                jobNumber
            );

            // 6. Conexión a RabbitMQ y publicación
            ConnectionFactory factory = new ConnectionFactory();
            factory.setHost(RABBIT_HOST);

            try (Connection connection = factory.newConnection();
                 Channel channel = connection.createChannel()) {

                channel.exchangeDeclare(EXCHANGE_NAME, "direct");

                channel.queueDeclare(QUEUE_NAME_JPG, true, false, false, null);
                channel.queueDeclare(QUEUE_NAME_PDF, true, false, false, null);

                channel.queueBind(QUEUE_NAME_PDF, EXCHANGE_NAME, "application/pdf");
                channel.queueBind(QUEUE_NAME_JPG, EXCHANGE_NAME, "image/jpeg");
                
                String routing_key =(contentType.equals("image/jpeg"))  ? "image/jpeg" : "application/pdf"; 
                System.out.println("Tipe File --> "+routing_key);
                //channel.queueDeclare(QUEUE_NAME, false, false, false, null);
                channel.basicPublish(EXCHANGE_NAME, routing_key, null, jsonMessage.getBytes("UTF-8"));
               
                System.out.println(" [Servlet Cliente] Tarea enviada. URL para Worker: " + fileUrl);
                
            } catch (IOException | TimeoutException e) {
                // Si falla la conexión a RabbitMQ, borramos el archivo subido para no dejar basura
                if (destinationFile != null && destinationFile.exists()) {
                    destinationFile.delete();
                }
                System.err.println("Error al conectar o publicar en RabbitMQ: " + e.getMessage());
                throw new ServletException("Error del servidor: No se pudo conectar con el sistema de colas.", e);
            }

            // 7. Enviar respuesta al usuario
            response.setContentType("text/html");
            response.setCharacterEncoding("UTF-8");
            try (PrintWriter out = response.getWriter()) {
                out.println("<html><head><title>Estado de la Tarea</title></head>");
                out.println("<body style='font-family: sans-serif; margin: 2em;'>");
                out.println("<h2>✅ Archivo Enviado!</h2>");
                out.println("<p>La URL enviada al Worker es: <code>" + fileUrl + "</code></p>");
                out.println("<p>Numero de envios Realizados:"+jobs+"</p>");
                out.println("<br><a href='index.html'>&larr; Volver</a>");
                out.println("</body></html>");
            }
            
        } catch (Exception e) {
            // Manejo de error para la subida o partes (MultipartConfig exceptions)
            throw new ServletException("Error durante la subida del archivo o procesamiento.", e);
        }
    }
    
    /**
     * Método auxiliar para extraer el nombre del archivo del encabezado 'content-disposition'.
     */
    private String getFileName(final Part part) {
        final String partHeader = part.getHeader("content-disposition");
        for (String content : partHeader.split(";")) {
            if (content.trim().startsWith("filename")) {
                return content.substring(
                        content.indexOf('=') + 1).trim().replace("\"", "");
            }
        }
        return "default.txt";
    }

    /**
     * Bloquea el acceso directo vía GET al servlet.
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED, 
            "Acceso no permitido. Usa el formulario HTML para enviar la petición POST.");
    }
}