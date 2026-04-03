/**
 *
 */
package cn.autobind.core.type;

import java.lang.reflect.Type;
import java.util.Arrays;

import cn.autobind.core.TypeInfo;
import org.springframework.core.ResolvableType;


/**
 * DefaultTypeInfo
 * @author houqq
 * @date: 2025年6月23日
 *
 */
public class DefaultTypeInfo extends AbstractTypeInfo {

    private final ResolvableType resolvableType;

    public DefaultTypeInfo() {
        resolvableType = ResolvableType.NONE;
    }

    public DefaultTypeInfo(Class<?> baseClass, Class<?> implClass) {
        if (baseClass == null || implClass == null) {
            throw new IllegalArgumentException("base type or impl type can not be null");
        }
        this.resolvableType = ResolvableType.forClass(baseClass, implClass);
    }

    public DefaultTypeInfo(Class<?> baseClass) {
        if (baseClass == null) {
            throw new IllegalArgumentException("base type can not be null");
        }
        this.resolvableType = ResolvableType.forClass(baseClass);
    }


    private DefaultTypeInfo(ResolvableType resolvableType) {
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
        return new DefaultTypeInfo(this.resolvableType.getGeneric(index));
    }

    @Override
    public TypeInfo[] getGenerics() {
        return Arrays.stream(resolvableType.getGenerics()).map(DefaultTypeInfo::new).toArray(DefaultTypeInfo[]::new);
    }

    @Override
    public Class<?> resolve() {
        return resolvableType.resolve();
    }

    @Override
    public TypeInfo getComponentType() {
        return new DefaultTypeInfo(resolvableType.getComponentType());
    }

    @Override
    public boolean emptyType() {
        return resolvableType == ResolvableType.NONE;
    }

}
