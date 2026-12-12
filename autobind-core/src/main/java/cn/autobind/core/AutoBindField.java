/**
 *
 */
package cn.autobind.core;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.math.RoundingMode;

/**
 * 用在javabean字段上，定义如何对一个字段(source -> target)进行转换，该注解对source field和target field均有效。
 * 不配置该注解则使用默认配置进行转换。该注解提供多种常用配置如字段名称、日期或数值格式等。
 * @author houqq
 * @date: 2025年6月4日
 */
@Target({ElementType.FIELD})
@Retention(RetentionPolicy.RUNTIME)
@Inherited
@Documented
public @interface AutoBindField {

    /**
     * 字段名
     */
    String fieldName() default "";

    /**
     * el表达式校验
     */
    String condition() default "";

    /**
     * 当校验失败时，返回的error msg
     */
    String errorMsg() default "";

    /**
     * 数值保留小数位数
     */
    int scale() default 0;

    /**
     * 精确模式
     */
    RoundingMode roundingMode() default RoundingMode.HALF_UP;

    /**
     * 日期字段格式
     */
    String dateFormat() default "yyyy-MM-dd HH:mm:ss";

    String decimalFormat() default "";

    boolean ignore() default false;

    /**
     *  默认值
     */
    String defaultValue() default "";

    /**
     *  默认使用该字段自定义converter,其次用内部converter
     */
    Class<?> customConverter() default Void.class;

    Formatter formatter() default Formatter.NONE;

    /**
     * 字符集编码格式
     */
    String charset() default "UTF-8";

    /**
     * 是否嵌套查找，当javabean字段在源map中找不到相应的key时，尝试从map结构包含value为map的结构中嵌套查找
     */
    boolean deepSeek() default false;

    /**
     * 枚举转换匹配模式：NAME（按名称精确匹配，默认）/ ORDINAL（按序号匹配）/ IGNORE_CASE（名称忽略大小写匹配）；
     * 仅对枚举目标字段生效
     */
    cn.autobind.core.config.EnumMatchMode enumMatchMode() default cn.autobind.core.config.EnumMatchMode.NAME;

    /**
     * 枚举自定义匹配值：目标枚举常量的字段名（如 "code"），
     * 非空时枚举转换按该字段值匹配而非名称/序号；默认空字符串表示未配置
     */
    String enumValue() default "";

    enum Formatter {
        
        NONE,           // 不使用特殊转换器

        BASE64_DECODE,  // Base64解码

        BASE64_DECODE_URL,

        BASE64_ENCODE, // Base64编码

        BASE64_ENCODE_URL,

        BASE64_ENCODE_MIME,

        BASE64_DECODE_MIME,

        URL_ENCODE,

        /**
         * url解码
         */
        URL_DECODE,

        CURRENCY_FORMAT,

        PLAIN_STRING,

        /**
         * 二进制
         */
        BINARY,

        /**
         * 十六进制
         */
        HEX,

        /**
         * 八进制
         */
        OCT,

        ABSOLUTE_PATH,

        NATIVE_BUFFER
    }
}