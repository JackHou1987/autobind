/**
 *
 */
package cn.autobind.core.binder;

import cn.autobind.core.BeanMapper;
import cn.autobind.core.config.ResolveConfig;
import cn.autobind.core.TypeWrapper;
import cn.autobind.core.generater.Generaters;
import cn.autobind.core.utils.CastUtils;
import cn.autobind.core.utils.TypeUtils;

import java.util.HashMap;
import java.util.Optional;


/**
 * BeanMappers
 * @author houqq
 * @date: 2025年11月10日
 */
public class BeanMappers {

    public static <T> BeanMapper<T> getBeanMapper(Class<?> sourceClass, TypeWrapper targetType, ResolveConfig config) {
        if (targetType == null) {
            throw new IllegalStateException("get mapper error, unkown type");
        } else {
            ResolveConfig resolveConfig = Optional.ofNullable(config).orElse(ResolveConfig.defaultConfig());
            Class<?> targetClass = targetType.resolveOrObject();
            if (TypeUtils.isJavaBeanClass(targetClass)) {
                if (resolveConfig.fastMode()) {
                    return CastUtils.castSafe(Generaters.beanMapperGenerater(sourceClass, targetType, resolveConfig).generate());
                } else {
                    try {
                        return new DefaultBeanMapper<>(CastUtils.castSafe(targetType.resolve().newInstance()), targetType.resolveVariableContext(), resolveConfig);
                    } catch (Exception e) {
                        throw new IllegalStateException(e);
                    }
                }
            } else if (TypeUtils.isMapClass(targetClass)) {
                if (resolveConfig.fastMode()) {
                    return CastUtils.castSafe(Generaters.beanMapperGenerater(sourceClass, targetType, resolveConfig).generate());
                } else {
                    try {
                        return new DefaultBeanMapper<>(CastUtils.castSafe(TypeUtils.createMap(targetClass)), new HashMap<>(), config);
                    } catch (Exception e) {
                        throw new IllegalStateException(e);
                    }
                }
            } else {
                throw new IllegalStateException("get mapper error, target type must be java bean or map");
            }
        }
    }
}
