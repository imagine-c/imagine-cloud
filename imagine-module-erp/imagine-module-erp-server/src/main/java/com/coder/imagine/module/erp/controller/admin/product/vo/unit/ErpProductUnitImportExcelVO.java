package com.coder.imagine.module.erp.controller.admin.product.vo.unit;

import com.coder.imagine.framework.excel.core.annotations.DictFormat;
import com.coder.imagine.framework.excel.core.convert.DictConvert;
import com.coder.imagine.module.system.enums.DictTypeConstants;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.fesod.sheet.annotation.ExcelProperty;

/**
 * ERP 产品单位 Excel 导入 VO
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ErpProductUnitImportExcelVO {

    @ExcelProperty("单位名称")
    private String name;

    @ExcelProperty(value = "状态", converter = DictConvert.class)
    @DictFormat(DictTypeConstants.COMMON_STATUS)
    private Integer status;

}
