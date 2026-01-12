/**
 *
 */
package cn.autobind.core.generater;

import cn.autobind.core.BeanMapper;
import cn.autobind.core.Generater;
import cn.autobind.core.ResolvableConverter;
import cn.autobind.core.TypeWrapper;
import cn.autobind.core.config.ResolveConfig;

import java.util.function.Supplier;


/**
 * 代码生成接口工厂{@link Generater},主要分为三种类型:
 * <ol><li>基于数组的代码生成器<li>延迟加载的代码生成<li>Mapper映射的代码生成</ol>
 * @author houqq
 * @date: 2025年10月31日
 * @see ArrayConverterGenerater
 * @see LazyLoadProxyGenerater
 * @see BeanMapperGenerater
 */
public class Generaters {

    public static Generater<ResolvableConverter> arrayConverterGenerater(Class<?> sourceClass, TypeWrapper targetType) {
        return new ArrayConverterGenerater(sourceClass, targetType);
    }

    public static Generater<Object> lazyLoadProxyGenerater(Class<?> targetClass, Supplier<?> supplier) {
        return new LazyLoadProxyGenerater(targetClass, supplier);
    }

    public static Generater<BeanMapper<?>> beanMapperGenerater(Class<?> sourceClass, TypeWrapper targetType, ResolveConfig config) {
        return new BeanMapperGenerater(sourceClass, targetType, config);
    }
}
