package murach.email;

import java.io.IOException;
import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import murach.business.User;
import murach.data.UserDB;
import murach.service.impl.GoogleAppsScriptEmail;

public class EmailListServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request,
                          HttpServletResponse response)
                          throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");
        response.setCharacterEncoding("UTF-8");

        String url = "/index.jsp";

        String action = request.getParameter("action");

        if (action == null) {
            action = "join";
        }

        if (action.equals("join")) {
            url = "/index.jsp";
        }

        else if (action.equals("add")) {

            String firstName = request.getParameter("firstName");
            String lastName = request.getParameter("lastName");
            String email = request.getParameter("email");

            User user = new User(firstName, lastName, email);

            String message;

            if (UserDB.emailExists(user.getEmail())) {

                message = "This email address already exists. "
                        + "Please enter another email address.";

            } else {

                // Save user to database first
                UserDB.insert(user);

                // Send welcome email through Google Apps Script
                try {
                    System.out.println("[EMAIL] Sending welcome email via Google Apps Script.");
                    GoogleAppsScriptEmail.sendWelcomeEmail(
                            email,
                            firstName,
                            lastName
                    );
                    System.out.println("[EMAIL] Google Apps Script reported success.");

                    message = "Registration successful! "
                            + "Please check your email.";

                } catch (InterruptedException e) {

                    Thread.currentThread().interrupt();

                    message = "Registration successful, "
                            + "but the confirmation email "
                            + "could not be sent.";

                    logEmailFailure(e, email);

                } catch (IOException | IllegalArgumentException e) {

                    message = "Registration successful, "
                            + "but the confirmation email "
                            + "could not be sent.";

                    logEmailFailure(e, email);
                }

                url = "/thanks.jsp";

                List<User> users = UserDB.selectUsers();
                request.setAttribute("users", users);
            }

            request.setAttribute("user", user);
            request.setAttribute("message", message);

        }

        getServletContext()
                .getRequestDispatcher(url)
                .forward(request, response);
    }

    private void logEmailFailure(Exception error, String email) {
        String detail = String.valueOf(error.getMessage());
        String[] sensitiveValues = {
                System.getenv("EMAIL_SECRET"),
                System.getenv("EMAIL_WEB_APP_URL"),
                email
        };
        for (String value : sensitiveValues) {
            if (value != null && !value.isEmpty()) {
                detail = detail.replace(value, "[REDACTED]");
            }
        }
        detail = detail.replace('\r', ' ').replace('\n', ' ');
        if (detail.length() > 1500) {
            detail = detail.substring(0, 1500) + "...";
        }
        String diagnostic = "[EMAIL] Failed: " + error.getClass().getSimpleName()
                + ": " + detail;
        System.err.println(diagnostic);
        getServletContext().log(diagnostic);
    }

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response)
                         throws ServletException, IOException {

        doPost(request, response);
    }
}
