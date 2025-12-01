package es.uv.etse.pgs.consumer2jpg.tomcat;

import org.apache.catalina.Context;
import org.apache.catalina.WebResourceRoot;
import org.apache.catalina.Wrapper;
import org.apache.catalina.core.StandardContext;
import org.apache.catalina.startup.Tomcat;
import org.apache.catalina.webresources.DirResourceSet;
import org.apache.catalina.webresources.JarResourceSet;
import org.apache.catalina.webresources.StandardRoot;
import es.uv.etse.pgs.consumer2jpg.TaskConsumer;

import java.io.File;
//import es.uv.twcam.tomcat.processor.FileUploadServlet;
import java.net.URL;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Clase principal de la aplicación.
 * En la función main hay que comentar/descomentar un conjunto de líneas
 * dependiendo de si se va a ejecutar el proyecto desde un IDE, o si se
 * va a ejecutar el archivo JAR directamente.
 */
public class Main {
    // Contador atómico para las peticiones servidas (seguro en entornos multi-hilo)
    private static final AtomicLong servedTasksCounter = new AtomicLong(0);
    private static final int TOMCAT_PORT = 8082; // Puerto diferente para no

    public static void main(String[] args) throws Exception {
        Tomcat tomcat = new Tomcat();
        tomcat.setPort(TOMCAT_PORT);
        tomcat.getConnector();
        // Crea un contexto vacío, ya que no hay una carpeta web externa
        Context ctx = tomcat.addContext("/consumer2jpg", null);
        StandardContext standardContext = (StandardContext) ctx;
        // Configuración del Directorio de Recursos Estáticos

        // Obtenemos la URL de donde se está ejecutando la clase (el JAR).
        URL jarUrl = Main.class.getProtectionDomain().getCodeSource().getLocation();
        String jarPath = jarUrl.getPath();
        WebResourceRoot resources = new StandardRoot(standardContext);
        // Añade el recurso estático. Mapeamos la ubicación interna '/static' del JAR
        // (donde el maven-resources-plugin ha copiado los archivos) a la raíz del

        // Se usa JarResourceSet para manejar el contenido interno del JAR.
        resources.addPreResources(
                new JarResourceSet(resources, "/", jarPath, "/static"));
        standardContext.setResources(resources);

        // Confirara Directorio de Contenido Procesado
        String processedFilesDir = ctx.getServletContext().getContextPath()+ "/processed"; 
        File processedDir = new File(processedFilesDir);

        // Crear directorio si no existe
        if (!processedDir.exists()) {
            processedDir.mkdirs();
        }

        // Exponer el directorio de archivos procesados vía web
        resources.addPreResources(
                new DirResourceSet(resources, "/processed",
                        processedDir.getAbsolutePath(), "/"));
        
        // Configuración del Archivo de Bienvenida
        // Esto le indica a DefaultServlet qué archivo buscar cuando se accede a la

        standardContext.addWelcomeFile("index.html");
        // Registrar el DefaultServlet
        // El DefaultServlet se encarga de servir los archivos estáticos (index.html)

        Wrapper defaultServlet = standardContext.createWrapper();
        defaultServlet.setName("default");
        defaultServlet.setServletClass("org.apache.catalina.servlets.DefaultServlet");
        defaultServlet.setLoadOnStartup(1);
        standardContext.addChild(defaultServlet);

        standardContext.addServletMappingDecoded("/", "default");
        // Mapear el Servlet de Estado
        Tomcat.addServlet(ctx, "StatusServlet",
                "es.uv.etse.pgs.consumer2jpg.StatusServlet");
        ctx.addServletMappingDecoded("/status", "StatusServlet");
        tomcat.start();

        // 2. Inicializar y Arrancar el Consumidor de RabbitMQ
        // Se ejecuta en un hilo separado
        TaskConsumer consumer = new TaskConsumer(servedTasksCounter, processedFilesDir);
        Thread consumerThread = new Thread(consumer);
        consumerThread.start();
        tomcat.getServer().await();
    }

    public static AtomicLong getServedTasksCounter() {
        return servedTasksCounter;
    }
}