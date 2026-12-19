/**
 *
 */
package cn.autobind.core.utils;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.GenericArrayType;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Type;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;


/**
 * @Description: TODO
 * @author houqq
 * @date: 2025年3月24日
 *
 */
public class ClassUtils {

    public static boolean isArrayClass(Class<?> cls) {
        return cls != null && cls.isArray();
    }

    /**
     * @Title: createEmptyArray
     * @Description: 创建空数组
     * @param: 数组组件类型
     * @param: 数组维度
     * @param: 数组对象
     */
    public static Object createEmptyArray(Class<?> componentType, int dimension) {
        if (dimension <= 0) {
            return null;
        } else {
            Object targetArray = Array.newInstance(componentType, 0);
            Object array = createEmptyArray(targetArray.getClass(), --dimension);
            if (array == null) {
                return targetArray;
            } else {
                targetArray = array;
                return targetArray;
            }
        }
    }

    public static Class<?> getArrayClass(Class<?> componentClass, int dimension) {
        if (componentClass == null || dimension <= 0) {
            throw new IllegalStateException("array dimension less than zero");
        }
        // Array.newInstance(int[] dimensions 重载) 构建 N 维数组类，替代 ResolvableType.forClass/forArrayComponent 递归
        return Array.newInstance(componentClass, new int[dimension]).getClass();
    }

    public static int getArrayTypeDimension(Type type) {
        if (type == null) {
            return 0;
        }
        if (!(type instanceof GenericArrayType) && !(type instanceof Class)) {
            return 0;
        } else if (type instanceof GenericArrayType) {
            GenericArrayType arrayType = (GenericArrayType) type;
            return 1 + getArrayTypeDimension(arrayType.getGenericComponentType());
        } else {
            Class<?> cls = (Class<?>) type;
            if (!cls.isArray()) {
                return 0;
            } else {
                return 1 + getArrayTypeDimension(cls.getComponentType());
            }
        }
    }

    /**
     * @Title: getArrayComponentNonArrayType
     * @Description: 获取多维数组后最终组件类型
     * @param: 数组class
     * @return: 组件Class
     */
    public static Class<?> getArrayComponentNonArrayType(Class<?> arrayClass) {
        if (!isArrayClass(arrayClass)) {
            return null;
        } else {
            if (!isArrayClass(arrayClass.getComponentType())) {
                return arrayClass.getComponentType();
            } else {
                return getArrayComponentNonArrayType(arrayClass.getComponentType());
            }
        }
    }

    /**
     * @Title: getPrimitiveWrapperClass
     * @Description: 获取基本类型class包装类型class,如int.class -> Integer.class
     * @param: 基本类型Class
     * @return: 包装类型Class
     */
    public static Class<?> wrapperOf(Class<?> cls) {
        return TypeUtils.wrapperOf(cls);
    }


    public static String getCanonicalName(Class<?> cls) {
        if (cls == null) {
            return null;
        } else {
            return cls.getCanonicalName();
        }
    }

    /**
     * 派生类的 .class 资源路径：基于 getName()（包分隔符 '.'、嵌套类分隔符 '$'），
     * 包分隔符替换为 '/' 后追加 ".class" 后缀
     * （如 cn.autobind.core.Outer$Inner → cn/autobind/core/Outer$Inner.class）；
     * 匿名/局部类同样适用（getName() 含 $1 / $1Local 形态，对应资源文件存在）
     *
     * @param cls 目标类
     * @return 资源路径，cls 为 null 时返回 null
     */
    public static String classResourcePath(Class<?> cls) {
        if (cls == null) {
            return null;
        }
        String name = cls.getName();
        if (name == null || name.isEmpty()) {
            return null;
        }
        return name.replace('.', '/') + ".class";
    }

    /**
     * @Title: getArrayCanonicalName
     * @Description: 获取数组全限定名称(如java.lang.String[2][])
     * @param: 数组组件class
     * @param: 数组维度
     * @param: 数组下标索引
     * @return: 获取数组全限定名称
     * @throws
     */
    public static String getArrayCanonicalName(Class<?> componentClass, int dimension, String index) {
        if (componentClass == null || dimension < 0) {
            return null;
        }
        if (dimension == 0) {
            return getCanonicalName(componentClass);
        } else {
            return getCanonicalName(componentClass) + getArrayBracketDesc(dimension, index);
        }
    }

    /**
     * @Title: getPrimitiveArrayCanonicalName
     * @Description: 获得基本类型数组名称如:int[2][]
     * @param: 组件类型
     * @param: 数组维度
     * @param: 数组索引
     * @return: 基本类型数组名称
     * @throws
     */
    public static String getPrimitiveArrayCanonicalName(Class<?> componentClass, int dimension, String index) {
        if (componentClass == null || !componentClass.isPrimitive() || dimension < 0) {
            return null;
        }
        if (dimension == 0) {
            return getCanonicalName(wrapperOf(componentClass));
        } else {
            return getCanonicalName(componentClass) + getArrayBracketDesc(dimension, index);
        }
    }

    public static String getArrayCanonicalName(Class<?> componentClass, int dimension) {
        return getArrayCanonicalName(componentClass, dimension, "");
    }

    /**
     * @Title: getArrayBracketDesc
     * @Description: 获取数组带中括号字符串描述符
     * @param: 数组维度
     * @param: 数组索引
     * @return: 字符串描述符
     * @throws
     */
    public static String getArrayBracketDesc(int dimension, String index) {
        if (dimension <= 0) {
            return "";
        } else {
            StringBuilder str = new StringBuilder();
            if (StringUtils.isNullOrEmpty(index)) {
                str.append("[]");
            } else {
                str.append("[" + index + "]");
            }
            return getArrayBracketDesc(str.toString(), --dimension);
        }
    }

    public static String valueOfMethodName(Class<?> fieldType) {
        if (fieldType == null || !fieldType.isPrimitive()) {
            return null;
        } else {
            if (fieldType == boolean.class) {
                return "booleanValue";
            } else if (fieldType == byte.class) {
                return "byteValue";
            } else if (fieldType == char.class) {
                return "charValue";
            } else if (fieldType == short.class) {
                return "shortValue";
            } else if (fieldType == int.class) {
                return "intValue";
            } else if (fieldType == long.class) {
                return "longValue";
            } else if (fieldType == float.class) {
                return "floatValue";
            } else if (fieldType == double.class) {
                return "doubleValue";
            } else {
                return null;
            }
        }
    }

    private static String getArrayBracketDesc(String prefix, int dimension) {
        StringBuilder str = new StringBuilder();
        str.append(prefix);
        if (dimension <= 0) {
            return str.toString();
        } else {
            str.append("[]");
            return getArrayBracketDesc(str.toString(), --dimension);
        }
    }

    public static boolean isInstance(Class<?> cls, Object object) {
        if (cls == null || object == null) {
            return false;
        } else {
            return cls.isInstance(object);
        }
    }


    public static Method findGetterMethod(Field field) {
        return TypeUtils.findGetterMethod(field);
    }

    public static Method findSetterMethod(Field field) {
        return TypeUtils.findSetterMethod(field);
    }

}
