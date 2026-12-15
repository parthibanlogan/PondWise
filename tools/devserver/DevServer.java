import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

/**
 * Development server: serves web/ and answers /api/{init,design,depthChart,presets} by calling the
 * SAME app.WebApi methods that TeaVM exports to JavaScript. It lets the team run and test the page
 * on a laptop before (or without) the TeaVM build. JDK only, no libraries.
 *
 * <pre>
 *   bash tools/run-dev.sh            (compiles everything and starts http://localhost:8080)
 * </pre>
 * Listens on 127.0.0.1 only. Not for production; GitHub Pages serves the TeaVM build.
 */
public final class DevServer {

    private DevServer() { }

    public static void main(String[] args) throws IOException {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 8080;
        Path web = Paths.get(args.length > 1 ? args[1] : "web").toAbsolutePath().normalize();
        String init = app.WebApi.init(read(web.resolve("data/vellore_hills_grid.json")),
                read(web.resolve("data/era5_precip_grid.json")));
        System.out.println("Engine: " + init);
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.createContext("/api/", ex -> api(ex, init));
        server.createContext("/", ex -> file(ex, web));
        server.start();
        System.out.println("PondWise development server: http://localhost:" + port + "/");
    }

    private static String read(Path p) throws IOException {
        return new String(Files.readAllBytes(p), StandardCharsets.UTF_8);
    }

    private static void api(HttpExchange ex, String init) throws IOException {
        String fn = ex.getRequestURI().getPath().substring("/api/".length());
        String body;
        try (InputStream in = ex.getRequestBody()) {
            body = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        List<String> a = parseStringArray(body);
        String out;
        switch (fn) {
            case "init": out = init; break;
            case "presets": out = app.WebApi.presets(); break;
            case "design": out = app.WebApi.design(arg(a, 0), arg(a, 1)); break;
            case "depthChart": out = app.WebApi.depthChart(arg(a, 0), arg(a, 1)); break;
            default: out = "{\"error\":\"unknown function " + fn.replace("\"", "") + "\"}";
        }
        send(ex, 200, "application/json; charset=utf-8", out.getBytes(StandardCharsets.UTF_8));
    }

    private static String arg(List<String> a, int i) {
        return i < a.size() ? a.get(i) : "";
    }

    private static void file(HttpExchange ex, Path web) throws IOException {
        String path = ex.getRequestURI().getPath();
        if (path.endsWith("/")) {
            path += "index.html";
        }
        Path p = web.resolve(path.substring(1)).normalize();
        if (!p.startsWith(web) || !Files.isRegularFile(p)) {
            send(ex, 404, "text/plain", "not found".getBytes(StandardCharsets.UTF_8));
            return;
        }
        send(ex, 200, type(p.toString()), Files.readAllBytes(p));
    }

    private static String type(String name) {
        if (name.endsWith(".html")) return "text/html; charset=utf-8";
        if (name.endsWith(".js")) return "text/javascript; charset=utf-8";
        if (name.endsWith(".css")) return "text/css; charset=utf-8";
        if (name.endsWith(".json") || name.endsWith(".webmanifest")) return "application/json";
        if (name.endsWith(".svg")) return "image/svg+xml";
        if (name.endsWith(".png")) return "image/png";
        if (name.endsWith(".csv")) return "text/csv";
        return "application/octet-stream";
    }

    private static void send(HttpExchange ex, int status, String type, byte[] data) throws IOException {
        ex.getResponseHeaders().set("Content-Type", type);
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.sendResponseHeaders(status, data.length);
        try (OutputStream o = ex.getResponseBody()) {
            o.write(data);
        }
    }

    /** Parses a JSON array of strings such as ["a\nb", "c"] (the only request body format used). */
    static List<String> parseStringArray(String s) {
        List<String> out = new ArrayList<>();
        int i = s.indexOf('[');
        if (i < 0) {
            return out;
        }
        i++;
        while (i < s.length()) {
            char c = s.charAt(i);
            if (c == '"') {
                StringBuilder b = new StringBuilder();
                i++;
                while (i < s.length() && s.charAt(i) != '"') {
                    char d = s.charAt(i);
                    if (d == '\\' && i + 1 < s.length()) {
                        char e = s.charAt(++i);
                        switch (e) {
                            case 'n': b.append('\n'); break;
                            case 'r': b.append('\r'); break;
                            case 't': b.append('\t'); break;
                            case 'b': b.append('\b'); break;
                            case 'f': b.append('\f'); break;
                            case 'u': b.append((char) Integer.parseInt(s.substring(i + 1, i + 5), 16)); i += 4; break;
                            default: b.append(e);
                        }
                    } else {
                        b.append(d);
                    }
                    i++;
                }
                out.add(b.toString());
            } else if (c == ']') {
                break;
            }
            i++;
        }
        return out;
    }
}
