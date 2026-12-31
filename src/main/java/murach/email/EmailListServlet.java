package murach.email;

import java.io.IOException;
import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import murach.business.User;
import murach.data.UserDB;
import murach.util.GoogleAppsScriptEmail;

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
                    GoogleAppsScriptEmail.sendWelcomeEmail(
                            email,
                            firstName,
                            lastName
                    );

                    message = "Registration successful! "
                            + "Please check your email.";

                } catch (InterruptedException e) {

                    Thread.currentThread().interrupt();

                    message = "Registration successful, "
                            + "but the confirmation email "
                            + "could not be sent.";

                    getServletContext().log(
                            "Email sending was interrupted.", e
                    );

                } catch (IOException e) {

                    message = "Registration successful, "
                            + "but the confirmation email "
                            + "could not be sent.";

                    getServletContext().log(
                            "Cannot send registration email.", e
                    );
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

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response)
                         throws ServletException, IOException {

        doPost(request, response);
    }
}
