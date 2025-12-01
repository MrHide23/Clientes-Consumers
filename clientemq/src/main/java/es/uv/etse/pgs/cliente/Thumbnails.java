package es.uv.etse.pgs.cliente;

import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

import es.uv.etse.pgs.cliente.busines.FactoryThumbSessiones;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.annotation.WebServlet;


@WebServlet("/thumbnails")
public class Thumbnails  extends HttpServlet{
   

    public Thumbnails() {}

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) 
    throws ServletException, IOException {
        FactoryThumbSessiones thumFactory = (FactoryThumbSessiones) request.getServletContext().getAttribute("factoryThumbSessiones");

        response.setContentType("text/html");
        response.setCharacterEncoding("UTF-8");

        try (ServletOutputStream out = response.getOutputStream()) {
            out.println("<html><head><title>Thumbnails</title></head><body>");
            out.println("<h1>Thumbnails Generados</h1>");
            out.println("<div style='display:flex; flex-wrap:wrap;'>");
            for (String url : thumFactory.getThumbsSession(request.getSession().getId())) {
                out.println("<div style='margin:10px;'><img src='" + url + "' alt='Thumbnail'/></div>");
            }
            out.println("</div>");
            out.println("</body></html>");
            out.println("    <script>");
            out.println("        setTimeout(function() {");
            out.println("            window.location.reload();");
            out.println("        }, 5000);");
            out.println("    </script>");

            out.println("</body>");
            out.println("</html>");
        } catch (IOException e) {
            e.printStackTrace();
        }
        
    }

    
}
