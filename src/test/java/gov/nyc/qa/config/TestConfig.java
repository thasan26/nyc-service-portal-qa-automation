package gov.nyc.qa.config;

/**
 * Central place for environment settings so the same suite can run against
 * a local build, a CI container or a shared QA environment.
 * Precedence: -D system property, then environment variable, then default.
 */
public final class TestConfig {

    private TestConfig() {
    }

    public static String baseUrl() {
        String url = read("baseUrl", "BASE_URL", "http://localhost:5000");
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    public static boolean headless() {
        return Boolean.parseBoolean(read("headless", "HEADLESS", "true"));
    }

    public static int waitSeconds() {
        return Integer.parseInt(read("waitSeconds", "WAIT_SECONDS", "10"));
    }

    private static String read(String property, String env, String fallback) {
        String value = System.getProperty(property);
        if (value == null || value.isBlank()) {
            value = System.getenv(env);
        }
        return (value == null || value.isBlank()) ? fallback : value;
    }
}
