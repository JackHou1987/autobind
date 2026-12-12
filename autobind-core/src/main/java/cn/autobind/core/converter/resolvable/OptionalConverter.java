package cn.autobind.core.converter.resolvable;

import cn.autobind.core.ResolveConfig;
import cn.autobind.core.TypeInfo;
import cn.autobind.core.converter.AbstractResolvableConverter;
import cn.autobind.core.converter.ResolvableConverter;
import cn.autobind.core.converter.ResolvableConverters;
import cn.autobind.core.result.DefaultResult;
import cn.autobind.core.result.Result;
import cn.autobind.core.type.ClassType;
import cn.autobind.core.type.Types;
import cn.autobind.core.utils.CastUtils;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.WildcardType;
import java.util.Optional;


/**
 * Optional 家族转换器，覆盖 java.util.Optional 的完整转换矩阵：
 * <ol>
 * <li>任意源 → Optional&lt;T&gt;：T 显式可解析时按元素类型转换并包装，否则透传；
 * 无泛型信息（裸 Optional.class）时源透传；null 源 → Optional.empty</li>
 * <li>Optional 源 → 目标类型：解包后按目标类型转换（标量/bean/Optional 目标均适用），
 * empty 源 → null（包装类型）或 0（基本类型），与目标类型感知转换器对 null 源的语义一致</li>
 * <li>Optional 源 → Optional 目标：解包后按目标元素类型转换，保持容器语义；
 * empty 源 → Optional.empty</li>
 * </ol>
 * 元素类型解析兼容三种 TypeInfo 形态：TypeReference 匿名类（从泛型父接口解析）、
 * bean 字段（ResolvableType.forField 直接携带字段泛型）、裸 Class（元素类型不可解析，透传）。
 *
 * @author houqq
 * @version 1.0.0
 */
public class OptionalConverter extends AbstractResolvableConverter {

    public static OptionalConverter instance = new OptionalConverter();

    private OptionalConverter() {

    }

    @Override
    public <T> Result<T> convert(Object source, TypeInfo targetType, ResolveConfig config) {
        // 本转换器只处理目标类型为 Optional 的场景（注册表按目标类型查表），
        // 覆盖 convert 而非 doConvert，避免 SPI 命中时绕过 Optional 语义。
        // 源是否为 Optional 决定是否需要解包：
        // Optional 源 → 解包后按目标元素类型转换；非 Optional 源 → 直接按元素类型转换包装
        if (source instanceof Optional) {
            Optional<?> sourceOptional = CastUtils.castSafe(source);
            if (!sourceOptional.isPresent()) {
                // empty 源 → Optional.empty，保持容器语义
                return DefaultResult.successResult(CastUtils.castSafe(Optional.empty()));
            }
            Result<Object> elementResult = convertElement(sourceOptional.get(), targetType, config);
            if (!elementResult.success()) {
                return CastUtils.castSafe(compatibleError(elementResult, config, targetType));
            }
            return DefaultResult.successResult(CastUtils.castSafe(elementResult.instance()));
        }
        if (source == null) {
            return DefaultResult.successResult(CastUtils.castSafe(Optional.empty()));
        }
        Result<Object> elementResult = convertElement(source, targetType, config);
        if (!elementResult.success()) {
            return CastUtils.castSafe(compatibleError(elementResult, config, targetType));
        }
        return DefaultResult.successResult(CastUtils.castSafe(elementResult.instance()));
    }

    @Override
    protected <T> Result<T> doConvert(Object source, TypeInfo targetType, ResolveConfig config) {
        // convert 已覆盖全部 Optional 语义，此方法不可达
        return DefaultResult.successResult(CastUtils.castSafe(source));
    }

    /**
     * 失败语义与基类 compatible 一致：failFast 抛格式化异常，否则原样返回错误结果，
     * 由上层（bean 字段计划/直接路径）记录首个字段错误并跳过该字段
     */
    private Result<?> compatibleError(Result<?> result, ResolveConfig config, TypeInfo targetType) {
        if (config != null && config.failFast()) {
            throw new cn.autobind.core.exception.ConvertException(String.format(
                    cn.autobind.core.utils.Constants.CONVERT_ERROR_MSG,
                    cn.autobind.core.utils.TypeUtils.getCanonicalName(
                            targetType == null ? null : targetType.resolve()),
                    result == null ? "can not convert source to target" : result.resultMsg()));
        }
        return result == null ? DefaultResult.errorResult("can not convert source to target") : result;
    }

    /**
     * 按目标元素类型转换源值并包装为 Optional。
     * 元素类型显式可解析时走类型感知转换器，否则透传；
     * 目标为裸 Optional.class 时元素类型不可解析，直接透传。
     * 元素转换失败时返回错误 Result（不抛异常），由调用方按 failFast 语义处理。
     */
    private Result<Object> convertElement(Object source, TypeInfo targetType, ResolveConfig config) {
        TypeInfo elementType = resolveElementType(targetType);
        if (elementType == null || elementType.emptyType() || elementType.resolve() == null
                || elementType.resolve() == Object.class) {
            return DefaultResult.successResult(Optional.ofNullable(source));
        }
        ResolvableConverter converter = ResolvableConverters.getConverter(elementType.resolve());
        if (converter == null) {
            return DefaultResult.successResult(Optional.ofNullable(source));
        }
        Result<Object> result = converter.convert(source, elementType, config);
        if (result == null || !result.success()) {
            return DefaultResult.errorResult(result == null ? "can not convert source to target" : result.resultMsg());
        }
        return DefaultResult.successResult(Optional.ofNullable(result.instance()));
    }

    /**
     * 解析目标 Optional 的元素类型。
     * <ol>
     * <li>getGeneric(0) 直接解析出具体类（bean 字段等场景）：直接使用</li>
     * <li>getGeneric(0) 为 TypeVariable/通配符（TypeReference 匿名类场景）：
     * 先解析变量上下文，仍不可解析时从匿名类泛型父接口 Optional&lt;T&gt; 中解析</li>
     * <li>均不可解析时返回 null，调用方走透传</li>
     * </ol>
     */
    private TypeInfo resolveElementType(TypeInfo targetType) {
        if (targetType == null) {
            return null;
        }
        try {
            TypeInfo generic = targetType.getGeneric(0);
            if (generic != null && !generic.emptyType() && generic.resolve() != null
                    && generic.resolve() != Object.class) {
                return generic;
            }
            if (generic != null && !generic.emptyType() && generic.getType() != null) {
                if (generic.getType() instanceof TypeVariable) {
                    // 泛型变量：尝试从变量上下文解析（bean 字段泛型上下文场景）
                    TypeInfo resolved = Types.getAndResolveGenericType(targetType, 0);
                    if (resolved != null && !resolved.emptyType() && resolved.resolve() != null
                            && resolved.resolve() != Object.class) {
                        return resolved;
                    }
                    // 变量上下文解析失败：从泛型父接口解析（TypeReference 匿名类场景）
                    return resolveFromGenericSuper(targetType);
                }
                if (generic.getType() instanceof WildcardType) {
                    Type[] bounds = ((WildcardType) generic.getType()).getLowerBounds();
                    if (bounds.length > 0 && bounds[0] instanceof Class) {
                        return new ClassType((Class<?>) bounds[0]);
                    }
                    Type[] upperBounds = ((WildcardType) generic.getType()).getUpperBounds();
                    if (upperBounds.length > 0 && upperBounds[0] instanceof Class
                            && upperBounds[0] != Object.class) {
                        return new ClassType((Class<?>) upperBounds[0]);
                    }
                }
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 沿泛型父接口解析元素类型：适用于 targetType 为 TypeReference 匿名类，
     * 其直接泛型父接口为 Optional&lt;T&gt; 的场景
     */
    private TypeInfo resolveFromGenericSuper(TypeInfo targetType) {
        try {
            Class<?> clazz = targetType.resolve();
            if (clazz == null) {
                return null;
            }
            for (Type iface : clazz.getGenericInterfaces()) {
                if (iface instanceof ParameterizedType
                        && ((ParameterizedType) iface).getRawType() == Optional.class) {
                    Type arg = ((ParameterizedType) iface).getActualTypeArguments()[0];
                    if (arg instanceof Class && arg != Object.class) {
                        return new ClassType((Class<?>) arg);
                    }
                    if (arg instanceof ParameterizedType && ((ParameterizedType) arg).getRawType() instanceof Class) {
                        return new ClassType((Class<?>) ((ParameterizedType) arg).getRawType());
                    }
                }
            }
        } catch (Exception e) {
            // 忽略：返回 null 走透传
        }
        return null;
    }

}