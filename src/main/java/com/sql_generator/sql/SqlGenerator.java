package com.sql_generator.sql;

import com.sql_generator.excel.ExcelData;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Generates SQL INSERT statements from Excel data and corresponding rollback scripts.
 */
public class SqlGenerator {

    private static final String UUID_COLUMN = "uuid";
    private static final String MIGRATION_FILE_FORMAT = "migration_%s.sql";
    private static final String ROLLBACK_FILE_FORMAT = "rollback_%s.sql";
    private static final String MIGRATIONS_DIRECTORY = "src/main/resources/migrations";
    private static final String NULL_VALUE = "NULL";
    private static final String COMMA_SEPARATOR = ", ";
    private static final String VALUE_SEPARATOR = ",\n";
    private static final String SQL_INSERT_TEMPLATE = "INSERT INTO %s (%s) VALUES\n%s;";
    private static final String VALUE_ROW_TEMPLATE = "(%s)";
    private static final String UUID_PLACEHOLDER = "--uuid_%d";

    private final String tableName;
    private final List<String> generatedUuids = new ArrayList<>();

    /**
     * Constructs a SqlGenerator for the specified table.
     *
     * @param tableName the target table name (Excel file name without extension)
     */
    public SqlGenerator(String tableName) {
        this.tableName = tableName.replaceAll(".xlsx", "");
    }

    /**
     * Generates a single INSERT statement from Excel data.
     *
     * @param excelData the data extracted from Excel
     * @return the generated SQL INSERT statement
     */
    public String generateSingleInsertStatement(ExcelData excelData) {
        generatedUuids.clear();

        List<String> columnsWithUuid = new ArrayList<>();
        columnsWithUuid.add(UUID_COLUMN);
        columnsWithUuid.addAll(excelData.columns());

        List<String> valueRows = new ArrayList<>();
        for (List<String> row : excelData.rows()) {
            valueRows.add(createValueRow(row));
        }

        String columns = String.join(COMMA_SEPARATOR, columnsWithUuid);
        String values = String.join(VALUE_SEPARATOR, valueRows);

        return String.format(SQL_INSERT_TEMPLATE, tableName, columns, values);
    }

    /**
     * Generates a rollback script that updates the inserted records.
     *
     * @return the generated SQL UPDATE statement for rollback
     */
    public String generateRollbackScript() {
        if (generatedUuids.isEmpty()) {
            return "-- No records to rollback";
        }

        StringBuilder rollback = new StringBuilder();
        rollback.append("UPDATE ").append(tableName).append("\n");
        rollback.append("SET actual = false, updated = NOW()\n");
        rollback.append("WHERE uuid IN (\n");

        List<String> uuidConditions = new ArrayList<>();
        for (int i = 0; i < generatedUuids.size(); i++) {
            uuidConditions.add(String.format(UUID_PLACEHOLDER, i));
        }

        rollback.append(String.join(",\n", uuidConditions));
        rollback.append("\n);");

        // Replace placeholders with actual UUIDs
        String result = rollback.toString();
        for (int i = 0; i < generatedUuids.size(); i++) {
            result = result.replace(
                    String.format(UUID_PLACEHOLDER, i),
                    "    '" + generatedUuids.get(i) + "'"
            );
        }

        return result;
    }

    private String createValueRow(List<String> row) {
        String uuid = UUID.randomUUID().toString();
        generatedUuids.add(uuid);

        List<String> values = new ArrayList<>();
        values.add(escapeValue(uuid));

        for (String value : row) {
            values.add(escapeValue(value));
        }

        return String.format(VALUE_ROW_TEMPLATE, String.join(COMMA_SEPARATOR, values));
    }

    private String escapeValue(String value) {
        if (value == null || value.isEmpty() || "null".equalsIgnoreCase(value)) {
            return NULL_VALUE;
        }
        if ("true".equalsIgnoreCase(value) || "false".equalsIgnoreCase(value)) {
            return value.toLowerCase();
        }
        return String.format("'%s'", value.replace("'", "''"));
    }

    /**
     * Saves the generated SQL statement to a migration file.
     *
     * @param insertStatement the SQL statement to save
     * @throws IOException if the file cannot be written
     */
    public void saveToFile(String insertStatement) throws IOException {
        Path migrationsDir = Paths.get(MIGRATIONS_DIRECTORY);
        Files.createDirectories(migrationsDir);

        String fileName = String.format(MIGRATION_FILE_FORMAT, tableName);
        Path filePath = migrationsDir.resolve(fileName);
        Files.writeString(filePath, insertStatement);
    }

    /**
     * Saves the rollback script to a separate file.
     *
     * @param rollbackScript the rollback SQL statement to save
     * @throws IOException if the file cannot be written
     */
    public void saveRollbackToFile(String rollbackScript) throws IOException {
        Path migrationsDir = Paths.get(MIGRATIONS_DIRECTORY);
        Files.createDirectories(migrationsDir);

        String fileName = String.format(ROLLBACK_FILE_FORMAT, tableName);
        Path filePath = migrationsDir.resolve(fileName);
        Files.writeString(filePath, rollbackScript);
    }

    public String getTableName() {
        return tableName;
    }

}