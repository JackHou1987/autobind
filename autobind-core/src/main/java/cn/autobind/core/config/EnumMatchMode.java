package cn.autobind.core.config;

/**
 * 枚举转换匹配模式，决定源值（字符串或可转字符串对象）如何匹配目标枚举常量：
 * <ol>
 * <li>{@link #NAME}：按枚举常量名称精确匹配（默认，向后兼容）</li>
 * <li>{@link #ORDINAL}：按枚举序号匹配，源值为数字时按 ordinal 定位（越界返回转换错误）</li>
 * <li>{@link #IGNORE_CASE}：按枚举常量名称忽略大小写匹配</li>
 * </ol>
 * 自定义匹配值（如数据库存储码）通过 {@code @AutoBindField#enumValue} 指定枚举字段名，
 * 配置后优先于匹配模式生效。
 *
 * @author houqq
 * @version 1.0.0
 */
public enum EnumMatchMode {

    /**
     * 按枚举常量名称精确匹配（默认）
     */
    NAME,

    /**
     * 按枚举序号匹配
     */
    ORDINAL,

    /**
     * 按枚举常量名称忽略大小写匹配
     */
    IGNORE_CASE
}