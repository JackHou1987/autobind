/**
 *
 */
package cn.autobind.core.type;

import cn.autobind.core.TypeInfo;
import cn.autobind.core.bean.BeanField;



/**
 * @author houqq
 * @date: 2025年6月30日
 */
public class Types {

    public static TypeInfo EMPTY = new DefaultTypeInfo();

    public static TypeInfo object() {
        return new DefaultTypeInfo(Object.class);
    }

    public static TypeInfo none() {
        return new DefaultTypeInfo();
    }

    public static TypeInfo getType(Class<?> type) {
        return new DefaultTypeInfo(type);
    }

    public static TypeInfo getType(Class<?> baseType, Class<?> implType) {
        return new DefaultTypeInfo(baseType, implType);
    }

    public static TypeInfo getFieldType(BeanField beanField, TypeInfo beanType) {
        return new DefaultFieldTypeInfo(beanField, beanType);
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
