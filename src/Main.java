
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;

import dao.BookExchangeStore;
import model.Book;
import model.Student;
import service.ExchangeService;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;

public class Main {

    private static final ExchangeService service = new ExchangeService();

    private static Student loggedInUser = null;
    private static String statusBanner = "";

    public static void main(String[] args) throws IOException {

        HttpServer server = HttpServer.create(
            new InetSocketAddress(8080), 0
        );

        // LOAD CSS
        server.createContext("/style.css", ex -> {

            byte[] css = Files.readAllBytes(
                Path.of("web/style.css")
            );

            ex.getResponseHeaders().set(
                "Content-Type", "text/css"
            );

            ex.sendResponseHeaders(200, css.length);
            ex.getResponseBody().write(css);
            ex.close();
        });


        // LOGIN AND REGISTRATION
        server.createContext("/", ex -> {

            if ("POST".equalsIgnoreCase(ex.getRequestMethod())) {

                Map<String, String> form =
                    parseForm(ex.getRequestBody());

                if ("register".equals(form.get("action"))) {

                    boolean ok = service.register(
                        form.get("studentId"),
                        form.get("name"),
                        form.get("email"),
                        form.get("password"),
                        form.get("stream")
                    );

                    statusBanner = ok
                        ? "Registered! Please log in."
                        : "College ID already exists.";

                } else {

                    loggedInUser = service.login(
                        form.get("studentId"),
                        form.get("password")
                    );

                    if (loggedInUser != null) {

                        statusBanner = "Welcome, "
                            + loggedInUser.getName()
                            + " (" + loggedInUser.getStream() + ")";

                        redirect(ex, "/dashboard");
                        return;
                    }

                    statusBanner =
                        "Invalid Chitkara College ID or Password.";
                }
            }

            String html = Files.readString(
                Path.of("web/index.html")
            ).replace("{{BANNER}}", statusBanner);

            statusBanner = "";

            sendHtml(ex, html);
        });


        // DASHBOARD
        server.createContext("/dashboard", ex -> {

            if (loggedInUser == null) {
                redirect(ex, "/");
                return;
            }

            Map<String, String> params =
                parseQuery(ex.getRequestURI().getRawQuery());


            // HANDLE DASHBOARD ACTIONS
            if ("POST".equalsIgnoreCase(ex.getRequestMethod())) {

                Map<String, String> form =
                    parseForm(ex.getRequestBody());

                String action = form.get("action");

                if ("book".equals(action)) {

                    statusBanner =
                        service.requestOrWaitlistBook(
                            form.get("bookId"),
                            loggedInUser.getStudentId()
                        );

                } else if ("return".equals(action)) {

                    statusBanner =
                        service.returnBook(form.get("bookId"));

                } else if ("add".equals(action)) {

                    service.addBook(
                        form.get("title"),
                        form.get("author"),
                        form.get("subject"),
                        form.get("stream"),
                        loggedInUser.getStudentId(),
                        form.get("ebook")
                    );

                    statusBanner =
                        "New book added to campus library index!";
                }
            }


            // READ FILTERS
            String stream = params.getOrDefault(
                "stream", loggedInUser.getStream()
            );

            String search = params.getOrDefault("q", "");

            String view = params.getOrDefault("view", "all");

            if (!view.equals("available")
                    && !view.equals("borrowed")
                    && !view.equals("ebooks")) {

                view = "all";
            }


            // LOAD BOOKS FROM MYSQL
            List<Book> list =
                service.searchBooks(search, stream);


            // DASHBOARD STATISTICS
            long totalBooks = BookExchangeStore.books.size();

            long availBooks = BookExchangeStore.books.values()
                .stream()
                .filter(Book::isAvailable)
                .count();

            long borrowedBooks = totalBooks - availBooks;

            long ebookBooks = BookExchangeStore.books.values()
                .stream()
                .filter(b ->
                    b.getEbookContent() != null
                    && !b.getEbookContent().isBlank()
                )
                .count();


            // FILTER BOOKS WHEN A CARD IS CLICKED
            if (view.equals("available")) {

                list = list.stream()
                    .filter(Book::isAvailable)
                    .collect(Collectors.toList());

            } else if (view.equals("borrowed")) {

                list = list.stream()
                    .filter(b -> !b.isAvailable())
                    .collect(Collectors.toList());

            } else if (view.equals("ebooks")) {

                list = list.stream()
                    .filter(b ->
                        b.getEbookContent() != null
                        && !b.getEbookContent().isBlank()
                    )
                    .collect(Collectors.toList());
            }


            // DYNAMIC TABLE HEADING
            String listHeading;

            switch (view) {

                case "available":
                    listHeading = "Available Offline Books";
                    break;

                case "borrowed":
                    listHeading = "Checked Out / Borrowed Books";
                    break;

                case "ebooks":
                    listHeading = "Books Available Online";
                    break;

                default:
                    listHeading =
                        "Library Index — Stream: " + stream;
            }


            // GENERATE BOOK TABLE ROWS
            StringBuilder rows = new StringBuilder();

            for (Book b : list) {

                String badge = b.isAvailable()
                    ? "<span class='badge avail'>AVAILABLE OFFLINE</span>"
                    : "<span class='badge busy'>UNAVAILABLE (Due: "
                        + b.getDueDate()
                        + " | Waitlist: "
                        + b.getWaitlist().size()
                        + ")</span>";


                String actionBtn;

                if (b.isAvailable()) {

                    actionBtn =
                        "<button name='action' value='book' class='btn'>Pre-Book Offline</button>";

                } else if (
                    loggedInUser.getStudentId()
                        .equals(b.getCurrentHolderId())
                ) {

                    actionBtn =
                        "<button name='action' value='return' class='btn warn'>Return Copy</button>";

                } else {

                    actionBtn =
                        "<button name='action' value='book' class='btn sec'>Join Waitlist</button>";
                }


                rows.append("<tr>")

                    .append("<td><strong>")
                    .append(b.getTitle())
                    .append("</strong><br><small>")
                    .append(b.getAuthor())
                    .append(" • ")
                    .append(b.getSubject())
                    .append("</small></td>")

                    .append("<td>")
                    .append(b.getStream())
                    .append("</td>")

                    .append("<td>")
                    .append(badge)
                    .append("</td>")

                    .append("<td><details><summary>")
                    .append("<span class='badge ebook-pill'>Read E-Book Online</span>")
                    .append("</summary><p class='ebook'>")
                    .append(b.getEbookContent())
                    .append("</p></details></td>")

                    .append("<td><form method='POST' action='/dashboard'>")
                    .append("<input type='hidden' name='bookId' value='")
                    .append(b.getBookId())
                    .append("'>")
                    .append(actionBtn)
                    .append("</form></td>")

                    .append("</tr>");
            }


            // REPLACE DASHBOARD HTML PLACEHOLDERS
            String html = Files.readString(
                Path.of("web/dashboard.html")
            )

                .replace("{{USER_NAME}}",
                    loggedInUser.getName())

                .replace("{{USER_STREAM}}",
                    loggedInUser.getStream())

                .replace("{{ACTIVE_STREAM}}",
                    stream)

                .replace("{{SEARCH_QUERY}}",
                    search)

                .replace("{{TOTAL_BOOKS}}",
                    String.valueOf(totalBooks))

                .replace("{{AVAIL_BOOKS}}",
                    String.valueOf(availBooks))

                .replace("{{BORROWED_BOOKS}}",
                    String.valueOf(borrowedBooks))

                .replace("{{EBOOK_BOOKS}}",
                    String.valueOf(ebookBooks))

                .replace("{{ACTIVE_VIEW}}",
                    view)

                .replace("{{LIST_HEADING}}",
                    listHeading)

                .replace("{{ALL_ACTIVE}}",
                    view.equals("all") ? "selected" : "")

                .replace("{{AVAILABLE_ACTIVE}}",
                    view.equals("available") ? "selected" : "")

                .replace("{{BORROWED_ACTIVE}}",
                    view.equals("borrowed") ? "selected" : "")

                .replace("{{EBOOK_ACTIVE}}",
                    view.equals("ebooks") ? "selected" : "")

                .replace("{{BANNER}}",
                    statusBanner)

                .replace("{{BOOK_ROWS}}",
                    rows.toString());

            statusBanner = "";

            sendHtml(ex, html);
        });


        // START SERVER
        server.start();

        System.out.println(
            "Chitkara Peer-to-Peer Book Exchange running at http://localhost:8080"
        );
    }


    // SEND HTML RESPONSE
    private static void sendHtml(
            HttpExchange ex, String html) throws IOException {

        byte[] bytes = html.getBytes(StandardCharsets.UTF_8);

        ex.getResponseHeaders().set(
            "Content-Type",
            "text/html; charset=UTF-8"
        );

        ex.sendResponseHeaders(200, bytes.length);

        ex.getResponseBody().write(bytes);

        ex.close();
    }


    // REDIRECT
    private static void redirect(
            HttpExchange ex, String location) throws IOException {

        ex.getResponseHeaders().set("Location", location);

        ex.sendResponseHeaders(302, -1);

        ex.close();
    }


    // PARSE FORM DATA
    private static Map<String, String> parseForm(
            InputStream is) throws IOException {

        String body = new String(
            is.readAllBytes(),
            StandardCharsets.UTF_8
        );

        return parseQuery(body);
    }


    // PARSE URL PARAMETERS
    private static Map<String, String> parseQuery(String raw) {

        Map<String, String> map = new HashMap<>();

        if (raw == null || raw.isEmpty()) {
            return map;
        }

        for (String pair : raw.split("&")) {

            String[] kv = pair.split("=", 2);

            if (kv.length == 2) {

                map.put(
                    URLDecoder.decode(kv[0], StandardCharsets.UTF_8),
                    URLDecoder.decode(kv[1], StandardCharsets.UTF_8)
                );
            }
        }

        return map;
    }
}
