package cn.autobind.core;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/02/02
 */
public enum ConverterType {

    NONE,           // 不使用特殊转换器

    BASE64_DECODE,  // Base64解码

    BASE64_DECODE_URL,

    BASE64_ENCODE, // Base64编码

    BASE64_ENCODE_URL,

    BASE64_ENCODE_MIME,

    BASE64_DECODE_MIME,

    DATE_FORMAT,    // 日期格式化

    NUMBER_FORMAT,   // 数字格式化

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
