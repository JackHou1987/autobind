/**
 *
 */
package cn.autobind.core.converter;


import java.util.HashMap;
import java.util.Map;

import cn.autobind.core.*;
import cn.autobind.core.config.ResolveConfigs;
import cn.autobind.core.result.DefaultResult;
import cn.autobind.core.exception.ConvertException;
import cn.autobind.core.result.Result;
import cn.autobind.core.converter.spi.ConverterProvider;
import cn.autobind.core.utils.CastUtils;
import cn.autobind.core.utils.Constants;
import cn.autobind.core.utils.TypeUtils;
import cn.autobind.core.utils.StringUtils;


/**
 * @ClassName: AbstractResolvableConverter
 * @Description: TODO
 * @author houqq
 * @date: 2025年6月16日
 */
public abstract class AbstractResolvableConverter implements ResolvableConverter {

    private final Map<Class<?>, Map<Class<?>, ConfigurableConverter<Object, Object>>> configurableConverters = new HashMap<>();

    public AbstractResolvableConverter() {

    }

    @Override
    public <T> Result<T> convert(Object source, TypeInfo targetType, ResolveConfig resolveConfig) {
        if (targetType == null || targetType.resolve() == null) {
            if (resolveConfig == null || resolveConfig.failFast()) {
                throw new ConvertException("convert error: target type can not be null");
            } else {
                return DefaultResult.errorResult("convert error: target type can not be null");
            }
        }
        ResolveConfig config = resolveConfig != null ? resolveConfig : ResolveConfigs.defaultConfig();
        if (source == null) {
            Result<T> result;
            if (!StringUtils.isNullOrEmpty(config.defaultValue())) {
                result = doConvert(config.defaultValue(), targetType, config);
            } else {
                result = doConvert(source, targetType, config);
            }
            return compatible(result, config, targetType);
        } else {
            if (config.customConverter() == null) {
                Converter<Object, T> converter = CastUtils.castSafe(ConverterProvider.getInstance().getSPIConverter(source.getClass(), targetType.resolve()));
                if (converter != null) {
                    return DefaultResult.successResult(converter.convert(source));
                } else {
                    Result<T> result = doConvert(source, targetType, config);
                    return compatible(result, config, targetType);
                }
            } else {
                Converter<Object, T> customConverter = CastUtils.castSafe(config.customConverter());
                return DefaultResult.successResult(customConverter.convert(source));
            }
        }
    }

    /**
     * 转换成功时直接返回原结果，避免每次转换都包装一层 Result 并拼接错误信息；
     * 失败时保持与原 CompatibleResult 一致的语义：failFast 抛格式化异常，否则原样返回错误结果
     */
    private <T> Result<T> compatible(Result<T> result, ResolveConfig config, TypeInfo targetType) {
        if (result.success()) {
            return result;
        }
        if (config.failFast()) {
            throw new ConvertException(String.format(Constants.CONVERT_ERROR_MSG, TypeUtils.getCanonicalName(targetType.resolve()), result.resultMsg()));
        }
        return result;
    }

    protected abstract <T> Result<T> doConvert(Object source, TypeInfo targetType, ResolveConfig config);

    protected <S, T> void registerConfigurableConverter(Class<S> sourceClass, Class<T> targetClass, ConfigurableConverter<S, T> converter) {
        if (sourceClass == null || targetClass == null || converter == null) {
            throw new IllegalArgumentException("register internal converter error, source type or target type or converter can not be null");
        }
        Map<Class<?>, ConfigurableConverter<Object, Object>> targetMap = this.configurableConverters.computeIfAbsent(sourceClass, (key) -> new HashMap<>());
        targetMap.put(targetClass, CastUtils.castSafe(converter));
    }

    protected <S, T> ConfigurableConverter<S, T> getConfigurableConverter(Class<S> sourceType, Class<T> targetType) {
        if (sourceType == null || targetType == null) {
            return null;
        }
        ConfigurableConverter<Object, Object> converter = lookupConfigurableConverter(sourceType, targetType);
        if (converter != null) {
            return CastUtils.castSafe(converter);
        }
        // 精确匹配未命中时沿父类链向上查找：
        // 注册键常为声明类型（如 Calendar.class），而运行时实例常为其子类（如 GregorianCalendar），
        // 直接按运行时类查找会漏掉已注册的父类转换器
        for (Class<?> current = sourceType.getSuperclass(); current != null; current = current.getSuperclass()) {
            ConfigurableConverter<Object, Object> found = lookupConfigurableConverter(current, targetType);
            if (found != null) {
                return CastUtils.castSafe(found);
            }
        }
        return null;
    }

    private ConfigurableConverter<Object, Object> lookupConfigurableConverter(Class<?> sourceClass, Class<?> targetType) {
        Map<Class<?>, ConfigurableConverter<Object, Object>> sourceMap = configurableConverters.get(sourceClass);
        if (sourceMap == null) {
            return null;
        }
        return sourceMap.get(targetType);
    }

}
