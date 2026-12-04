package presentation;

import classes.IApplicationFactory;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import presentation.routing.IApiRouter;

import java.io.IOException;

@WebServlet(
        name = "ApiFrontController",
        urlPatterns = "/api/*"
)
public class ApiFrontController extends HttpServlet {

    private IApiRouter router;

    @Override
    public void init() throws ServletException {
        super.init();

        IApplicationFactory app =
                (IApplicationFactory) getServletContext()
                        .getAttribute(IApplicationFactory.class.getName());

        if (app == null) {
            throw new ServletException(
                    "ApplicationFactory has not been initialized"
            );
        }

        try {
            router = app.get(IApiRouter.class);
        } catch (Exception e) {
            throw new ServletException(
                    "Failed to initialize API router",
                    e
            );
        }

        if (router == null) {
            throw new ServletException(
                    "ApiRouter has not been registered"
            );
        }
    }

    @Override
    protected void service(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws IOException {

        request.setCharacterEncoding("UTF-8");
        response.setCharacterEncoding("UTF-8");

        try {
            router.route(request, response);

        } catch (Exception e) {

            System.err.println("========== API REQUEST ERROR ==========");
            e.printStackTrace(System.err);
            System.err.println("========================================");

            getServletContext().log(
                    "API request processing error",
                    e
            );

            if (!response.isCommitted()) {
                response.reset();
                response.setStatus(
                        HttpServletResponse.SC_INTERNAL_SERVER_ERROR
                );
                response.setContentType("application/json");

                response.getWriter().write(
                        """
                        {
                            "error": "INTERNAL_SERVER_ERROR",
                            "message": "An unexpected server error occurred"
                        }
                        """
                );
            }
        }
    }
}
