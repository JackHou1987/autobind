/**
 *
 */
package cn.autobind.core.type;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.Arrays;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;

import cn.autobind.core.TypeInfo;


/**
 * ClassType：基于纯 JDK Type 解析（替代 Spring ResolvableType）。
 * <p>三种形态：</p>
 * <ul>
 * <li>NONE：sourceType 为 null，emptyType()=true</li>
 * <li>forClass(base)：sourceType=base，无泛型声明，getGeneric 返回空类型</li>
 * <li>forClass(base, impl)：沿 impl 继承链解析 base 的泛型声明
 *     （getType()/resolve() 仍为 base，泛型参数经 impl 链实参解析），对齐 ResolvableType.forClass(base, impl) 语义</li>
 * </ul>
 *
 * @author houqq
 * @date: 2025年6月23日
 *
 */
public class ClassType extends AbstractTypeInfo {

    private final Type sourceType;

    private final Class<?> baseClass;

    /**
     * impl 继承链解析出的泛型声明（实参已完成变量替换）；forClass(base)/NONE 时为 null
     */
    private final Type genericDeclaration;

    private final Map<String, Type> typeContext;

    public ClassType() {
        this.sourceType = null;
        this.baseClass = null;
        this.genericDeclaration = null;
        this.typeContext = Collections.emptyMap();
    }

    public ClassType(Class<?> baseClass, Class<?> implClass) {
        if (baseClass == null || implClass == null) {
            throw new IllegalArgumentException("base type or impl type can not be null");
        }
        this.baseClass = baseClass;
        Type generic = GenericTypes.findSuperclassGeneric(baseClass, implClass);
        if (generic instanceof ParameterizedType) {
            this.sourceType = baseClass;
            this.genericDeclaration = generic;
            this.typeContext = GenericTypes.buildContext((ParameterizedType) generic);
        } else {
            this.sourceType = baseClass;
            this.genericDeclaration = null;
            this.typeContext = Collections.emptyMap();
        }
    }

    public ClassType(Class<?> baseClass) {
        if (baseClass == null) {
            throw new IllegalArgumentException("base type can not be null");
        }
        this.sourceType = baseClass;
        this.baseClass = baseClass;
        this.genericDeclaration = null;
        this.typeContext = Collections.emptyMap();
    }

    /**
     * 泛型参数包装：sourceType 为解析后的实际 Type（Class/参数化声明），
     * 参数化声明时构建本层变量上下文供深层泛型继续解析
     */
    private ClassType(Type resolvedType, Map<String, Type> parentContext) {
        this.sourceType = resolvedType;
        this.baseClass = GenericTypes.resolve(resolvedType, parentContext);
        if (resolvedType instanceof ParameterizedType) {
            this.genericDeclaration = resolvedType;
            this.typeContext = GenericTypes.buildContext((ParameterizedType) resolvedType);
        } else {
            this.genericDeclaration = null;
            this.typeContext = parentContext == null ? Collections.emptyMap() : parentContext;
        }
    }

    @Override
    public Type getType() {
        return sourceType;
    }

    @Override
    public TypeInfo getGeneric(int index) {
        if (index < 0) {
            throw new IllegalArgumentException("illegal argument index");
        }
        if (genericDeclaration instanceof ParameterizedType) {
            Type[] arguments = ((ParameterizedType) genericDeclaration).getActualTypeArguments();
            if (index >= arguments.length) {
                return Types.none();
            }
            return new ClassType(arguments[index], typeContext);
        }
        return Types.none();
    }

    @Override
    public TypeInfo[] getGenerics() {
        if (genericDeclaration instanceof ParameterizedType) {
            Type[] arguments = ((ParameterizedType) genericDeclaration).getActualTypeArguments();
            TypeInfo[] generics = new TypeInfo[arguments.length];
            for (int i = 0; i < arguments.length; i++) {
                generics[i] = getGeneric(i);
            }
            return generics;
        }
        return new TypeInfo[0];
    }

    @Override
    public Class<?> resolve() {
        return baseClass;
    }

    @Override
    public TypeInfo getComponentType() {
        Type component = GenericTypes.componentType(sourceType, typeContext);
        if (component == null) {
            return Types.none();
        }
        return new ClassType(component, typeContext);
    }

    @Override
    public boolean emptyType() {
        return sourceType == null;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        ClassType classType = (ClassType) o;
        return Objects.equals(sourceType, classType.sourceType) && Objects.equals(baseClass, classType.baseClass);
    }

    @Override
    public int hashCode() {
        return Objects.hash(sourceType, baseClass);
    }
}
