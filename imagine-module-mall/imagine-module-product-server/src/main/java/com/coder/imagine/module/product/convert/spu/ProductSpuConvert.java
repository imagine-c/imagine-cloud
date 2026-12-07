package com.coder.imagine.module.product.convert.spu;

import com.coder.imagine.framework.common.util.collection.CollectionUtils;
import com.coder.imagine.framework.common.util.object.BeanUtils;
import com.coder.imagine.module.product.controller.admin.spu.vo.ProductSkuRespVO;
import com.coder.imagine.module.product.controller.admin.spu.vo.ProductSpuPageReqVO;
import com.coder.imagine.module.product.controller.admin.spu.vo.ProductSpuRespVO;
import com.coder.imagine.module.product.controller.app.spu.vo.AppProductSpuPageReqVO;
import com.coder.imagine.module.product.dal.dataobject.sku.ProductSkuDO;
import com.coder.imagine.module.product.dal.dataobject.spu.ProductSpuDO;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;
import java.util.Map;

import static com.coder.imagine.framework.common.util.collection.CollectionUtils.convertMultiMap;

/**
 * 商品 SPU Convert
 *
 * @author imagine源码
 */
@Mapper
public interface ProductSpuConvert {

    ProductSpuConvert INSTANCE = Mappers.getMapper(ProductSpuConvert.class);

    ProductSpuPageReqVO convert(AppProductSpuPageReqVO bean);

    default ProductSpuRespVO convert(ProductSpuDO spu, List<ProductSkuDO> skus) {
        ProductSpuRespVO spuVO = BeanUtils.toBean(spu, ProductSpuRespVO.class);
        spuVO.setSkus(BeanUtils.toBean(skus, ProductSkuRespVO.class));
        return spuVO;
    }

    default List<ProductSpuRespVO> convertForSpuDetailRespListVO(List<ProductSpuDO> spus, List<ProductSkuDO> skus) {
        Map<Long, List<ProductSkuDO>> skuMultiMap = convertMultiMap(skus, ProductSkuDO::getSpuId);
        return CollectionUtils.convertList(spus, spu -> convert(spu, skuMultiMap.get(spu.getId())));
    }

}
