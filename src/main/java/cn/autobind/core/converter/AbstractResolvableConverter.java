/**
 *
 */
package cn.autobind.core.converter;


import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import cn.autobind.core.binder.DefaultResult;
import cn.autobind.core.Converter;
import cn.autobind.core.ResolvableConverter;
import cn.autobind.core.Result;
import cn.autobind.core.TypeWrapper;
import cn.autobind.core.config.ResolveConfig;
import cn.autobind.core.exception.ConvertException;
import cn.autobind.core.spi.ConverterProvider;
import cn.autobind.core.utils.CastUtils;
import cn.autobind.core.utils.Constants;
import cn.autobind.core.utils.TypeUtils;
import com.google.common.base.Strings;


/**
 * @ClassName: AbstractResolvableConverter
 * @Description: TODO
 * @author houqq
 * @date: 2025年6月16日
 */
public abstract class AbstractResolvableConverter implements ResolvableConverter {

    private Map<Class<?>, Map<Class<?>, InternalConverter<Object, ResolveConfig, Object>>> internalConverters = new HashMap<>();

    public AbstractResolvableConverter() {

    }

    @Override
    public <T> Result<T> convert(Object source, TypeWrapper targetType, ResolveConfig resolveConfig) {
        if (targetType == null || targetType.resolve() == null) {
            if (resolveConfig == null || resolveConfig.failFast()) {
                throw new ConvertException("convert error: target type can not be null");
            } else {
                return DefaultResult.errorResult("convert error: target type can not be null");
            }
        }
        ResolveConfig config = Optional.ofNullable(resolveConfig).orElse(ResolveConfig.defaultConfig());
        if (source == null) {
            Result<T> result;
            if (!Strings.isNullOrEmpty(config.defaultValue())) {
                result = doConvert(config.defaultValue(), targetType, config);
            } else {
                result = doConvert(source, targetType, config);
            }
            if (!result.success() && config.failFast()) {
                throw new ConvertException(String.format(Constants.CONVERT_ERROR_MSG, TypeUtils.getCanonicalName(targetType.resolve()), result.resultMsg()));
            }
            return result;
        } else {
            if (config.getCustomConverter() == null) {
                Converter<Object, T> configConverter = CastUtils.castSafe(ConverterProvider.getInstance().getSPIConverter(source.getClass(), targetType.resolve()));
                if (configConverter != null) {
                    return DefaultResult.successResult(configConverter.convert(source));
                } else {
                    Result<T> result = doConvert(source, targetType, config);
                    if (!result.success() && config.failFast()) {
                        throw new ConvertException(String.format(Constants.CONVERT_ERROR_MSG, TypeUtils.getCanonicalName(targetType.resolve()), result.resultMsg()));
                    }
                    return result;
                }
            } else {
                Converter<Object, T> customConverter = CastUtils.castSafe(config.getCustomConverter());
                return DefaultResult.successResult(customConverter.convert(source));
            }
        }
    }

    protected abstract <T> Result<T> doConvert(Object source, TypeWrapper targetType, ResolveConfig config);

    protected <S, T> void registerInternalConverter(Class<S> sourceClass, Class<T> targetClass, InternalConverter<S, ResolveConfig, T> converter) {
        if (sourceClass == null || targetClass == null || converter == null) {
            throw new IllegalArgumentException("register internal converter error, source type or target type or converter can not be null");
        }
        Map<Class<?>, InternalConverter<Object, ResolveConfig, Object>> targetMap = this.internalConverters.computeIfAbsent(sourceClass, (key) -> new HashMap<>());
        targetMap.put(targetClass, CastUtils.castSafe(converter));
    }

    protected <S, T> InternalConverter<S, ResolveConfig, T> getInternalConverter(Class<S> sourceType, Class<T> targetType) {
        if (sourceType == null || targetType == null) {
            return null;
        } else {
            return CastUtils.castSafe(Optional.ofNullable(internalConverters.get(sourceType)).orElse(new HashMap<>()).get(targetType));
        }
    }

    @FunctionalInterface
    public interface InternalConverter<S, U, T> {
        T convert(S t, U u) throws Exception;
    }

}
