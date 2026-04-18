/**
 *
 */
package cn.autobind.core.mapper.generater;

import cn.autobind.core.*;
import cn.autobind.core.converter.ResolvableConverter;
import cn.autobind.core.mapper.BeanMapper;


/**
 * 代码生成接口工厂{@link Generater},主要分为三种类型:
 * <ol><li>基于数组的代码生成器<li>延迟加载的代码生成<li>Mapper映射的代码生成</ol>
 * @author houqq
 * @date: 2025年10月31日
 * @see ArrayConverterGenerater
 * @see BeanMapperGenerater
 */
public class Generaters {

    public static Generater<ResolvableConverter> arrayConverterGenerater(TypeInfo targetType) {
        return new ArrayConverterGenerater(targetType);
    }

    public static Generater<BeanMapper<?>> beanMapperGenerater(TypeInfo targetType, ResolveConfig config) {
        return new BeanMapperGenerater(targetType, config);
    }
}
