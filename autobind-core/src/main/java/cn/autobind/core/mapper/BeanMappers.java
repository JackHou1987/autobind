/**
 *
 */
package cn.autobind.core.mapper;

import cn.autobind.core.ResolveConfig;
import cn.autobind.core.TypeInfo;
import cn.autobind.core.config.ResolveConfigs;
import cn.autobind.core.mapper.generater.Generaters;
import cn.autobind.core.utils.CastUtils;

import java.util.Optional;


/**
 * BeanMappers
 * @author houqq
 * @date: 2025年11月10日
 */
public class BeanMappers {

    public static <T> BeanMapper<T> getMapper(Class<?> sourceClass, TypeInfo targetType, ResolveConfig config) {
        if (targetType == null) {
            throw new IllegalStateException("get mapper error, unkown type");
        }
        ResolveConfig resolveConfig = Optional.ofNullable(config).orElse(ResolveConfigs.defaultConfig());
        if (resolveConfig.fastMode()) {
            return CastUtils.castSafe(Generaters.beanMapperGenerater(targetType, resolveConfig).generate(sourceClass));
        } else {
            return new DefaultBeanMapper<>(targetType, resolveConfig);
        }
    }
}
