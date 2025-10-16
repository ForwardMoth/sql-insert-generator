package com.sql_generator;

import com.sql_generator.config.ConfigReader;
import com.sql_generator.excel.ExcelData;
import com.sql_generator.excel.ExcelProcessor;
import com.sql_generator.sql.SqlGenerator;

public class ExcelToSqlConverter {

    private static final String EXCEL_FILE_NAME = ConfigReader.getExcelFileName();

    public static void main(String[] args) {
        try {
            SqlGenerator sqlGenerator = new SqlGenerator(EXCEL_FILE_NAME);

            ExcelProcessor excelProcessor = new ExcelProcessor(EXCEL_FILE_NAME);
            ExcelData excelData = excelProcessor.processExcel();

            System.out.println("📊 Columns found: " + excelData.columns().size());
            System.out.println("📊 Rows found: " + excelData.rows().size());

            String insertStatements = sqlGenerator.generateSingleInsertStatement(excelData);
            sqlGenerator.saveToFile(insertStatements);
            System.out.println("✅ Successfully created 1 INSERT statement for " + excelData.rows().size() + " rows");
            System.out.println("💾 Result saved in:");
            System.out.println("   - migration_" + sqlGenerator.getTableName() + ".sql");

            String rollbackScript = sqlGenerator.generateRollbackScript();
            sqlGenerator.saveRollbackToFile(rollbackScript);
            System.out.println("↩️ Rollback script (UPDATE) created for " + excelData.rows().size() + " rows");
            System.out.println("💾 Result saved in:");
            System.out.println("   - rollback_" + sqlGenerator.getTableName() + ".sql");
        } catch (Exception e) {
            System.err.println("❌ Error: " + e.getMessage());
            e.printStackTrace();
        }
    }

}