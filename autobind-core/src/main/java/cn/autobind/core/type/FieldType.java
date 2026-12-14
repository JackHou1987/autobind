package cn.autobind.core.type;

import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.WildcardType;
import java.util.Arrays;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;

import cn.autobind.core.TypeInfo;
import cn.autobind.core.bean.BeanField;

/**
 * FieldType：基于纯 JDK Type 解析（替代 Spring ResolvableType.forField）。
 * <p>声明类为 raw 时类型变量无绑定（与 ResolvableType.forField(field, rawClass) 语义一致），
 * 字段类型为 TypeVariable/WildcardType 时按 beanType 的 variableContext 兜底为 actualType；
 * 非变量字段的泛型参数经 {@link GenericTypes#resolveActual} 立即替换已绑定变量，
 * 未绑定变量保持原样由上层 resolveGeneric 兜底。</p>
 *
 * @author houqq
 * @date: 2025年6月23日
 */
public class FieldType extends AbstractTypeInfo {

    /**
     * 字段声明类型（field.getGenericType()）；actualType 生效时泛型取自 actualType
     */
    private final Type fieldType;

    /**
     * 字段声明层的变量上下文（raw 声明类无绑定，恒为空表，保留结构以便后续扩展）
     */
    private final Map<String, Type> fieldContext;

    /**
     * 该fieldtype为泛型时,该actualType可能不为空
     */
    private TypeInfo actualType;

    private BeanField beanField;

    public FieldType(BeanField field, TypeInfo beanType) {
        super(beanType);
        if (field == null) {
            throw new IllegalArgumentException("field can not be null");
        }
        this.beanField = field;
        this.fieldContext = Collections.emptyMap();
        Field declaredField = field.getField();
        this.fieldType = declaredField.getGenericType();
        Type type = fieldType;
        // 该字段类型为泛型
        if (type instanceof TypeVariable || type instanceof WildcardType) {
            // 声明类 raw 时变量无绑定，按 beanType 的变量上下文兜底
            if (GenericTypes.resolve(type, fieldContext) == null) {
                Map<String, TypeInfo> context = getVariableContext();
                actualType = context.get(type.getTypeName());
            }
        }
    }

    private FieldType(Type fieldType, TypeInfo actualType) {
        this.fieldType = fieldType;
        this.fieldContext = Collections.emptyMap();
        this.actualType = actualType;
    }

    /**
     * 泛型参数包装：参数为变量时已按上层上下文替换（resolveActual），
     * 替换后的参数化声明构建本层上下文供深层泛型继续解析
     */
    private FieldType(Type genericType, Map<String, Type> parentContext) {
        this.fieldType = genericType;
        this.fieldContext = parentContext == null ? Collections.emptyMap() : parentContext;
    }

    @Override
    public Type getType() {
        if (actualType != null) {
            return actualType.getType();
        } else {
            return fieldType;
        }
    }

    @Override
    public TypeInfo getGeneric(int index) {
        if (index < 0) {
            throw new IllegalArgumentException("illegal argument index");
        }
        if (actualType != null) {
            return new FieldType(fieldType, actualType.getGeneric(index));
        }
        return genericAt(fieldType, index);
    }

    private TypeInfo genericAt(Type type, int index) {
        if (type instanceof ParameterizedType) {
            Type[] arguments = ((ParameterizedType) type).getActualTypeArguments();
            if (index >= arguments.length) {
                return Types.none();
            }
            Type actual = GenericTypes.resolveActual(arguments[index], fieldContext);
            return new FieldType(actual, fieldContext);
        }
        return Types.none();
    }

    @Override
    public TypeInfo[] getGenerics() {
        if (actualType != null) {
            TypeInfo[] generics = actualType.getGenerics();
            TypeInfo[] result = new TypeInfo[generics.length];
            for (int i = 0; i < generics.length; i++) {
                result[i] = new FieldType(fieldType, generics[i]);
            }
            return result;
        }
        if (fieldType instanceof ParameterizedType) {
            Type[] arguments = ((ParameterizedType) fieldType).getActualTypeArguments();
            TypeInfo[] generics = new TypeInfo[arguments.length];
            for (int i = 0; i < arguments.length; i++) {
                generics[i] = genericAt(fieldType, i);
            }
            return generics;
        }
        return new TypeInfo[0];
    }

    @Override
    public TypeInfo getComponentType() {
        if (actualType != null) {
            return new FieldType(fieldType, actualType.getComponentType());
        }
        Type component = GenericTypes.componentType(fieldType, fieldContext);
        if (component == null) {
            return Types.none();
        }
        return new FieldType(component, fieldContext);
    }

    @Override
    public Class<?> resolve() {
        if (this.actualType != null) {
            return actualType.resolve();
        } else {
            // ParameterizedType 解析为 raw（即使变量未绑定）；变量解析不出返回 null
            return GenericTypes.resolve(fieldType, fieldContext);
        }
    }

    @Override
    public boolean emptyType() {
        if (actualType != null) {
            return actualType.emptyType();
        } else {
            return fieldType == null;
        }
    }

    @Override
    public TypeInfo resolveComponentType(TypeInfo componentType) {
        return new FieldType(fieldType, super.resolveComponentType(componentType));
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        FieldType that = (FieldType) o;
        return Objects.equals(actualType, that.actualType) && Objects.equals(beanField, that.beanField);
    }

    @Override
    public int hashCode() {
        return Objects.hash(actualType, beanField);
    }
}
