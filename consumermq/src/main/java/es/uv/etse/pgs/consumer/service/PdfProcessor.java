package es.uv.etse.pgs.consumer.service;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;

import net.coobird.thumbnailator.Thumbnails;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.file.Path;
import java.nio.file.Paths;

public class PdfProcessor implements FileProcessor {

    @Override
    public void process(InputStream fileStream, String originalFileName, String savePath) throws Exception {
        System.out.println("Procesando PDF: " + originalFileName);
        
        String jpgName = originalFileName + ".jpg";        
        Path outputPath = Paths.get(savePath, jpgName);
        File outputFile = outputPath.toFile();
        outputFile.getParentFile().mkdirs();

        // Usamos try-with-resources para asegurar que el documento PDF se cierre
        try (PDDocument document = PDDocument.load(fileStream)) {
            PDFRenderer pdfRenderer = new PDFRenderer(document);
            // Renderiza la primera página (índice 0)
            BufferedImage bim = pdfRenderer.renderImageWithDPI(0, 72); // 72 DPI es una resolución estándar
            
            // Guarda la imagen renderizada como JPG
            ImageIO.write(bim, "JPG", outputFile);       

            System.out.println("JPG de PDF creado en: " + outputPath);
            
            // Creamos thumbnail del JPG creado

            try (InputStream inputJPGStream = new FileInputStream(outputFile)){                        
                // Crea un nombre para el thumbnail
                String thumbnailName = originalFileName+ ".jpg";
                outputPath = Paths.get(savePath, thumbnailName);
                File outputJPGFile = outputPath.toFile();

                // Thumbnailator hace el trabajo pesado en una línea
                Thumbnails.of(inputJPGStream)
                    .size(150, 150) // Tamaño del thumbnail
                    .outputFormat("jpg")
                    .toFile(outputJPGFile);                                     
                
                System.out.println("Thumbnail de PDF creado en: " + outputPath);
            }
      
        }        
    }
}