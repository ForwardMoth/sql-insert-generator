package com.sql_generator.excel;

import java.util.List;

/**
 * Represents data extracted from an Excel file.
 */
public record ExcelData(List<String> columns, List<List<String>> rows) {

}