package lab;

import java.io.IOException;
import java.nio.file.DirectoryIteratorException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;
import java.util.StringJoiner;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.w3c.dom.Element;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

final class MavenReports {
    private static final List<String> SERVICES = List.of("products", "cart", "orders", "payment");
    private static final Path ROOT = Path.of(System.getProperty("bookstore.reportsRoot", "."));

    static String read() throws IOException {
        DocumentBuilder parser = reportParser();
        var unit = new StringJoiner(",", "[", "]");
        var integration = new StringJoiner(",", "[", "]");
        var notices = new StringJoiner(",", "[", "]");
        for (String service : SERVICES) {
            readService(parser, service, "surefire-reports", unit, notices);
            readService(parser, service, "failsafe-reports", integration, notices);
        }
        return "{\"unit\":" + unit + ",\"integration\":" + integration + ",\"notices\":" + notices + "}";
    }

    private static DocumentBuilder reportParser() throws IOException {
        try {
            var factory = DocumentBuilderFactory.newInstance();
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            var parser = factory.newDocumentBuilder();
            parser.setErrorHandler(new DefaultHandler());
            return parser;
        } catch (ParserConfigurationException error) {
            throw new IOException("Could not set up the Maven report reader", error);
        }
    }

    private static void readService(DocumentBuilder parser, String service, String folder,
            StringJoiner results, StringJoiner notices) {
        Path directory = ROOT.resolve(service).resolve("target").resolve(folder);
        try (var reports = Files.newDirectoryStream(directory, "TEST-*.xml")) {
            for (Path report : reports) {
                if (Files.isRegularFile(report, LinkOption.NOFOLLOW_LINKS)) {
                    readFile(parser, service, report, results, notices);
                }
            }
        } catch (NoSuchFileException ignored) {
            // Maven has not written reports here yet, or clean just removed them.
        } catch (IOException | DirectoryIteratorException error) {
            notices.add(quote("Could not read " + service + "/target/" + folder + "."));
        }
    }

    private static void readFile(DocumentBuilder parser, String service, Path report,
            StringJoiner results, StringJoiner notices) {
        try (var input = Files.newInputStream(report)) {
            var cases = parser.parse(input).getElementsByTagName("testcase");
            String modified = Files.getLastModifiedTime(report).toInstant().toString();
            for (int index = 0; index < cases.getLength(); index++) {
                var test = (Element) cases.item(index);
                String status = "Passed";
                String message = "";
                for (String tag : List.of("failure", "error", "skipped")) {
                    if (test.getElementsByTagName(tag).item(0) instanceof Element detail) {
                        status = tag.equals("skipped") ? "Skipped" : "Failed";
                        message = detail.getAttribute("message");
                        break;
                    }
                }
                results.add("""
                        {"service":%s,"suite":%s,"test":%s,"status":%s,"seconds":%s,"modified":%s,"message":%s}
                        """.formatted(quote(service), quote(test.getAttribute("classname")),
                        quote(test.getAttribute("name")), quote(status), quote(test.getAttribute("time")),
                        quote(modified), quote(message)));
            }
        } catch (IOException | SAXException error) {
            notices.add(quote("Waiting for a readable report from " + service + "/" + report.getFileName() + "."));
        }
    }

    private static String quote(String value) {
        var json = new StringBuilder("\"");
        for (char character : value.toCharArray()) {
            switch (character) {
                case '\\', '"' -> json.append('\\').append(character);
                default -> {
                    if (character < 32) json.append("\\u%04x".formatted((int) character));
                    else json.append(character);
                }
            }
        }
        return json.append('"').toString();
    }
}
