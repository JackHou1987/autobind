package cn.autobind.core.converter.registry;

import cn.autobind.core.converter.ConfigurableConverter;
import cn.autobind.core.utils.CastUtils;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/01/12
 */
public class ConverterRegistry {

    private static final Map<Class<?>, Map<Class<?>, ConfigurableConverter<?, ?>>> configurableConverters = new ConcurrentHashMap<>();

    public static <S, T> void registerConverter(Class<S> sourceClass, Class<T> targetClass, ConfigurableConverter<S, T> converter) {
        if (sourceClass == null || targetClass == null || converter == null) {
            throw new IllegalArgumentException("register internal converter error, source type or target type or converter can not be null");
        }
        Map<Class<?>, ConfigurableConverter<?, ?>> targetMap = configurableConverters.computeIfAbsent(sourceClass, (key) -> new HashMap<>());
        targetMap.put(targetClass, CastUtils.castSafe(converter));
    }

    public static <S, T> ConfigurableConverter<S, T> getConverter(Class<S> sourceType, Class<T> targetType) {
        if (sourceType == null || targetType == null) {
            return null;
        } else {
            return CastUtils.castSafe(Optional.ofNullable(configurableConverters.get(sourceType)).orElse(new HashMap<>()).get(targetType));
        }
    }
}
