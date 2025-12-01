
package es.uv.etse.pgs.cliente;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import es.uv.etse.pgs.cliente.busines.FactoryThumbSessiones;
import es.uv.etse.pgs.cliente.busines.ResponseProcesed;

@WebListener
public class ExecutorServiceManager implements ServletContextListener {
    private ResponseProcesed responseProcesed;

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        // Crea un pool con un número fijo de hilos (ajustar según la carga esperada)
        ExecutorService executor = Executors.newFixedThreadPool(10);
        FactoryThumbSessiones factoryThumbSessiones = new FactoryThumbSessiones();
         responseProcesed = new ResponseProcesed(factoryThumbSessiones);

        // Almacena el executor en el contexto de la aplicación para que los servlets lo puedan usar
        sce.getServletContext().setAttribute("fileExecutorService", executor);
        sce.getServletContext().setAttribute("factoryThumbSessiones", factoryThumbSessiones);

        executor.submit(responseProcesed);

        
        System.out.println(">>> Pool de hilos para procesamiento de archivos inicializado.");
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        ServletContext context = sce.getServletContext();
        ExecutorService executor = (ExecutorService) context.getAttribute("fileExecutorService");
        

        System.out.println(">>> Apagando el pool de hilos...");
        executor.shutdown(); // Deshabilita nuevas tareas

        if (responseProcesed != null) {
            responseProcesed.cleanup();
        }

        try {
            // Espera un tiempo prudencial para que las tareas en curso terminen
            if (!executor.awaitTermination(60, TimeUnit.SECONDS)) {
                System.err.println(">>> Las tareas no terminaron en 60 segundos, forzando apagado.");
                executor.shutdownNow(); // Cancela las tareas en espera
            }
        } catch (InterruptedException ie) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
        System.out.println(">>> Pool de hilos apagado correctamente.");
    }
}