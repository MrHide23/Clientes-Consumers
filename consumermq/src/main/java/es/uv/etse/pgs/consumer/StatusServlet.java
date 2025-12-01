package es.uv.etse.pgs.consumer;

import jakarta.servlet.ServletException;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

public class StatusServlet extends HttpServlet {
    
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.setContentType("text/html");
        response.setCharacterEncoding("UTF-8");
        try (ServletOutputStream out = response.getOutputStream()) {
            out.println("<html><head><title>Status Consumer2PDF</title></head><body>");
            out.println("<h1>El servicio <b>Consumer2PDF</b> se encuentra ACTIVO</h1>");
            out.println("</body></html>");
        } catch (IOException e) {
            e.printStackTrace();
        }

    }
}