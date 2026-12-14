package cn.autobind.core.type;

import java.lang.reflect.Array;
import java.lang.reflect.GenericArrayType;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.WildcardType;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * 纯 JDK 反射泛型解析器：替代 Spring ResolvableType 的最小内核。
 * <p>核心能力：</p>
 * <ul>
 * <li>{@link #resolve}：Type → Class（变量按上下文替换，解析不出返回 null）</li>
 * <li>{@link #resolveActual}：变量替换后的实际 Type（支持参数化类型逐层传递）</li>
 * <li>{@link #findSuperclassGeneric}：沿 impl 继承链（泛型父类/接口）解析 base 的泛型声明，
 *     多级泛型链逐层变量绑定（Impl&gt;Middle&gt;Base 场景）</li>
 * <li>{@link #buildContext}：由参数化声明构建变量名 → 实参绑定</li>
 * </ul>
 *
 * @author houqq
 * @version 1.0.0
 */
public final class GenericTypes {

    private GenericTypes() {
    }

    /**
     * 解析 Type 为 Class：
     * Class 直接返回；ParameterizedType 返回 raw；TypeVariable 按上下文递归替换；
     * WildcardType 取上界递归；GenericArrayType 构建数组类；解析不出返回 null
     */
    public static Class<?> resolve(Type type, Map<String, Type> context) {
        if (type == null) {
            return null;
        }
        if (type instanceof Class) {
            return (Class<?>) type;
        }
        if (type instanceof ParameterizedType) {
            Type raw = ((ParameterizedType) type).getRawType();
            return raw instanceof Class ? (Class<?>) raw : null;
        }
        if (type instanceof TypeVariable) {
            Type actual = lookupVariable((TypeVariable<?>) type, context);
            return actual != null ? resolve(actual, context) : null;
        }
        if (type instanceof WildcardType) {
            Type[] upperBounds = ((WildcardType) type).getUpperBounds();
            return upperBounds.length > 0 ? resolve(upperBounds[0], context) : null;
        }
        if (type instanceof GenericArrayType) {
            Type component = resolveActual(((GenericArrayType) type).getGenericComponentType(), context);
            Class<?> componentClass = component instanceof Class ? (Class<?>) component : resolve(component, context);
            return componentClass != null ? Array.newInstance(componentClass, 1).getClass() : null;
        }
        return null;
    }

    /**
     * 变量替换后的实际 Type（不收敛为 Class）：
     * TypeVariable 按上下文递归替换（解析不出保持原变量，上层兜底）；
     * 其余 Type 原样返回
     */
    public static Type resolveActual(Type type, Map<String, Type> context) {
        if (!(type instanceof TypeVariable)) {
            return type;
        }
        Type actual = lookupVariable((TypeVariable<?>) type, context);
        // 防自引用（T 绑定为 T 自身）与解析不出场景
        if (actual == null || actual.equals(type)) {
            return type;
        }
        return resolveActual(actual, context);
    }

    private static Type lookupVariable(TypeVariable<?> variable, Map<String, Type> context) {
        if (context == null || context.isEmpty()) {
            return null;
        }
        Type actual = context.get(variable.getName());
        if (actual == null) {
            actual = context.get(variable.getTypeName());
        }
        return actual;
    }

    /**
     * 沿 implClass 的继承链（泛型父类 + 泛型接口）查找 raw 为 baseClass 的泛型声明：
     * 多级泛型链逐层构建变量绑定（Impl&gt;Middle&gt;Base 的 Base 实参按 Middle 层绑定解析）；
     * 找不到泛型声明时返回 baseClass 本身
     */
    public static Type findSuperclassGeneric(Class<?> baseClass, Class<?> implClass) {
        if (baseClass == null || implClass == null || baseClass == implClass) {
            return baseClass;
        }
        // 接口链（impl 直接实现的泛型接口）
        for (Type interfaceType : implClass.getGenericInterfaces()) {
            Type matched = matchInherited(baseClass, interfaceType, Collections.emptyMap());
            if (matched != null) {
                return matched;
            }
        }
        // 父类链
        Type matched = matchInherited(baseClass, implClass.getGenericSuperclass(), Collections.emptyMap());
        return matched != null ? matched : baseClass;
    }

    /**
     * 在声明 Type（父类或接口）上匹配 baseClass：
     * raw 匹配返回实参已按上层绑定解析的参数化声明；未匹配则沿其继承链继续递归；
     * 完全无泛型继承返回 baseClass 标记（非 null 的 Class 值）
     */
    private static Type matchInherited(Class<?> baseClass, Type declaration, Map<String, Type> bindings) {
        if (declaration == null || declaration == Object.class) {
            return null;
        }
        if (declaration == baseClass) {
            return baseClass;
        }
        if (!(declaration instanceof ParameterizedType)) {
            if (declaration instanceof Class) {
                // 非泛型父类：raw 匹配即无泛型绑定，返回 baseClass 本身
                if (declaration == baseClass) {
                    return baseClass;
                }
                // 继续沿该类的继承链上溯
                Class<?> raw = (Class<?>) declaration;
                for (Type interfaceType : raw.getGenericInterfaces()) {
                    Type matched = matchInherited(baseClass, interfaceType, bindings);
                    if (matched != null) {
                        return matched;
                    }
                }
                return matchInherited(baseClass, raw.getGenericSuperclass(), bindings);
            }
            return null;
        }
        ParameterizedType parameterized = (ParameterizedType) declaration;
        Class<?> raw = (Class<?>) parameterized.getRawType();
        if (raw == baseClass) {
            // 命中：实参按上层绑定解析为不可变声明
            Type[] arguments = parameterized.getActualTypeArguments();
            Type[] resolved = new Type[arguments.length];
            for (int i = 0; i < arguments.length; i++) {
                resolved[i] = resolveActual(arguments[i], bindings);
            }
            return resolvedParameterizedType(parameterized, resolved);
        }
        // 未命中：构建本层绑定，沿 raw 的父类与接口继续上溯
        Map<String, Type> nextBindings = buildContext(parameterized);
        // 本层实参按上层绑定解析后绑定到本层变量
        TypeVariable<?>[] typeParameters = raw.getTypeParameters();
        Type[] arguments = parameterized.getActualTypeArguments();
        for (int i = 0; i < typeParameters.length && i < arguments.length; i++) {
            nextBindings.put(typeParameters[i].getName(), resolveActual(arguments[i], bindings));
        }
        for (Type interfaceType : raw.getGenericInterfaces()) {
            Type matched = matchInherited(baseClass, interfaceType, nextBindings);
            if (matched != null) {
                return matched;
            }
        }
        return matchInherited(baseClass, raw.getGenericSuperclass(), nextBindings);
    }

    /**
     * 构建参数化声明的变量绑定：raw 声明的类型参数名 → 实参
     */
    public static Map<String, Type> buildContext(ParameterizedType parameterized) {
        Type raw = parameterized.getRawType();
        if (!(raw instanceof Class)) {
            return Collections.emptyMap();
        }
        TypeVariable<?>[] typeParameters = ((Class<?>) raw).getTypeParameters();
        Type[] arguments = parameterized.getActualTypeArguments();
        if (typeParameters.length == 0 || arguments.length == 0) {
            return Collections.emptyMap();
        }
        Map<String, Type> context = new HashMap<>(typeParameters.length * 2);
        for (int i = 0; i < typeParameters.length && i < arguments.length; i++) {
            context.put(typeParameters[i].getName(), arguments[i]);
        }
        return context;
    }

    /**
     * 数组组件类型：数组类返回组件；泛型数组返回变量解析后的组件；非数组返回 null
     */
    public static Type componentType(Type type, Map<String, Type> context) {
        if (type instanceof Class) {
            Class<?> clazz = (Class<?>) type;
            return clazz.isArray() ? clazz.getComponentType() : null;
        }
        if (type instanceof GenericArrayType) {
            return resolveActual(((GenericArrayType) type).getGenericComponentType(), context);
        }
        return null;
    }

    /**
     * 构造实参已解析的不可变参数化类型（JDK 无公共 ParameterizedType 实现）；
     * equals/hashCode 与 raw、实参、owner 绑定，保证缓存与比较语义正确
     */
    private static ParameterizedType resolvedParameterizedType(ParameterizedType source, Type[] resolvedArguments) {
        return new ParameterizedType() {
            @Override
            public Type[] getActualTypeArguments() {
                return resolvedArguments.clone();
            }

            @Override
            public Type getRawType() {
                return source.getRawType();
            }

            @Override
            public Type getOwnerType() {
                return source.getOwnerType();
            }

            @Override
            public boolean equals(Object obj) {
                if (this == obj) {
                    return true;
                }
                if (!(obj instanceof ParameterizedType)) {
                    return false;
                }
                ParameterizedType other = (ParameterizedType) obj;
                return source.getRawType().equals(other.getRawType())
                        && java.util.Objects.equals(source.getOwnerType(), other.getOwnerType())
                        && java.util.Arrays.equals(resolvedArguments, other.getActualTypeArguments());
            }

            @Override
            public int hashCode() {
                return java.util.Arrays.hashCode(resolvedArguments) ^ source.getRawType().hashCode();
            }

            @Override
            public String toString() {
                StringBuilder builder = new StringBuilder(source.getRawType().getTypeName()).append('<');
                for (int i = 0; i < resolvedArguments.length; i++) {
                    if (i > 0) {
                        builder.append(',');
                    }
                    builder.append(resolvedArguments[i].getTypeName());
                }
                return builder.append('>').toString();
            }
        };
    }

}
