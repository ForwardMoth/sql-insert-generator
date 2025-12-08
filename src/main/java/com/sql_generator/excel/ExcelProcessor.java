package com.sql_generator.excel;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Processes Excel files and extracts data into ExcelData objects.
 */
public class ExcelProcessor {

    private static final String FILE_PATH_FORMAT = "files/%s";
    private static final String FILE_NOT_FOUND_MESSAGE = "Excel file not found: ";
    private static final String EMPTY_STRING = "";
    private static final int FIRST_SHEET_INDEX = 0;
    private static final int HEADER_ROW_INDEX = 0;

    private final String filePath;

    /**
     * Constructs an ExcelProcessor for the specified file.
     *
     * @param fileName the name of the Excel file
     */
    public ExcelProcessor(String fileName) {
        this.filePath = String.format(FILE_PATH_FORMAT, fileName);
    }

    /**
     * Processes the Excel file and extracts data.
     *
     * @return ExcelData containing columns and rows
     * @throws IOException if the file cannot be read or found
     */
    public ExcelData processExcel() throws IOException {
        try (InputStream inputStream = getClass().getClassLoader().getResourceAsStream(filePath)) {
            if (inputStream == null) {
                throw new IOException(FILE_NOT_FOUND_MESSAGE + filePath);
            }

            Workbook workbook = new XSSFWorkbook(inputStream);
            Sheet sheet = workbook.getSheetAt(FIRST_SHEET_INDEX);

            List<String> columns = readColumns(sheet);
            List<List<String>> rows = readRows(sheet);

            workbook.close();

            return new ExcelData(columns, rows);
        }
    }

    private List<String> readColumns(Sheet sheet) {
        List<String> columns = new ArrayList<>();
        Row headerRow = sheet.getRow(HEADER_ROW_INDEX);

        for (Cell cell : headerRow) {
            columns.add(getCellValueAsString(cell));
        }

        return columns;
    }

    private List<List<String>> readRows(Sheet sheet) {
        List<List<String>> rows = new ArrayList<>();

        for (int i = 1; i <= sheet.getLastRowNum(); i++) {
            Row dataRow = sheet.getRow(i);
            if (dataRow != null) {
                List<String> rowData = new ArrayList<>();

                for (Cell cell : dataRow) {
                    rowData.add(getCellValueAsString(cell));
                }

                rows.add(rowData);
            }
        }

        return rows;
    }

    private String getCellValueAsString(Cell cell) {
        if (cell == null) {
            return EMPTY_STRING;
        }

        String value;
        switch (cell.getCellType()) {
            case STRING:
                value = cell.getStringCellValue();
                value = value.trim();
                break;
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    value = cell.getDateCellValue().toString();
                } else {
                    double numericValue = cell.getNumericCellValue();
                    if (numericValue == Math.floor(numericValue)) {
                        value = String.valueOf((long) numericValue);
                    } else {
                        value = String.valueOf(numericValue);
                    }
                }
                break;
            case BOOLEAN:
                value = String.valueOf(cell.getBooleanCellValue());
                break;
            case FORMULA:
                value = cell.getCellFormula();
                break;
            default:
                value = EMPTY_STRING;
        }

        return value;
    }

}