package org.proje2.prolab2proje2;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.*;

public class Launcher {
    public static void main(String[] args) throws Exception {
        String path = "MarketSalesKocaeli.xlsx";
        try (InputStream is = new FileInputStream(path);
             Workbook wb = new XSSFWorkbook(is)) {
            Sheet sheet = wb.getSheetAt(0);
            System.out.println("=== BAŞLIK SATIRI ===");
            Row header = sheet.getRow(0);
            if (header != null) {
                for (Cell cell : header) {
                    System.out.println("  Sütun " + cell.getColumnIndex() + ": " + cell.getStringCellValue());
                }
            }
            System.out.println("\n=== VERİ SATIRI ÖRNEĞİ (veri olan ilk 3 satır) ===");
            int count = 0;
            for (Row row : sheet) {
                if (row.getRowNum() == 0) continue;
                // boş olmayan satır bul
                Cell firstCell = row.getCell(0);
                if (firstCell == null || firstCell.getCellType() == CellType.BLANK) continue;
                printRow(row);
                if (++count >= 3) break;
            }
            System.out.println("\nToplam satır sayısı: " + sheet.getLastRowNum());
        }
    }

    static void printRow(Row row) {
        System.out.print("  Satır " + row.getRowNum() + ": ");
        for (int i = 0; i <= 17; i++) {
            Cell cell = row.getCell(i);
            if (cell == null) { System.out.print("[NULL] "); continue; }
            switch (cell.getCellType()) {
                case STRING  -> System.out.print("[" + i + "]\"" + cell.getStringCellValue() + "\" ");
                case NUMERIC -> System.out.print("[" + i + "]" + cell.getNumericCellValue() + " ");
                case BLANK   -> System.out.print("[" + i + "]BOSH ");
                default      -> System.out.print("[" + i + "]? ");
            }
        }
        System.out.println();
    }
}
