package com.lxj.brandcollateral.goods.service;

import com.lxj.brandcollateral.common.api.ErrorCode;
import com.lxj.brandcollateral.common.exception.BizException;
import com.lxj.brandcollateral.goods.dto.GoodsImportResult;
import com.lxj.brandcollateral.goods.dto.GoodsSaveRequest;
import com.lxj.brandcollateral.security.LoginUser;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 物料 Excel 批量导入：模板生成与解析，解析后逐行调用 GoodsService 创建（进入待审核）。
 */
@Service
public class GoodsExcelService {

    private static final String[] HEADS = {
        "物料名称*", "模式", "使用区域", "物料标签", "物料类型(常规物料/定制物料)", "材质", "工艺",
        "宽度mm", "高度mm", "重量g", "价格*", "单位*", "起订量", "到店延长天数",
        "是否安装(是/否)", "超级会员(是/否)", "备注"
    };

    private final GoodsService goodsService;
    private final DataFormatter formatter = new DataFormatter();

    public GoodsExcelService(GoodsService goodsService) {
        this.goodsService = goodsService;
    }

    public byte[] buildTemplate() {
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("物料导入模板");
            Row head = sheet.createRow(0);
            for (int i = 0; i < HEADS.length; i++) {
                head.createCell(i).setCellValue(HEADS[i]);
                sheet.setColumnWidth(i, 16 * 256);
            }
            Row sample = sheet.createRow(1);
            String[] values = {
                "示例-超级会员海报", "店面通用物料", "入口区", "超级会员", "常规物料",
                "157g铜版纸覆哑膜", "四色印刷", "420", "570", "80", "22", "张", "1", "3",
                "否", "是", "示例行，可删除"
            };
            for (int i = 0; i < values.length; i++) {
                sample.createCell(i).setCellValue(values[i]);
            }
            wb.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new BizException(ErrorCode.INTERNAL_ERROR, "生成导入模板失败");
        }
    }

    public GoodsImportResult importExcel(MultipartFile file, LoginUser user) {
        if (file == null || file.isEmpty()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "请选择要导入的 Excel 文件");
        }
        String fileName = file.getOriginalFilename();
        String lower = fileName == null ? "" : fileName.toLowerCase();
        if (!lower.endsWith(".xlsx") && !lower.endsWith(".xls")) {
            throw new BizException(ErrorCode.BAD_REQUEST, "仅支持 .xlsx / .xls 文件");
        }

        int success = 0;
        List<String> errors = new ArrayList<>();
        try (InputStream in = file.getInputStream(); Workbook wb = WorkbookFactory.create(in)) {
            Sheet sheet = wb.getSheetAt(0);
            int last = sheet.getLastRowNum();
            for (int r = 1; r <= last; r++) {
                Row row = sheet.getRow(r);
                if (row == null) {
                    continue;
                }
                String name = cell(row, 0);
                if (!StringUtils.hasText(name)) {
                    continue;
                }
                try {
                    GoodsSaveRequest req = buildRow(row);
                    goodsService.create(req, user);
                    success++;
                } catch (Exception ex) {
                    String msg = ex.getMessage() == null ? "解析失败" : ex.getMessage();
                    errors.add("第 " + (r + 1) + " 行：" + msg);
                }
            }
        } catch (Exception e) {
            throw new BizException(ErrorCode.BAD_REQUEST, "Excel 解析失败：" + e.getMessage());
        }
        return new GoodsImportResult(success, errors.size(), errors);
    }

    private GoodsSaveRequest buildRow(Row row) {
        GoodsSaveRequest req = new GoodsSaveRequest();
        req.setName(cell(row, 0));
        req.setMode(nullable(cell(row, 1)));
        req.setArea(nullable(cell(row, 2)));
        req.setTags(nullable(cell(row, 3)));
        String type = cell(row, 4);
        req.setGoodsType(type.contains("定制") ? "custom" : "regular");
        req.setMat(nullable(cell(row, 5)));
        req.setCraft(nullable(cell(row, 6)));
        req.setWidth(intOrNull(cell(row, 7), "宽度"));
        req.setHeight(intOrNull(cell(row, 8), "高度"));
        req.setWeight(intOrNull(cell(row, 9), "重量"));
        String price = cell(row, 10);
        if (!StringUtils.hasText(price)) {
            throw new IllegalArgumentException("价格不能为空");
        }
        req.setPrice(new BigDecimal(price));
        String unit = cell(row, 11);
        if (!StringUtils.hasText(unit)) {
            throw new IllegalArgumentException("单位不能为空");
        }
        req.setUnit(unit);
        req.setMoq(decimalOrNull(cell(row, 12), "起订量"));
        req.setDays(intOrNull(cell(row, 13), "到店延长天数"));
        req.setInstall(yes(cell(row, 14)));
        req.setSuperVip(yes(cell(row, 15)));
        req.setRemark(nullable(cell(row, 16)));
        req.setChk(false);
        req.setCfile(false);
        req.setCtexts(List.of());
        return req;
    }

    private String cell(Row row, int idx) {
        Cell cell = row.getCell(idx);
        return cell == null ? "" : formatter.formatCellValue(cell).trim();
    }

    private String nullable(String value) {
        return StringUtils.hasText(value) ? value : null;
    }

    private boolean yes(String value) {
        return "是".equals(value) || "true".equalsIgnoreCase(value) || "1".equals(value);
    }

    private Integer intOrNull(String value, String field) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            return (int) Double.parseDouble(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(field + "格式不正确");
        }
    }

    private BigDecimal decimalOrNull(String value, String field) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(field + "格式不正确");
        }
    }
}
