package cn.autobind.core.utils;

/**
 * 字符串工具：替代 Guava Strings 的最小实现，支撑 core 收敛 Guava 依赖
 *
 * @author houqq
 * @version 1.0.0
 */
public class StringUtils {

    private StringUtils() {
    }

    /**
     * 判断字符串为 null 或空串（与 Guava Strings.isNullOrEmpty 语义一致）
     */
    public static boolean isNullOrEmpty(String value) {
        return value == null || value.isEmpty();
    }
}
