package com.sql_generator.sql;

import com.sql_generator.config.ConfigReader;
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
    private static final String SQL_INSERT_TEMPLATE = "INSERT INTO %s (%s) VALUES\n%s\n%s;";
    private static final String VALUE_ROW_TEMPLATE = "(%s)";
    private static final String CONFLICT_FIELD_PLACEHOLDER = "--conflict_field_%d";

    private static final String ON_CONFLICT_TEMPLATE = "ON CONFLICT(%s) DO UPDATE SET\n    actual = true,\n    updated = NOW()%s";
    private static final String FIELD_UPDATE_TEMPLATE = ",\n    %s = excluded.%s";

    private final String tableName;
    private final String conflictField;
    private final List<String> generatedUuids = new ArrayList<>();
    private final List<String> conflictFieldValues = new ArrayList<>();

    /**
     * Constructs a SqlGenerator for the specified table.
     *
     * @param tableName the target table name (Excel file name without extension)
     */
    public SqlGenerator(String tableName) {
        this.tableName = tableName.replaceAll(".xlsx", "");
        this.conflictField = ConfigReader.getConflictField();
    }

    /**
     * Generates a single INSERT statement from Excel data.
     *
     * @param excelData the data extracted from Excel
     * @return the generated SQL INSERT statement
     */
    public String generateSingleInsertStatement(ExcelData excelData) {
        generatedUuids.clear();
        conflictFieldValues.clear();

        List<String> columnsWithUuid = new ArrayList<>();
        columnsWithUuid.add(UUID_COLUMN);
        columnsWithUuid.addAll(excelData.columns());

        List<String> valueRows = new ArrayList<>();
        int conflictFieldIndex = getConflictFieldIndex(excelData.columns());

        for (List<String> row : excelData.rows()) {
            valueRows.add(createValueRow(row, conflictFieldIndex));
        }

        String columns = String.join(COMMA_SEPARATOR, columnsWithUuid);
        String values = String.join(VALUE_SEPARATOR, valueRows);
        String onConflictClause = generateOnConflictClause(excelData.columns());

        return String.format(SQL_INSERT_TEMPLATE, tableName, columns, values, onConflictClause);
    }

    /**
     * Finds the index of the conflict field in the column list.
     *
     * @param columns list of column names
     * @return index of conflict field, or -1 if not found
     */
    private int getConflictFieldIndex(List<String> columns) {
        for (int i = 0; i < columns.size(); i++) {
            if (columns.get(i).equals(conflictField)) {
                return i;
            }
        }
        throw new RuntimeException(
                String.format("Conflict field '%s' not found in Excel columns. Available columns: %s",
                        conflictField, String.join(", ", columns))
        );
    }

    /**
     * Generates the ON CONFLICT clause for the INSERT statement.
     *
     * @param columns list of column names (excluding uuid)
     * @return the ON CONFLICT clause
     */
    private String generateOnConflictClause(List<String> columns) {
        StringBuilder fieldUpdates = new StringBuilder();

        for (String column : columns) {
            if (!column.equals(conflictField)) {
                fieldUpdates.append(String.format(FIELD_UPDATE_TEMPLATE, column, column));
            }
        }

        return String.format(ON_CONFLICT_TEMPLATE, conflictField, fieldUpdates.toString());
    }

    /**
     * Generates a rollback script that updates the inserted records.
     *
     * @return the generated SQL UPDATE statement for rollback
     */
    public String generateRollbackScript() {
        if (conflictFieldValues.isEmpty()) {
            return "-- No records to rollback";
        }

        StringBuilder rollback = new StringBuilder();
        rollback.append("UPDATE ").append(tableName).append("\n");
        rollback.append("SET actual = false, updated = NOW()\n");
        rollback.append("WHERE ").append(conflictField).append(" IN (\n");

        List<String> conflictConditions = new ArrayList<>();
        for (int i = 0; i < conflictFieldValues.size(); i++) {
            conflictConditions.add(String.format(CONFLICT_FIELD_PLACEHOLDER, i));
        }

        rollback.append(String.join(",\n", conflictConditions));
        rollback.append("\n);");

        // Replace placeholders with actual conflict field values
        String result = rollback.toString();
        for (int i = 0; i < conflictFieldValues.size(); i++) {
            String value = conflictFieldValues.get(i);
            String formattedValue = escapeValue(value);
            result = result.replace(
                    String.format(CONFLICT_FIELD_PLACEHOLDER, i),
                    "    " + formattedValue
            );
        }

        return result;
    }

    private String createValueRow(List<String> row, int conflictFieldIndex) {
        String uuid = UUID.randomUUID().toString();
        generatedUuids.add(uuid);

        if (conflictFieldIndex >= 0 && conflictFieldIndex < row.size()) {
            conflictFieldValues.add(row.get(conflictFieldIndex));
        } else {
            throw new RuntimeException(
                    String.format("Conflict field index %d is out of bounds for row with %d columns",
                            conflictFieldIndex, row.size())
            );
        }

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
        try {
            Double.parseDouble(value);
            return value;
        } catch (NumberFormatException e) {
            return String.format("'%s'", value.replace("'", "''"));
        }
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