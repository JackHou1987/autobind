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

    /**
     * assignable 匹配缓存：外层 source 运行时类，内层 target 声明类 → 命中的 converter。
     * registerSPIConverter 注册/覆盖新转换器时整体失效，避免运行时注册后仍命中旧匹配
     */
    private static final Map<Class<?>, Map<Class<?>, Converter<?, ?>>> assignableConverterCache = new ConcurrentHashMap<>();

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
        }
        // 1. 精确匹配（原有路径，零开销）
        Converter<?, ?> exact = lookupExact(sourceClass, targetClass);
        if (exact != null) {
            return CastUtils.castSafe(exact);
        }
        // 2. assignable 匹配缓存
        Map<Class<?>, Converter<?, ?>> cachedTargets = assignableConverterCache.get(sourceClass);
        if (cachedTargets != null) {
            return CastUtils.castSafe(cachedTargets.get(targetClass));
        }
        // 3. source 侧 assignable 回溯（最具体注册键优先），target 保持精确：
        //    注册键常为声明类型而运行时实例常为其子类（如 Integer 源命中注册键 Number）；
        //    target 侧不回溯——converter 返回类型无法保证是 target 子类，
        //    注册返回 Number 而目标为 Integer 时写入字段必抛 ClassCastException
        Class<?> mostSpecificSource = findMostSpecificSource(sourceClass);
        if (mostSpecificSource == null) {
            return null;
        }
        Map<Class<?>, Converter<?, ?>> targetMap = converterMap.get(mostSpecificSource);
        if (MapUtils.isEmpty(targetMap)) {
            return null;
        }
        Converter<?, ?> matched = targetMap.get(targetClass);
        if (matched != null) {
            assignableConverterCache.computeIfAbsent(sourceClass, (key) -> new ConcurrentHashMap<>()).put(targetClass, matched);
        }
        return CastUtils.castSafe(matched);
    }

    private Converter<?, ?> lookupExact(Class<?> sourceClass, Class<?> targetClass) {
        Map<Class<?>, Converter<?, ?>> targetConverterMap = converterMap.get(sourceClass);
        if (MapUtils.isEmpty(targetConverterMap)) {
            return null;
        }
        return targetConverterMap.get(targetClass);
    }

    /**
     * 查找 sourceClass 命中的最具体注册键：
     * registered 是 best 的子类（best.isAssignableFrom(registered)）时覆盖；
     * 兄弟关系互不 assignable，保持首个命中（SPI 注册量级小，遍历成本可忽略）
     */
    private Class<?> findMostSpecificSource(Class<?> sourceClass) {
        Class<?> best = null;
        for (Class<?> registered : converterMap.keySet()) {
            if (registered.isAssignableFrom(sourceClass) && (best == null || best.isAssignableFrom(registered))) {
                best = registered;
            }
        }
        return best;
    }

    public <S, T> Converter<S, T> registerSPIConverter(Class<S> sourceClass, Class<T> targetClass, Converter<S, T> converter) {
        if (sourceClass == null || targetClass == null) {
            throw new IllegalArgumentException("register converter fail: sourceClass and targetClass must not be null");
        }
        if (converter == null) {
            throw new IllegalArgumentException("register converter fail: converter must not be null");
        }
        converterMap.computeIfAbsent(sourceClass, (key) -> new ConcurrentHashMap<>()).put(targetClass, converter);
        assignableConverterCache.clear();
        return converter;
    }

    public static ConverterProvider getInstance() {
        return converterProvider;
    }

}
