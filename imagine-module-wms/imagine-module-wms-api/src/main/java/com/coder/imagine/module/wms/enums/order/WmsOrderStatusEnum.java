package com.coder.imagine.module.wms.enums.order;

import com.coder.imagine.framework.common.core.ArrayValuable;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * WMS 单据状态枚举
 *
 * @author imagine源码
 */
@Getter
@AllArgsConstructor
public enum WmsOrderStatusEnum implements ArrayValuable<Integer> {

    PREPARE(0, "草稿"),
    FINISHED(4, "已完成"),
    CANCELED(5, "已作废");

    public static final Integer[] ARRAYS = Arrays.stream(values()).map(WmsOrderStatusEnum::getStatus)
            .toArray(Integer[]::new);

    /**
     * 状态
     */
    private final Integer status;
    /**
     * 名称
     */
    private final String name;

    @Override
    public Integer[] array() {
        return ARRAYS;
    }

}
