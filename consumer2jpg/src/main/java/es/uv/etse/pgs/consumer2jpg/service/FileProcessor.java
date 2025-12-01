package es.uv.etse.pgs.consumer2jpg.service;


import java.io.InputStream;

public interface FileProcessor {
    /**
     * Procesa el stream de un archivo y genera un resultado (ej. un thumbnail).
     * @param fileStream El contenido del archivo.
     * @param originalFileName El nombre original del archivo para generar el nombre del thumbnail.
     * @param savePath Ruta donde almacenar los thumbnails
     * @throws Exception Si ocurre un error durante el procesamiento.
     */
    void process(InputStream fileStream, String originalFileName, String savePath) throws Exception;
}