/**
 *
 */
package cn.autobind.core.type;

import cn.autobind.core.TypeInfo;
import cn.autobind.core.bean.BeanField;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;


/**
 * @author houqq
 * @date: 2025年6月30日
 */
public class Types {

    private static final Map<Class<?>, Map<Class<?>, TypeInfo>> BASE_IMPL_CLASS_TYPE = new ConcurrentHashMap<>();

    private static final Map<Class<?>, TypeInfo> BASE_CLASS_TYPE = new ConcurrentHashMap<>();

    public static TypeInfo EMPTY = new ClassType();

    public static TypeInfo object() {
        return new ClassType(Object.class);
    }

    public static TypeInfo none() {
        return new ClassType();
    }

    public static TypeInfo getType(Class<?> type) {
        return BASE_CLASS_TYPE.computeIfAbsent(type, key -> new ClassType(type));
    }

    public static TypeInfo getType(Class<?> baseType, Class<?> implType) {
        return BASE_IMPL_CLASS_TYPE.computeIfAbsent(baseType, k -> new ConcurrentHashMap<>())
                .computeIfAbsent(implType, k -> new ClassType(baseType, implType));
    }


    public static TypeInfo getFieldType(BeanField beanField, TypeInfo beanType) {
        return new FieldType(beanField, beanType);
    }

    public static TypeInfo getAndResolveGenericType(TypeInfo typeWrapper, int index) {
        if (typeWrapper == null) {
            return Types.EMPTY;
        } else {
            TypeInfo genericType = typeWrapper.resolveGeneric(typeWrapper.getGeneric(index));
            if (genericType == null) {
                return Types.EMPTY;
            } else {
                return genericType;
            }
        }
    }

    /**
     * 解析多维数组非数组组件类型
     * @param arrayType 数组类型
     * @return: TypeInfo
     */
    public static TypeInfo getAndResolveComponentNonArrayType(TypeInfo arrayType) {
        if (arrayType == null) {
            return Types.EMPTY;
        } else {
            TypeInfo componentType = arrayType.resolveComponentType(arrayType.getComponentType());
            if (componentType == null) {
                return Types.EMPTY;
            } else {
                return componentType;
            }
        }
    }
}
