package aero.view.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

/**
 * Utility to load environment variables from a .env file.
 */
public class EnvLoader {
    private static final Map<String, String> envMap = new HashMap<>();

    /**
     * Reads the .env file and loads variables into memory.
     */
    public static void load(String filePath) {
        try {
            Files.lines(Paths.get(filePath))
                    .filter(line -> line != null && !line.trim().isEmpty() && !line.startsWith("#"))
                    .forEach(line -> {
                        String[] parts = line.split("=", 2);
                        if (parts.length == 2) {
                            envMap.put(parts[0].trim(), parts[1].trim());
                        }
                    });
        } catch (IOException e) {
            System.err.println("Warning: Could not load .env file at " + filePath);
        }
    }

    public static String get(String key) {
        return envMap.getOrDefault(key, System.getenv(key));
    }
}