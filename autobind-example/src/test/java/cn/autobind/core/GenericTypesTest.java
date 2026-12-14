package cn.autobind.core;

import cn.autobind.core.type.GenericTypes;
import cn.autobind.core.utils.ClassUtils;
import cn.autobind.core.utils.TypeUtils;
import org.junit.Assert;
import org.junit.Test;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 自研泛型解析内核（GenericTypes，替代 Spring ResolvableType）边界测试：
 * 继承链泛型声明解析（直连/多级变量绑定/接口/非泛型继承）、变量解析、数组类构建
 *
 * @author houqq
 * @version 1.0.0
 */
public class GenericTypesTest {

    // ==================== 继承链泛型声明解析 ====================

    static abstract class Base<T> {
    }

    static abstract class Middle<E> extends Base<E> {
    }

    static class ConcreteImpl extends Middle<String> {
    }

    static class DirectImpl extends Base<Long> {
    }

    static class RawImpl extends Base {
    }

    interface GenericInterface<V> {
    }

    static class InterfaceImpl implements GenericInterface<Integer> {
    }

    @Test
    public void testDirectSubclassGeneric() {
        // 匿名子类直连场景（TypeReference 核心）：raw 匹配且实参为具体类型
        Type generic = GenericTypes.findSuperclassGeneric(Base.class, DirectImpl.class);
        Assert.assertTrue(generic instanceof ParameterizedType);
        Assert.assertEquals(Base.class, ((ParameterizedType) generic).getRawType());
        Assert.assertEquals(Long.class, ((ParameterizedType) generic).getActualTypeArguments()[0]);
    }

    @Test
    public void testMultiLevelVariableBinding() {
        // 多级泛型链：ConcreteImpl > Middle<E> > Base<E>，Base 的实参 E 应按 Middle 层绑定解析为 String
        Type generic = GenericTypes.findSuperclassGeneric(Base.class, ConcreteImpl.class);
        Assert.assertTrue(generic instanceof ParameterizedType);
        Assert.assertEquals(String.class, ((ParameterizedType) generic).getActualTypeArguments()[0]);
    }

    @Test
    public void testRawInheritance() {
        // 非泛型继承：返回 baseClass 本身
        Type generic = GenericTypes.findSuperclassGeneric(Base.class, RawImpl.class);
        Assert.assertEquals(Base.class, generic);
    }

    @Test
    public void testInterfaceGeneric() {
        // 泛型接口场景
        Type generic = GenericTypes.findSuperclassGeneric(GenericInterface.class, InterfaceImpl.class);
        Assert.assertTrue(generic instanceof ParameterizedType);
        Assert.assertEquals(Integer.class, ((ParameterizedType) generic).getActualTypeArguments()[0]);
    }

    // ==================== 变量解析 ====================

    @Test
    public void testResolveVariableWithContext() throws Exception {
        TypeVariable<?> variable = Base.class.getTypeParameters()[0];
        // 有绑定：解析为绑定类型
        Assert.assertEquals(String.class, GenericTypes.resolve(variable, Collections.singletonMap("T", String.class)));
        // 无绑定：返回 null
        Assert.assertNull(GenericTypes.resolve(variable, Collections.emptyMap()));
    }

    @Test
    public void testResolveParameterizedRaw() throws Exception {
        // ParameterizedType 解析为 raw（即使变量未绑定）
        Type generic = GenericTypes.findSuperclassGeneric(Base.class, DirectImpl.class);
        Assert.assertEquals(Base.class, GenericTypes.resolve(generic, Collections.emptyMap()));
    }

    @Test
    public void testSelfReferenceGuard() throws Exception {
        // 自引用（T 绑定为 T 自身）防死循环：保持原变量
        TypeVariable<?> variable = Base.class.getTypeParameters()[0];
        Type actual = GenericTypes.resolveActual(variable, Collections.singletonMap("T", variable));
        Assert.assertSame(variable, actual);
    }

    // ==================== 数组类构建 ====================

    @Test
    public void testArrayClassBuild() {
        // 一维与多维数组类：替代 ResolvableType.forArrayComponent 递归
        Assert.assertEquals(String[].class, ClassUtils.getArrayClass(String.class, 1));
        Assert.assertEquals(String[][].class, ClassUtils.getArrayClass(String.class, 2));
        Assert.assertEquals(int[][].class, TypeUtils.getArrayClass(int.class, 2));
        Assert.assertEquals(List[][].class, TypeUtils.getArrayClass(List.class, 2));
    }

    @Test(expected = IllegalStateException.class)
    public void testArrayClassRejectsZeroDimension() {
        TypeUtils.getArrayClass(String.class, 0);
    }

    // ==================== 上下文构建 ====================

    @Test
    public void testBuildContext() {
        Type generic = GenericTypes.findSuperclassGeneric(Base.class, DirectImpl.class);
        Map<String, Type> context = GenericTypes.buildContext((ParameterizedType) generic);
        // Base<T> 的变量 T → Long
        Assert.assertEquals(Long.class, context.get("T"));
    }
}
