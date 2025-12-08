package com.sql_generator.config;

/**
 * Utility class for reading configuration from environment variables.
 */
public class ConfigReader {

    private static final String EXCEL_FILE_NAME_ENV = "EXCEL_FILE_NAME";
    private static final String CONFLICT_FIELD_ENV = "CONFLICT_FIELD";
    private static final String DEFAULT_CONFLICT_FIELD = "id";
    private static final String ERROR_MESSAGE = "EXCEL_FILE_NAME environment variable not set";

    /**
     * Reads the Excel file name from environment variables.
     *
     * @return the Excel file name
     * @throws RuntimeException if the environment variable is not set or empty
     */
    public static String getExcelFileName() {
        String fileName = System.getenv(EXCEL_FILE_NAME_ENV);
        if (fileName == null || fileName.trim().isEmpty()) {
            throw new RuntimeException(ERROR_MESSAGE);
        }
        return fileName.trim();
    }

    /**
     * Reads the conflict field from environment variables.
     * If not set, returns default value "id".
     *
     * @return the conflict field name
     */
    public static String getConflictField() {
        String conflictField = System.getenv(CONFLICT_FIELD_ENV);
        return (conflictField == null || conflictField.trim().isEmpty())
                ? DEFAULT_CONFLICT_FIELD
                : conflictField.trim();
    }

    private ConfigReader() {
    }

}