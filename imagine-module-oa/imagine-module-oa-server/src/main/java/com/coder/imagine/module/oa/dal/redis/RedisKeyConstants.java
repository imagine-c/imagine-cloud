package com.coder.imagine.module.oa.dal.redis;

/**
 * OA Redis Key 枚举类
 *
 * @author imagine源码
 */
public interface RedisKeyConstants {

    /**
     * 序号的缓存
     *
     * KEY 格式：oa:seq_no:{prefix}
     * VALUE 数据格式：编号自增
     */
    String NO = "oa:seq_no:";

}
