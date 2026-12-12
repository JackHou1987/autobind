package cn.autobind.excel;

import cn.autobind.core.converter.Converter;
import cn.autobind.core.exception.AutoBindException;
import cn.autobind.core.utils.StringUtils;
import org.apache.poi.ss.usermodel.*;

import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.*;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/03/27
 */
public class ExcelReader implements Converter<String, List<Map<String, Object>>> {

    @Override
    public List<Map<String, Object>> convert(String path) {
        if (StringUtils.isNullOrEmpty(path)) {
            return Collections.emptyList();
        } else {
            File file = new File(path);
            if (!file.exists()) {
                return Collections.emptyList();
            } else {
                try (InputStream inputStream = Files.newInputStream(file.toPath())) {
                    try (Workbook workbook = WorkbookFactory.create(inputStream)) {
                        return readSheet(workbook.getSheetAt(0));
                    }
                } catch (Exception e) {
                    throw new AutoBindException("Failed to read excel file: " + path, e);
                }
            }
        }
    }

    private List<Map<String, Object>> readSheet(Sheet sheet) {
        if (sheet == null || sheet.getPhysicalNumberOfRows() <= 1) {
            return Collections.emptyList();
        }
        List<Map<String, Object>> result = new ArrayList<>();
        Row headerRow = sheet.getRow(0); // 第一行是列头
        for (int rowIndex = 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
            Row row = sheet.getRow(rowIndex);
            if (row == null) {
                continue;
            }
            Map<String, Object> rowMap = new HashMap<>();
            for (Cell cell : headerRow) {
                if (cell == null || cell.getCellType() != CellType.STRING) {
                    continue;
                }
                Cell cellValue = row.getCell(cell.getColumnIndex());
                if (cellValue == null) {
                    continue;
                }
                rowMap.put(cell.getStringCellValue(), parseCellValue(cellValue));
            }
            result.add(rowMap);
        }
        return result;
    }

    private Object parseCellValue(Cell cell) {
        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue();
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    return cell.getDateCellValue();
                } else {
                    return cell.getNumericCellValue();
                }
            case BOOLEAN:
                return cell.getBooleanCellValue();
            case FORMULA:
                if (cell.getCachedFormulaResultType() == CellType.STRING) {
                    return cell.getStringCellValue();
                } else {
                    return cell.getNumericCellValue();
                }
            default:
                break;
        }
        return cell.toString();
    }
}
