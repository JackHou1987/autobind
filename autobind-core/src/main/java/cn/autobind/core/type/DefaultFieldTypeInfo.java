package cn.autobind.core.type;

import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.WildcardType;
import java.util.Arrays;
import java.util.Map;

import cn.autobind.core.TypeInfo;
import cn.autobind.core.bean.BeanField;
import org.springframework.core.ResolvableType;

/**
 * @author houqq
 * @date: 2025年6月23日
 */
public class DefaultFieldTypeInfo extends AbstractTypeInfo {

    private final ResolvableType fieldResolvableType;

    /**
     * 该fieldtype为泛型时,该actualType可能不为空
     */
    private TypeInfo actualType;

    /**
     * @param field 当前字段
     * @param variableContext 泛型上下文
     */
//    public DefaultFieldTypeInfo(BeanField field, Map<String, TypeInfo> variableContext) {
//        super(variableContext);
//        if (field == null) {
//            throw new IllegalArgumentException("field can not be null");
//        }
//        this.fieldResolvableType = ResolvableType.forField(field.getField(), field.getBeanClass().getBeanCls());
//        // 该字段类型为泛型
//        if (fieldResolvableType.getType() instanceof TypeVariable
//                || fieldResolvableType.getType() instanceof WildcardType) {
//            // 无法解析
//            if (fieldResolvableType.resolve() == null) {
//                Map<String, TypeInfo> context = getVariableContext();
//                actualType = context.get(fieldResolvableType.getType().getTypeName());
//            }
//        }
//    }

    public DefaultFieldTypeInfo(BeanField field, TypeInfo beanType) {
        super(beanType);
        if (field == null) {
            throw new IllegalArgumentException("field can not be null");
        }
        this.fieldResolvableType = ResolvableType.forField(field.getField(), field.getBeanClass().getBeanCls());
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

    private DefaultFieldTypeInfo(ResolvableType fieldResolvableType, TypeInfo actualType) {
        this.fieldResolvableType = fieldResolvableType;
        this.actualType = actualType;
    }

    private DefaultFieldTypeInfo(ResolvableType resolvableType) {
        this.fieldResolvableType = resolvableType;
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
            return new DefaultFieldTypeInfo(fieldResolvableType, actualType.getGeneric(index));
        } else {
            if (fieldResolvableType == null) {
                throw new IllegalStateException("resolvableType can not be null");
            }
            return new DefaultFieldTypeInfo(fieldResolvableType.getGeneric(index));
        }
    }

    @Override
    public TypeInfo[] getGenerics() {
        if (actualType != null) {
            return Arrays.stream(actualType.getGenerics()).map(value -> new DefaultFieldTypeInfo(fieldResolvableType, value)).toArray(DefaultFieldTypeInfo[]::new);
        } else {
            return Arrays.stream(fieldResolvableType.getGenerics()).map(DefaultFieldTypeInfo::new).toArray(DefaultFieldTypeInfo[]::new);
        }
    }

    @Override
    public TypeInfo getComponentType() {
        if (actualType != null) {
            return new DefaultFieldTypeInfo(fieldResolvableType, actualType.getComponentType());
        } else {
            return new DefaultFieldTypeInfo(fieldResolvableType.getComponentType());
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
    public TypeInfo resolveComponentType(TypeInfo componentType) {
        return new DefaultFieldTypeInfo(fieldResolvableType, super.resolveComponentType(componentType));
    }

}
