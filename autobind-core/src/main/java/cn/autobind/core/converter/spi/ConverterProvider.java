/**
 *
 */
package cn.autobind.core.converter.spi;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import cn.autobind.core.TypeInfo;
import cn.autobind.core.type.Types;
import cn.autobind.core.converter.Converter;
import cn.autobind.core.utils.CastUtils;
import cn.autobind.core.utils.ServiceLoaderUtils;
import org.apache.commons.collections4.MapUtils;


/**
 *  加载SPI converter
 * @author houqq
 * @date: 2025年10月21日
 */
public class ConverterProvider {

    private static final ConverterProvider converterProvider = new ConverterProvider();

    /**
     * outerkey -> source class innerkey -> target class innvervalue-> converter
     */
    private static final Map<Class<?>, Map<Class<?>, Converter<?, ?>>> converterMap = new ConcurrentHashMap<>();

    private ConverterProvider() {
    }

    static {
        ServiceLoaderUtils.loadClass(Converter.class).forEach(converter -> {
            TypeInfo typeWrapper = Types.getType(converter.getClass());
            Class<?> sourceClass = typeWrapper.getGeneric(0).resolveOrObject();
            Class<?> targetClass = typeWrapper.getGeneric(1).resolveOrObject();
            Map<Class<?>, Converter<?, ?>> targetConverterMap = converterMap.computeIfAbsent(sourceClass, (key) -> new ConcurrentHashMap<>());
            targetConverterMap.computeIfAbsent(targetClass, (key) -> converter);
        });
    }

    public <S, T> Converter<S, T> getSPIConverter(Class<S> sourceClass, Class<T> targetClass) {
        if (sourceClass == null || targetClass == null) {
            return null;
        } else {
            Map<Class<?>, Converter<?, ?>> targetConverterMap = converterMap.get(sourceClass);
            if (MapUtils.isEmpty(targetConverterMap)) {
                return null;
            } else {
                return CastUtils.castSafe(targetConverterMap.get(targetClass));
            }
        }
    }

    public <S, T> Converter<S, T> registerSPIConverter(Class<S> sourceClass, Class<T> targetClass, Converter<S, T> converter) {
        if (sourceClass == null || targetClass == null) {
            throw new IllegalArgumentException("register converter fail: sourceClass and targetClass must not be null");
        }
        if (converter == null) {
            throw new IllegalArgumentException("register converter fail: converter must not be null");
        }
        converterMap.computeIfAbsent(sourceClass, (key) -> new ConcurrentHashMap<>()).put(targetClass, converter);
        return converter;
    }

    public static ConverterProvider getInstance() {
        return converterProvider;
    }

}
