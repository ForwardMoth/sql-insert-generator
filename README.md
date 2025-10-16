# SQL Generator from Excel

A Java application that converts Excel files into SQL INSERT statements with corresponding rollback scripts.

## 📋 Overview

This tool automatically generates:
- **Migration files** - SQL INSERT statements for bulk data insertion
- **Rollback files** - SQL UPDATE statements to mark inserted records as inactive

## 🚀 Features

- 📊 Reads data from Excel (.xlsx) files
- 🗃️ Generates optimized SQL INSERT statements
- 🔄 Creates rollback scripts with UUID-based tracking
- 🎯 Automatic UUID generation for each record
- 📁 Organized file structure for migrations
- ⚙️ Environment-based configuration

## 📁 Project Structure

```
src/main/resources/
├── .env                    # Environment variables
├── files/                  # Excel files to process
│   └── table_name.xlsx    # Excel file (must match table name)
└── migrations/            # Generated SQL files
    ├── migration_table_name.sql
    └── rollback_table_name.sql
```

## 🛠️ Setup

### Prerequisites
- Java 17 or higher
- Maven 3.6+

### Installation

1. **Clone the repository**
   ```bash
   git clone <repository-url>
   cd sql-generator
   ```

2. **Configure environment**
   Create `src/main/resources/.env` file:
   ```env
   EXCEL_FILE_NAME=your_table_name.xlsx
   ```

3. **Add Excel files**
    - Place your Excel files in `src/main/resources/files/` directory
    - **Important**: The Excel file name (without .xlsx extension) must match your database table name

   Example:
    - File: `users.xlsx` → Table: `users`
    - File: `products.xlsx` → Table: `products`

4. **Build the project**
   ```bash
   mvn clean compile
   ```

## 🎯 Usage

### Running the Application

```bash
mvn exec:java -Dexec.mainClass="com.sql_generator.ExcelToSqlConverter"
```

### Output Files

The application generates two SQL files in `src/main/resources/migrations/`:

**Migration File** (`migration_[table_name].sql`):
```sql
INSERT INTO table_name (uuid, column1, column2, column3) VALUES
('uuid-1', 'value1', 'value2', 'value3'),
('uuid-2', 'value4', 'value5', 'value6');
```

**Rollback File** (`rollback_[table_name].sql`):
```sql
UPDATE table_name
SET actual = false, updated = NOW()
WHERE uuid IN (
    'uuid-1',
    'uuid-2'
);
```

## 📊 Excel File Requirements

- **File naming**: Excel file name must match the target database table name
    - Example: For `users` table → file must be named `users.xlsx`
- First row must contain column headers
- Supported data types: String, Numeric, Boolean, Date, Formulas
- File must be in `.xlsx` format
- Place files in `src/main/resources/files/` directory

## ⚙️ Configuration

### Environment Variables

| Variable | Description | Required | Example |
|----------|-------------|----------|---------|
| `EXCEL_FILE_NAME` | Name of Excel file to process | Yes | `users.xlsx` |

### Application Properties

The application uses the following default paths:
- Excel files: `src/main/resources/files/`
- Output directory: `src/main/resources/migrations/`

### Code Structure

```
src/main/java/com/sql_generator/
├── config/
│   └── ConfigReader.java      # Environment configuration
├── excel/
│   ├── ExcelData.java         # Data container (record)
│   └── ExcelProcessor.java    # Excel file processor
├── sql/
│   └── SqlGenerator.java      # SQL statement generator
└── ExcelToSqlConverter.java   # Main application class
```

## 💡 Example Workflow

1. **Prepare Excel file** named after your table (e.g., `products.xlsx`)
2. **Set environment variable** in `.env`:
   ```env
   EXCEL_FILE_NAME=products.xlsx
   ```
3. **Run application**:
   ```bash
   mvn exec:java -Dexec.mainClass="com.sql_generator.ExcelToSqlConverter"
   ```
4. **Output**:
   ```
   📊 Found columns: 5
   📊 Found rows: 100
   ✅ Successfully created 1 INSERT statement for 100 rows
   💾 Result saved in:
      - migration_products.sql
   ↩️ Created rollback script (UPDATE) for 100 rows
   💾 Result saved in:
      - rollback_products.sql
   ```

## 📝 License

This project is licensed under the MIT License.

## 🐛 Troubleshooting

### Common Issues

**Excel file not found**
- Verify file exists in `src/main/resources/files/`
- Check `EXCEL_FILE_NAME` in `.env` matches exactly

**Table name mismatch**
- Ensure Excel file name (without extension) matches your database table name
- Example: For `customer_data` table → file must be `customer_data.xlsx`

**Environment variable not set**
- Ensure `.env` file exists in `src/main/resources/`
- Verify variable name is `EXCEL_FILE_NAME`

**No migrations generated**
- Check Excel file format (must be .xlsx)
- Verify first row contains column headers

## 📞 Support

For issues and questions, please create an issue in the project repository.