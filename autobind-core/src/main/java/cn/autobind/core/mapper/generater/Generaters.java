/**
 *
 */
package cn.autobind.core.mapper.generater;

import cn.autobind.core.*;
import cn.autobind.core.bean.BeanField;
import cn.autobind.core.converter.ResolvableConverter;
import cn.autobind.core.mapper.BeanMapper;

import java.util.function.Function;


/**
 * 代码生成接口工厂{@link Generater},主要分为三种类型:
 * <ol><li>基于数组的代码生成器<li>延迟加载的代码生成<li>Mapper映射的代码生成</ol>
 * @author houqq
 * @date: 2025年10月31日
 * @see ArrayConverterGenerater
 * @see BeanMapperGenerater
 */
@Deprecated
public class Generaters {

    public static Generater<ResolvableConverter> arrayConverterGenerater(TypeInfo targetType, Class<?> sourceClass) {
        return new ArrayConverterGenerater(targetType, sourceClass);
    }

    public static Generater<BeanMapper<?>> beanMapperGenerater(TypeInfo targetType, ResolveConfig config, Class<?> sourceClass) {
        return new BeanMapperGenerater(targetType, config, sourceClass);
    }

}
