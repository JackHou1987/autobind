package cn.autobind.core.type;

import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.WildcardType;
import java.util.Arrays;
import java.util.Map;
import java.util.Objects;

import cn.autobind.core.TypeInfo;
import cn.autobind.core.bean.BeanField;
import org.springframework.core.ResolvableType;

/**
 * @author houqq
 * @date: 2025年6月23日
 */
public class FieldType extends AbstractTypeInfo {

    private final ResolvableType fieldType;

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
        this.fieldType = ResolvableType.forField(field.getField(), field.getBeanClass().getActualClass());
        Type type = fieldType.getType();
        // 该字段类型为泛型
        if (type instanceof TypeVariable || type instanceof WildcardType) {
            // 无法解析
            if (fieldType.resolve() == null) {
                Map<String, TypeInfo> context = getVariableContext();
                actualType = context.get(type.getTypeName());
            }
        }
    }

    private String buildCacheKey(BeanField field) {
        // 字段唯一标识：类名 + 字段名
        return field.getBeanClass().getActualClass().getName() + "#" + field.getFieldName();
    }

    private FieldType(ResolvableType fieldResolvableType, TypeInfo actualType) {
        this.fieldType = fieldResolvableType;
        this.actualType = actualType;
    }

    private FieldType(ResolvableType resolvableType) {
        this.fieldType = resolvableType;
    }

    @Override
    public Type getType() {
        if (actualType != null) {
            return actualType.getType();
        } else {
            return fieldType.getType();
        }
    }

    @Override
    public TypeInfo getGeneric(int index) {
        if (index < 0) {
            throw new IllegalArgumentException("illegal argument index");
        }
        if (actualType != null) {
            return new FieldType(fieldType, actualType.getGeneric(index));
        } else {
            if (fieldType == null) {
                throw new IllegalStateException("resolvableType can not be null");
            }
            return new FieldType(fieldType.getGeneric(index));
        }
    }

    @Override
    public TypeInfo[] getGenerics() {
        if (actualType != null) {
            return Arrays.stream(actualType.getGenerics()).map(value -> new FieldType(fieldType, value)).toArray(FieldType[]::new);
        } else {
            return Arrays.stream(fieldType.getGenerics()).map(FieldType::new).toArray(FieldType[]::new);
        }
    }

    @Override
    public TypeInfo getComponentType() {
        if (actualType != null) {
            return new FieldType(fieldType, actualType.getComponentType());
        } else {
            return new FieldType(fieldType.getComponentType());
        }
    }

    @Override
    public Class<?> resolve() {
        if (this.actualType != null) {
            return actualType.resolve();
        } else {
            return fieldType.resolve();
        }
    }

    @Override
    public boolean emptyType() {
        if (actualType != null) {
            return actualType.emptyType();
        } else {
            return this.fieldType == ResolvableType.NONE;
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
