package demo.utils;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public class ExcelReaderUtil {

    public static Object[][] readExcelData(String fileName) {
        File excelFile = new File(fileName);
        if (!excelFile.exists()) {
            System.out.println("Excel file not found, using default search data");
            return defaultSearchData();
        }

        try (InputStream file = new FileInputStream(excelFile);
                Workbook workbook = new XSSFWorkbook(file)) {
            System.out.println("Reading data");
            Sheet sheet = workbook.getSheetAt(0); // read the first sheet

            List<Object[]> records = new ArrayList<>();
            int rowNum = sheet.getFirstRowNum() + 1; // Skip the header row
            int totalRows = findLastNonBlankRow(sheet);

            for (int i = rowNum; i <= totalRows; i++) {
                Row row = sheet.getRow(i);
                if (row != null && !isRowBlank(row)) {
                    List<Object> columns = new ArrayList<>();
                    Cell cell = row.getCell(0, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
                    columns.add(getCellValue(cell));
                    records.add(columns.toArray());
                }
            }

            System.out.println("Here is the data: " + records.toString());
            return records.toArray(new Object[0][]);
        } catch (Exception e) {
            e.printStackTrace();
            return defaultSearchData();
        }
    }

    // Find the last non-blank row in a sheet
    public static int findLastNonBlankRow(Sheet sheet) {
        int lastNonBlankRowNum = -1;
        if (sheet != null) {
            for (int i = sheet.getFirstRowNum(); i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row != null && !isRowBlank(row)) {
                    lastNonBlankRowNum = i;
                }
            }
        }
        return lastNonBlankRowNum;
    }

    // Find the last non-blank column in a given row
    public static int findLastNonBlankColumn(Row row) {
        int lastNonBlankColumnNum = -1;
        if (row != null) {
            for (int j = row.getFirstCellNum(); j < row.getLastCellNum(); j++) {
                Cell cell = row.getCell(j, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
                if (cell != null && cell.getCellType() != CellType.BLANK) {
                    lastNonBlankColumnNum = j;
                }
            }
        }
        return lastNonBlankColumnNum;
    }

    // Helper method to determine if a row is blank
    private static boolean isRowBlank(Row row) {
        for (int cellNum = row.getFirstCellNum(); cellNum < row.getLastCellNum(); cellNum++) {
            Cell cell = row.getCell(cellNum, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
            if (cell != null && cell.getCellType() != CellType.BLANK) {
                return false;
            }
        }
        return true;
    }

    private static Object getCellValue(Cell cell) {
        if (cell == null) {
            return "";
        }
        DataFormatter formatter = new DataFormatter();
        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue();
            case NUMERIC:
                return formatter.formatCellValue(cell);
            case BOOLEAN:
                return cell.getBooleanCellValue();
            default:
                return formatter.formatCellValue(cell);
        }
    }

    private static Object[][] defaultSearchData() {
        return new Object[][] { { "Movies" }, { "Music" }, { "Games" } };
    }
}
