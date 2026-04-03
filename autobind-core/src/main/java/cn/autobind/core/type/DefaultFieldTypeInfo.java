package cn.autobind.core.type;

import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.WildcardType;
import java.util.Arrays;
import java.util.Map;

import cn.autobind.core.FieldTypeInfo;
import cn.autobind.core.TypeInfo;
import cn.autobind.core.BeanField;
import org.springframework.core.ResolvableType;

/**
 * @author houqq
 * @date: 2025年6月23日
 */
public class DefaultFieldTypeInfo extends AbstractTypeInfo implements FieldTypeInfo {

    private final ResolvableType fieldResolvableType;

    private final BeanField fieldWrapper;

    private final Class<?> implClass;

    /**
     * 该fieldtype为泛型时,该actualType可能不为空
     */
    private TypeInfo actualType;

    /**
     * @param field 当前字段
     * @param implClass 字段所属类
     * @param variableContext 泛型上下文
     */
    public DefaultFieldTypeInfo(BeanField field, Class<?> implClass, Map<String, TypeInfo> variableContext) {
        super(variableContext);
        if (field == null || implClass == null) {
            throw new IllegalArgumentException("field or impl class or variable context can not be null");
        }
        this.fieldWrapper = field;
        this.implClass = implClass;
        this.fieldResolvableType = ResolvableType.forField(fieldWrapper.getField(), implClass);
        // 该字段类型为泛型
        if (fieldResolvableType.getType() instanceof TypeVariable
                || fieldResolvableType.getType() instanceof WildcardType) {
            // 无法解析
            if (fieldResolvableType.resolve() == null) {
                Map<String, TypeInfo> context = getVariableContext();
                actualType = context.get(fieldResolvableType.getType().getTypeName());
            }
        }
    }

    /**
     * 调用此构造方法的场景
     * <ol>
     * <li>该字段类型为泛型， typeWrapper 参数为运行时泛型上下文中的实例
     * <li>该字段类型为参数化类型，typeWrapper 为实际参数化类型
     * </ol>
     * @param field 字段field
     * @param implClass 字段所属类
     * @param actualType 实际类型
     */
    private DefaultFieldTypeInfo(BeanField fieldWrapper, Class<?> implClass, TypeInfo actualType) {
        if (fieldWrapper == null || implClass == null) {
            throw new IllegalArgumentException("field or declaringClass can not be null");
        }
        this.fieldWrapper = fieldWrapper;
        this.implClass = implClass;
        this.fieldResolvableType = ResolvableType.forField(fieldWrapper.getField(), implClass);
        this.actualType = actualType;
    }

    /**
     * 当该生成该字段的参数化类型时，调用此构造方法
     * @param field 字段field
     * @param implClass 字段所属类
     * @param resolvableType 实际类型
     */
    private DefaultFieldTypeInfo(BeanField fieldWrapper, Class<?> implClass, ResolvableType resolvableType) {
        if (fieldWrapper == null || implClass == null || resolvableType == null) {
            throw new IllegalArgumentException("field or declaringClass or resolvableType can not be null");
        }
        this.fieldResolvableType = resolvableType;
        this.fieldWrapper = fieldWrapper;
        this.implClass = implClass;
    }

    @Override
    public Type getType() {
        if (actualType != null) {
            return actualType.getType();
        } else {
            return fieldResolvableType.getType();
        }
    }

    @Override
    public TypeInfo getGeneric(int index) {
        if (index < 0) {
            throw new IllegalArgumentException("illegal argument index");
        }
        if (actualType != null) {
            return new DefaultFieldTypeInfo(fieldWrapper, implClass, actualType.getGeneric(index));
        } else {
            if (fieldResolvableType == null) {
                throw new IllegalStateException("resolvableType can not be null");
            }
            return new DefaultFieldTypeInfo(fieldWrapper, implClass, fieldResolvableType.getGeneric(index));
        }
    }

    @Override
    public TypeInfo[] getGenerics() {
        if (actualType != null) {
            return Arrays.stream(actualType.getGenerics()).map(value -> new DefaultFieldTypeInfo(fieldWrapper, implClass, value)).toArray(DefaultFieldTypeInfo[]::new);
        } else {
            return Arrays.stream(fieldResolvableType.getGenerics()).map(value -> new DefaultFieldTypeInfo(fieldWrapper, implClass, value)).toArray(DefaultFieldTypeInfo[]::new);
        }
    }

    @Override
    public TypeInfo getComponentType() {
        if (actualType != null) {
            return new DefaultFieldTypeInfo(fieldWrapper, this.implClass, actualType.getComponentType());
        } else {
            return new DefaultFieldTypeInfo(fieldWrapper, this.implClass, fieldResolvableType.getComponentType());
        }
    }

    @Override
    public Class<?> resolve() {
        if (this.actualType != null) {
            return actualType.resolve();
        } else {
            return fieldResolvableType.resolve();
        }
    }

    @Override
    public boolean emptyType() {
        if (actualType != null) {
            return actualType.emptyType();
        } else {
            return this.fieldResolvableType == ResolvableType.NONE;
        }
    }

    @Override
    public Type getFieldGenericType() {
        return fieldWrapper.getField().getGenericType();
    }

    @Override
    public TypeInfo resolveComponentType(TypeInfo componentType) {
        return new DefaultFieldTypeInfo(fieldWrapper, implClass, super.resolveComponentType(componentType));
    }

}
