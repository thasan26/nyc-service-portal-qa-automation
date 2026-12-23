package gov.nyc.qa.support;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads externalized test data (JSON, XML) from src/test/resources/testdata.
 * Keeping data out of the test code lets analysts add cases without touching Java.
 */
public final class TestDataLoader {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private TestDataLoader() {
    }

    /** Valid service-request payloads; "case_id" is kept for reporting and stripped before sending. */
    public static List<Map<String, Object>> validRequests() {
        try (InputStream in = resource("testdata/valid_requests.json")) {
            return MAPPER.readValue(in, new TypeReference<List<Map<String, Object>>>() { });
        } catch (Exception e) {
            throw new IllegalStateException("Could not read valid_requests.json", e);
        }
    }

    public static Map<String, Object> payloadWithoutCaseId(Map<String, Object> row) {
        Map<String, Object> copy = new LinkedHashMap<>(row);
        copy.remove("case_id");
        return copy;
    }

    /** Reads reference values from complaint_types.xml, e.g. tag "complaintType" or "borough". */
    public static List<String> referenceValues(String tagName) {
        try (InputStream in = resource("testdata/complaint_types.xml")) {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            Document doc = factory.newDocumentBuilder().parse(in);
            NodeList nodes = doc.getElementsByTagName(tagName);
            List<String> values = new ArrayList<>();
            for (int i = 0; i < nodes.getLength(); i++) {
                values.add(nodes.item(i).getTextContent().trim());
            }
            return values;
        } catch (Exception e) {
            throw new IllegalStateException("Could not read complaint_types.xml", e);
        }
    }

    private static InputStream resource(String path) {
        InputStream in = TestDataLoader.class.getClassLoader().getResourceAsStream(path);
        if (in == null) {
            throw new IllegalStateException("Missing test resource: " + path);
        }
        return in;
    }
}
