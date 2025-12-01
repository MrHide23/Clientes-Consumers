package es.uv.etse.pgs.consumer2jpg.service;

import net.coobird.thumbnailator.Thumbnails;
import java.io.File;
import java.io.InputStream;
import java.nio.file.Path;
import java.nio.file.Paths;

public class JpgProcessor implements FileProcessor {
    // IMPORTANTE: Asegúrate de que este directorio exista y la aplicación tenga permisos de escritura.
    //private static final String THUMBNAIL_DIR = "/uploads/thumbnails/";

    @Override
    public void process(InputStream fileStream, String originalFileName, String savePath) throws Exception {
        
        System.out.println("Procesando JPG: " + originalFileName);
        
        // Crea un nombre para el thumbnail
        String thumbnailName = originalFileName+ ".jpg";
        Path outputPath = Paths.get(savePath, thumbnailName);
        File outputFile = outputPath.toFile();

        // Asegurarse de que el directorio padre exista
        outputFile.getParentFile().mkdirs();
        
        // Thumbnailator hace el trabajo pesado en una línea
        Thumbnails.of(fileStream)
                .size(150, 150) // Tamaño del thumbnail
                .outputFormat("jpg")
                .toFile(outputFile);

        System.out.println("Thumbnail de JPG creado en: " + outputPath);
    }
}