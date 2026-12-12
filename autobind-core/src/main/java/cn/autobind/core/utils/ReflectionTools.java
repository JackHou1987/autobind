package cn.autobind.core.utils;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.function.Consumer;

/**
 * 反射工具：替代 Spring ReflectionUtils 的最小实现，支撑 core 收敛 spring 依赖。
 * 语义与 Spring ReflectionUtils 对齐：
 * doWithFields 沿父类链遍历全部声明字段直至 Object（含 static，过滤由调用方负责）；
 * findMethod 接口走 getMethods()（含继承方法）、类走 getDeclaredMethods()，参数类型精确匹配
 *
 * @author houqq
 * @version 1.0.0
 */
public class ReflectionTools {

    private ReflectionTools() {
    }

    /**
     * 遍历类层次（直至 Object）的全部声明字段并回调
     */
    public static void doWithFields(Class<?> clazz, Consumer<Field> callback) {
        Class<?> searchType = clazz;
        while (searchType != null && !Object.class.equals(searchType)) {
            Field[] fields = searchType.getDeclaredFields();
            for (Field field : fields) {
                callback.accept(field);
            }
            searchType = searchType.getSuperclass();
        }
    }

    /**
     * 查找无参方法（沿类层次向上）
     */
    public static Method findMethod(Class<?> clazz, String name) {
        return findMethod(clazz, name, (Class<?>[]) null);
    }

    /**
     * 查找指定参数类型的方法（沿类层次向上；接口类型走 getMethods() 含继承方法）
     */
    public static Method findMethod(Class<?> clazz, String name, Class<?>... paramTypes) {
        Class<?> searchType = clazz;
        while (searchType != null) {
            Method[] methods = searchType.isInterface() ? searchType.getMethods() : searchType.getDeclaredMethods();
            for (Method method : methods) {
                if (name.equals(method.getName())
                        && (paramTypes == null || Arrays.equals(paramTypes, method.getParameterTypes()))) {
                    return method;
                }
            }
            searchType = searchType.getSuperclass();
        }
        return null;
    }
}
