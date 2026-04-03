package cn.autobind.core.type;

import java.lang.reflect.GenericArrayType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.util.HashMap;
import java.util.Map;

import cn.autobind.core.TypeInfo;
import cn.autobind.core.utils.TypeUtils;
import com.google.common.base.Strings;


/**
 * @ClassName: AbstractTypeInfo
 * @Description: TODO
 * @author houqq
 * @date: 2025年6月30日
 *
 */
public abstract class AbstractTypeInfo implements TypeInfo {

    private Map<String, TypeInfo> variableContext = new HashMap<>();

    public AbstractTypeInfo(Map<String, TypeInfo> variableContext) {
        if (variableContext == null) {
            throw new IllegalArgumentException("variableContext can not be null");
        }
        this.variableContext = variableContext;
    }

    public AbstractTypeInfo() {

    }

    @Override
    public Map<String, TypeInfo> resolveVariableContext() {
        // 类类型字段跳过初始化
        if (getType() == null || getType() instanceof Class) {
            return new HashMap<>();
        }
        // 泛型字段跳过初始化
        Class<?> cls = resolve();
        if (cls == null) {
            return new HashMap<>();
        }
        // 获取当前类型的参数化类型数组
        TypeVariable<?>[] typeParameters = cls.getTypeParameters();
        Map<String, TypeInfo> variableTypeNameClsMap = new HashMap<>();
        // 获取当前类型参数化类型数组
        TypeInfo[] generics = getGenerics();
        if (generics != null && generics.length != 0 && typeParameters.length != 0 && typeParameters.length == generics.length) {
            for (int i = 0; i < generics.length; i++) {
                TypeInfo genericType = getGeneric(i);
                if (genericType == null) {
                    continue;
                }
                // 如果当前字段泛型可以解析，则存储泛型变量名称和实际类型，否则尝试从父类泛型Map中查找
                if (genericType.resolve() != null) {
                    variableTypeNameClsMap.put(typeParameters[i].getTypeName(), genericType);
                } else {
                    Type type = genericType.getType();
                    if (type == null) {
                        continue;
                    }
                    TypeInfo parentGenricType = variableContext.get(type.getTypeName());
                    if (parentGenricType != null && parentGenricType.resolve() != null) {
                        variableTypeNameClsMap.put(typeParameters[i].getTypeName(), parentGenricType);
                    } else {
                        // 解析不了，默认为Object
                        variableTypeNameClsMap.put(typeParameters[i].getTypeName(), Types.object());
                    }
                }
            }
        }
        return variableTypeNameClsMap;
    }

    @Override
    public TypeInfo resolveComponentType(TypeInfo componentType) {
        if (componentType == null) {
            throw new IllegalArgumentException("component type can not be null");
        }
        while (!componentType.emptyType()) {
            if (componentType.getComponentType() == null) {
                throw new IllegalStateException("component type can not be null");
            }
            if (componentType.getComponentType().emptyType()) {
                break;
            } else {
                componentType = componentType.getComponentType();
            }
        }
        if (componentType.resolve() != null) {
            return componentType;
        } else {
            TypeInfo actualComponentType = variableContext.get(componentType.getType().getTypeName());
            if (actualComponentType == null) {
                return Types.object();
            } else {
                if (actualComponentType.resolve() == null) {
                    return Types.object();
                } else {
                    return actualComponentType;
                }
            }
        }
    }

    @Override
    public TypeInfo resolveGeneric(TypeInfo genericType) {
        if (genericType == null) {
            throw new IllegalArgumentException("generic type can not be empty");
        }
        if (getType() instanceof Class) {
            return Types.object();
        } else {
            return doResolveGenericType(genericType);
        }
    }

    private TypeInfo doResolveGenericType(TypeInfo genericType) {
        Class<?> paramterizedType = genericType.resolve();
        if (paramterizedType != null) {
            return genericType;
        }
        String typeName = genericType.getType().getTypeName();
        if (Strings.isNullOrEmpty(typeName)) {
            return Types.object();
        } else {
            TypeInfo actualType = variableContext.get(typeName);
            if (actualType == null) {
                return Types.object();
            } else {
                if (actualType.resolve() != null) {
                    return actualType;
                } else {
                    return Types.object();
                }
            }
        }
    }

    @Override
    public Class<?> resolveOrObject() {
        Class<?> resolveClass = this.resolve();
        if (resolveClass == null) {
            if (this.getType() instanceof GenericArrayType) {
                return TypeUtils.getArrayClass(Object.class,  TypeUtils.getArrayTypeDimension(getType()));
            } else {
                return Object.class;
            }
        } else {
            return resolveClass;
        }
    }

    @Override
    public Class<?> resolveOrDefault(Class<?> defaultClass) {
        Class<?> resolveClass = this.resolve();
        if (resolveClass == null) {
            return defaultClass;
        } else {
            return resolveClass;
        }
    }

    @Override
    public Class<?> resolveOrThrow() {
        Class<?> resolveClass = this.resolve();
        if (resolveClass == null) {
            throw new IllegalStateException("resolve class is null");
        } else {
            return resolveClass;
        }
    }

    protected Map<String, TypeInfo> getVariableContext() {
        return variableContext;
    }

}