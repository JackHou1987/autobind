/**
 *
 */
package cn.autobind.core.type;

import java.lang.reflect.Type;
import java.util.Arrays;
import java.util.Objects;

import cn.autobind.core.TypeInfo;
import org.springframework.core.ResolvableType;


/**
 * ClassType
 * @author houqq
 * @date: 2025年6月23日
 *
 */
public class ClassType extends AbstractTypeInfo {

    private final ResolvableType resolvableType;

    private Class<?> baseClass;

    private Class<?> implClass;

    public ClassType() {
        resolvableType = ResolvableType.NONE;
    }

    public ClassType(Class<?> baseClass, Class<?> implClass) {
        if (baseClass == null || implClass == null) {
            throw new IllegalArgumentException("base type or impl type can not be null");
        }
        this.baseClass = baseClass;
        this.implClass = implClass;
        this.resolvableType = ResolvableType.forClass(baseClass, implClass);
    }

    public ClassType(Class<?> baseClass) {
        if (baseClass == null) {
            throw new IllegalArgumentException("base type can not be null");
        }
        this.baseClass = baseClass;
        this.resolvableType = ResolvableType.forClass(baseClass);
    }


    private ClassType(ResolvableType resolvableType) {
        if (resolvableType == null) {
            throw new IllegalArgumentException("resolvable type can not be null");
        }
        this.resolvableType = resolvableType;
    }


    @Override
    public Type getType() {
        return resolvableType.getType();
    }

    @Override
    public TypeInfo getGeneric(int index) {
        if (index < 0) {
            throw new IllegalArgumentException("illegal argument index");
        }
        return new ClassType(this.resolvableType.getGeneric(index));
    }

    @Override
    public TypeInfo[] getGenerics() {
        return Arrays.stream(resolvableType.getGenerics()).map(ClassType::new).toArray(ClassType[]::new);
    }

    @Override
    public Class<?> resolve() {
        return resolvableType.resolve();
    }

    @Override
    public TypeInfo getComponentType() {
        return new ClassType(resolvableType.getComponentType());
    }

    @Override
    public boolean emptyType() {
        return resolvableType == ResolvableType.NONE;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        ClassType classType = (ClassType) o;
        return Objects.equals(resolvableType, classType.resolvableType);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(resolvableType);
    }
}
