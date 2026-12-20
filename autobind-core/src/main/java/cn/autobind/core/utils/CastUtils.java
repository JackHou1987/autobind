package cn.autobind.core.utils;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.zone.ZoneRules;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import cn.autobind.core.*;
import cn.autobind.core.bean.BeanField;
import cn.autobind.core.config.AutoBindResolveConfig;
import cn.autobind.core.config.ResolveConfigs;
import cn.autobind.core.converter.ResolvableConverter;
import cn.autobind.core.result.Result;
import cn.autobind.core.type.Types;
import cn.autobind.core.converter.ResolvableConverters;



/**
 * 类型转换工具
 * @author houqq
 * @date: 2025年8月28日
 */
public class CastUtils {
    
    private static final String[] PATTERNS = new String[] {"yyyy-MM-dd HH:mm:ss", "yyyyMMddHHmmss"};

    /**
     * 纯时间模式：LocalTime/OffsetTime/sql.Time 从时间字符串解析的回退模式。
     * 自定义 dateFormat 默认为 datetime 模式（yyyy-MM-dd HH:mm:ss），纯时间串（如 "12:34:56"）
     * 按 datetime 模式解析必失败——回退到这些时间模式才能正确解析为时间类型
     */
    private static final String[] TIME_PATTERNS = new String[] {"HH:mm:ss", "HH:mm:ss.SSS", "HH:mm"};

    private static final ConcurrentHashMap<String, DateTimeFormatter> FMT = new ConcurrentHashMap<>();

    private static final ConcurrentHashMap<String, ThreadLocal<SimpleDateFormat>> SDF_CACHE = new ConcurrentHashMap<>();

    private static final ConcurrentHashMap<String, ThreadLocal<DecimalFormat>> DECIMAL_FORMAT_CACHE = new ConcurrentHashMap<>();

    public static DateTimeFormatter formatter(String pattern) {
        return FMT.computeIfAbsent(pattern, DateTimeFormatter::ofPattern);
    }

    /**
     * SimpleDateFormat/DecimalFormat 线程不安全且创建开销大，
     * 按 pattern 缓存 ThreadLocal 实例复用，语义与每次新建保持一致
     */
    private static SimpleDateFormat simpleDateFormat(String pattern) {
        return SDF_CACHE.computeIfAbsent(pattern, p -> ThreadLocal.withInitial(() -> new SimpleDateFormat(p))).get();
    }

    private static DecimalFormat decimalFormatter(String pattern) {
        return DECIMAL_FORMAT_CACHE.computeIfAbsent(pattern, p -> ThreadLocal.withInitial(() -> new DecimalFormat(p))).get();
    }

    // ==================== 日期快速 codec ====================
    // 对内置定长模式（19位 "yyyy-MM-dd HH:mm:ss" / 14位 "yyyyMMddHHmmss"）做
    // 结构校验 + 数字直抽，避开 SimpleDateFormat/DateTimeFormatter 内部
    // Calendar/FieldValue 解析开销。任何不匹配（结构、数字、年份门槛、
    // DST 跳变/模糊时刻、字段越界）一律返回 null 回退原实现路径，
    // 行为与原实现完全一致。
    // 年份门槛依据（5 时区 × 年份矩阵 × DST 探针实证）：
    // 遗留实现在格里高利历切换日（1582-10-15）前使用儒略历，且在时区
    // 首个标准时转换前的日期返回时区基础偏移而非真 LMT；java.time 一律
    // 使用 proleptic 格里高利历与真 LMT。1900 年起结果完全一致，
    // millis/格式化路径取 1970（epoch 时代）为保守门槛；
    // LocalDate 族路径的原实现走 DateTimeFormatter（同为 proleptic 格里高利、
    // 无 LMT 问题），但其 "yyyy" 为 year-of-era（≥1），故仅需排除 year 0。

    private static final ZoneId SYSTEM_ZONE = ZoneId.systemDefault();

    private static final ZoneRules SYSTEM_RULES = SYSTEM_ZONE.getRules();

    /**
     * millis/格式化快速路径的年份下限（依据见上方门槛说明）
     */
    private static final int FAST_MILLIS_MIN_YEAR = 1970;

    /**
     * LocalDate 族快速路径的年份下限：原实现 year-of-era ≥ 1
     */
    private static final int FAST_LOCAL_MIN_YEAR = 1;

    /**
     * 19位/14位 → epoch 毫秒；任何不匹配返回 null，调用方回退原路径
     */
    private static Long fastParseMillis(String str, String format) {
        boolean try19 = format == null || PATTERNS[0].equals(format);
        boolean try14 = format == null || PATTERNS[1].equals(format);
        if (!try19 && !try14) {
            return null;
        }
        if (str.length() == 19) {
            if (!try19 || str.charAt(4) != '-' || str.charAt(7) != '-' || str.charAt(10) != ' '
                    || str.charAt(13) != ':' || str.charAt(16) != ':') {
                return null;
            }
            return buildFastMillis(digit4(str, 0), digit2(str, 5), digit2(str, 8),
                    digit2(str, 11), digit2(str, 14), digit2(str, 17));
        } else if (str.length() == 14) {
            if (!try14) {
                return null;
            }
            for (int i = 0; i < 14; i++) {
                if (!isFastDigit(str.charAt(i))) {
                    return null;
                }
            }
            return buildFastMillis(digit4(str, 0), digit2(str, 4), digit2(str, 6),
                    digit2(str, 8), digit2(str, 10), digit2(str, 12));
        }
        return null;
    }

    private static Long buildFastMillis(int year, int month, int day, int hour, int minute, int second) {
        if (year < 0 || month < 0 || day < 0 || hour < 0 || minute < 0 || second < 0
                || year < FAST_MILLIS_MIN_YEAR) {
            return null;
        }
        try {
            LocalDateTime dateTime = LocalDateTime.of(year, month, day, hour, minute, second);
            // DST 跳变（不存在时刻）或模糊时刻（两次出现）：回退原实现保持遗留语义
            if (SYSTEM_RULES.getValidOffsets(dateTime).size() != 1) {
                return null;
            }
            return dateTime.atZone(SYSTEM_ZONE).toInstant().toEpochMilli();
        } catch (DateTimeException e) {
            // 字段越界（如月份13、小时24）：回退原实现（原实现为 lenient 解析）
            return null;
        }
    }

    /**
     * 19位/14位 → LocalDate；时间部分仅做范围校验，不参与结果
     */
    private static LocalDate fastParseLocalDate(String str, String format) {
        boolean try19 = format == null || PATTERNS[0].equals(format);
        boolean try14 = format == null || PATTERNS[1].equals(format);
        if (!try19 && !try14) {
            return null;
        }
        int year;
        int month;
        int day;
        if (str.length() == 19) {
            if (!try19 || str.charAt(4) != '-' || str.charAt(7) != '-' || str.charAt(10) != ' '
                    || str.charAt(13) != ':' || str.charAt(16) != ':') {
                return null;
            }
            year = digit4(str, 0);
            month = digit2(str, 5);
            day = digit2(str, 8);
            if (!fastTimeFieldsValid(str, 11, 14, 17)) {
                return null;
            }
        } else if (str.length() == 14) {
            if (!try14) {
                return null;
            }
            for (int i = 0; i < 14; i++) {
                if (!isFastDigit(str.charAt(i))) {
                    return null;
                }
            }
            year = digit4(str, 0);
            month = digit2(str, 4);
            day = digit2(str, 6);
            if (!fastTimeFieldsValid(str, 8, 10, 12)) {
                return null;
            }
        } else {
            return null;
        }
        if (year < FAST_LOCAL_MIN_YEAR || month < 0 || day < 0) {
            return null;
        }
        try {
            return LocalDate.of(year, month, day);
        } catch (DateTimeException e) {
            return null;
        }
    }

    private static boolean fastTimeFieldsValid(String str, int hourOffset, int minuteOffset, int secondOffset) {
        int hour = digit2(str, hourOffset);
        int minute = digit2(str, minuteOffset);
        int second = digit2(str, secondOffset);
        return hour >= 0 && minute >= 0 && second >= 0 && hour <= 23 && minute <= 59 && second <= 59;
    }

    /**
     * 19位/14位 → LocalDateTime（全字段范围校验，越界回退）
     */
    private static LocalDateTime fastParseLocalDateTime(String str, String format) {
        boolean try19 = format == null || PATTERNS[0].equals(format);
        boolean try14 = format == null || PATTERNS[1].equals(format);
        if (!try19 && !try14) {
            return null;
        }
        int year;
        int month;
        int day;
        int hour;
        int minute;
        int second;
        if (str.length() == 19) {
            if (!try19 || str.charAt(4) != '-' || str.charAt(7) != '-' || str.charAt(10) != ' '
                    || str.charAt(13) != ':' || str.charAt(16) != ':') {
                return null;
            }
            year = digit4(str, 0);
            month = digit2(str, 5);
            day = digit2(str, 8);
            hour = digit2(str, 11);
            minute = digit2(str, 14);
            second = digit2(str, 17);
        } else if (str.length() == 14) {
            if (!try14) {
                return null;
            }
            for (int i = 0; i < 14; i++) {
                if (!isFastDigit(str.charAt(i))) {
                    return null;
                }
            }
            year = digit4(str, 0);
            month = digit2(str, 4);
            day = digit2(str, 6);
            hour = digit2(str, 8);
            minute = digit2(str, 10);
            second = digit2(str, 12);
        } else {
            return null;
        }
        if (year < FAST_LOCAL_MIN_YEAR || month < 0 || day < 0 || hour < 0 || minute < 0 || second < 0) {
            return null;
        }
        try {
            return LocalDateTime.of(year, month, day, hour, minute, second);
        } catch (DateTimeException e) {
            return null;
        }
    }

    /**
     * 19位/14位 → LocalTime；日期部分同样完整校验（原实现要求整模式匹配成功）
     */
    private static LocalTime fastParseLocalTime(String str, String format) {
        LocalDateTime dateTime = fastParseLocalDateTime(str, format);
        return dateTime != null ? dateTime.toLocalTime() : null;
    }

    /**
     * Date → 19位/14位字符串；模式不符或年份超出门槛返回 null，调用方回退原路径
     */
    private static String fastFormat(Date date, String format) {
        boolean try19 = PATTERNS[0].equals(format);
        boolean try14 = PATTERNS[1].equals(format);
        if (!try19 && !try14) {
            return null;
        }
        ZonedDateTime dateTime = Instant.ofEpochMilli(date.getTime()).atZone(SYSTEM_ZONE);
        int year = dateTime.getYear();
        if (year < FAST_MILLIS_MIN_YEAR || year > 9999) {
            return null;
        }
        char[] buf;
        if (try19) {
            buf = new char[19];
            buf[4] = '-';
            buf[7] = '-';
            buf[10] = ' ';
            buf[13] = ':';
            buf[16] = ':';
            putFast2(buf, 5, dateTime.getMonthValue());
            putFast2(buf, 8, dateTime.getDayOfMonth());
            putFast2(buf, 11, dateTime.getHour());
            putFast2(buf, 14, dateTime.getMinute());
            putFast2(buf, 17, dateTime.getSecond());
        } else {
            buf = new char[14];
            putFast2(buf, 4, dateTime.getMonthValue());
            putFast2(buf, 6, dateTime.getDayOfMonth());
            putFast2(buf, 8, dateTime.getHour());
            putFast2(buf, 10, dateTime.getMinute());
            putFast2(buf, 12, dateTime.getSecond());
        }
        putFast4(buf, 0, year);
        return new String(buf);
    }

    private static boolean isFastDigit(char c) {
        return c >= '0' && c <= '9';
    }

    private static int digit2(String str, int offset) {
        char high = str.charAt(offset);
        char low = str.charAt(offset + 1);
        if (high < '0' || high > '9' || low < '0' || low > '9') {
            return -1;
        }
        return (high - '0') * 10 + (low - '0');
    }

    private static int digit4(String str, int offset) {
        int high2 = digit2(str, offset);
        if (high2 < 0) {
            return -1;
        }
        int low2 = digit2(str, offset + 2);
        if (low2 < 0) {
            return -1;
        }
        return high2 * 100 + low2;
    }

    private static void putFast2(char[] buf, int offset, int value) {
        buf[offset] = (char) ('0' + value / 10);
        buf[offset + 1] = (char) ('0' + value % 10);
    }

    private static void putFast4(char[] buf, int offset, int value) {
        buf[offset] = (char) ('0' + value / 1000);
        buf[offset + 1] = (char) ('0' + value / 100 % 10);
        buf[offset + 2] = (char) ('0' + value / 10 % 10);
        buf[offset + 3] = (char) ('0' + value % 10);
    }

    public static Object formatDate(Object value, BeanField beanField) {
        if (beanField == null || value == null) {
            return value;
        }
        if (StringUtils.isNullOrEmpty(beanField.getDateFormate())) {
            return value;
        }
        if (!(value instanceof Date)) {
            return value;
        }
        String format = beanField.getDateFormate();
        // 快速 codec：仅内置模式加速，自定义模式走原实现
        String fast = fastFormat((Date) value, format);
        if (fast != null) {
            return fast;
        }
        return simpleDateFormat(format).format((Date) value);
    }

    public static Object formatDate(Object value, String format) {
        if (StringUtils.isNullOrEmpty(format) || value == null) {
            return value;
        }
        if (!(value instanceof Date)) {
            return value;
        }
        // 快速 codec：仅内置模式加速，自定义模式走原实现
        String fast = fastFormat((Date) value, format);
        if (fast != null) {
            return fast;
        }
        return simpleDateFormat(format).format((Date) value);
    }

    public static String formatWithNoNewLine(String format, Object... args) {
        if (StringUtils.isNullOrEmpty(format)) {
            return null;
        } else {
            if (args == null || args.length == 0) {
                return format;
            } else {
                return String.format(format, args);
            }
        }
    }

    public static String format(String format, Object... args) {
        if (StringUtils.isNullOrEmpty(format)) {
            return null;
        } else {
            if (args == null || args.length == 0) {
                return format + "\n";
            } else {
                return String.format(format + "\n", args);
            }
        }
    }

    public static String formatAndIndent2(String format, Object... args) {
        return "  " + format(format, args);
    }

    public static String formatAndIndent4(String format, Object... args) {
        return "    " + format(format, args);
    }

    public static String formatAndIndent6(String format, Object... args) {
        return "      " + format(format, args);
    }

    public static String formatAndIndent8(String format, Object... args) {
        return "        " + format(format, args);
    }

    public static String toString(Date date) {
        if (date == null) {
            return null;
        }
        // 快速 codec：内置默认模式结构直拼，年份超门槛回退原实现
        String fast = fastFormat(date, PATTERNS[0]);
        if (fast != null) {
            return fast;
        }
        return simpleDateFormat(PATTERNS[0]).format(date);
    }

    public static Date parseDateTime(String str) {
        if (StringUtils.isNullOrEmpty(str)) {
            return null;
        }
        // 快速 codec：内置定长模式结构校验+数字直抽，不匹配回退原路径
        Long fastMillis = fastParseMillis(str, null);
        if (fastMillis != null) {
            return new Date(fastMillis);
        }
        for (String pattern : PATTERNS) {
            SimpleDateFormat formattter = simpleDateFormat(pattern);
            Date date;
            try {
                date = formattter.parse(str);
                if (date != null) {
                    return date;
                }
            } catch (Exception ignored) {
                // 当前模式不匹配，尝试下一个模式（预期回退，非异常）
            }
        }
        return null;
    }

    public static Date parseDateTime(String str, String format) {
        if (StringUtils.isNullOrEmpty(str)) {
            return null;
        }
        if (StringUtils.isNullOrEmpty(format)) {
            return parseDateTime(str);
        }
        // 快速 codec：仅内置模式加速，自定义模式走原实现
        Long fastMillis = fastParseMillis(str, format);
        if (fastMillis != null) {
            return new Date(fastMillis);
        }
        SimpleDateFormat formattter = simpleDateFormat(format);
        try {
            return formattter.parse(str);
        } catch (Exception e) {
            return null;
        }
    }

    public static LocalDate parseLocalDate(String dateStr) {
        if (StringUtils.isNullOrEmpty(dateStr)) {
            return null;
        }
        LocalDate fast = fastParseLocalDate(dateStr, null);
        if (fast != null) {
            return fast;
        }
        for (String pattern : PATTERNS) {
            try {
                return LocalDate.parse(dateStr, formatter(pattern));
            } catch (Exception ignored) {
                // 当前模式不匹配，尝试下一个模式（预期回退，非异常）
            }
        }
        return null;
    }

    public static LocalDate parseLocalDate(String dateStr, String format) {
        if (StringUtils.isNullOrEmpty(dateStr)) {
            return null;
        }
        if (StringUtils.isNullOrEmpty(format)) {
            return parseLocalDate(dateStr);
        }
        LocalDate fast = fastParseLocalDate(dateStr, format);
        if (fast != null) {
            return fast;
        }
        try {
            return LocalDate.parse(dateStr, formatter(format));
        } catch (Exception ignored) {
            // 自定义模式解析失败，返回 null（预期行为）
            return null;
        }
    }

    public static LocalTime parseLocalTime(String dateStr) {
        if (StringUtils.isNullOrEmpty(dateStr)) {
            return null;
        }
        LocalTime fast = fastParseLocalTime(dateStr, null);
        if (fast != null) {
            return fast;
        }
        for (String pattern : PATTERNS) {
            DateTimeFormatter formater = formatter(pattern);
            try {
                return LocalTime.parse(dateStr, formater);
            } catch (Exception ignored) {
                // 当前模式不匹配，尝试下一个模式（预期回退，非异常）
            }
        }
        // 回退：内置时间模式解析纯时间串（如 "12:34:56" → 12:34:56，修复默认格式下纯时间返回 null 的缺陷）
        for (String pattern : TIME_PATTERNS) {
            try {
                return LocalTime.parse(dateStr, formatter(pattern));
            } catch (Exception ignored) {
                // 当前时间模式不匹配，尝试下一个（预期回退，非异常）
            }
        }
        return null;
    }

    public static LocalTime parseLocalTime(String dateStr, String format) {
        if (StringUtils.isNullOrEmpty(dateStr)) {
            return null;
        }
        if (StringUtils.isNullOrEmpty(format)) {
            return parseLocalTime(dateStr);
        }
        LocalTime fast = fastParseLocalTime(dateStr, format);
        if (fast != null) {
            return fast;
        }
        try {
            DateTimeFormatter formater = formatter(format);
            return LocalTime.parse(dateStr, formater);
        } catch (Exception ignored) {
            // 自定义模式解析失败，回退内置时间模式（修复纯时间串在默认 datetime 格式下返回 null 的缺陷）
        }
        // 回退：内置时间模式解析纯时间串（如 "12:34:56" → 12:34:56）
        for (String pattern : TIME_PATTERNS) {
            try {
                return LocalTime.parse(dateStr, formatter(pattern));
            } catch (Exception ignored) {
                // 当前时间模式不匹配，尝试下一个（预期回退，非异常）
            }
        }
        return null;
    }

    public static LocalDateTime parseLocalDateTime(String dateStr) {
        if (StringUtils.isNullOrEmpty(dateStr)) {
            return null;
        }
        LocalDateTime fast = fastParseLocalDateTime(dateStr, null);
        if (fast != null) {
            return fast;
        }
        for (String pattern : PATTERNS) {
            try {
                return LocalDateTime.parse(dateStr, formatter(pattern));
            } catch (Exception ignored) {
                // 当前模式不匹配，尝试下一个模式（预期回退，非异常）
            }
        }
        return null;
    }

    public static LocalDateTime parseLocalDateTime(String dateStr, String format) {
        if (StringUtils.isNullOrEmpty(dateStr)) {
            return null;
        }
        if (StringUtils.isNullOrEmpty(format)) {
            return parseLocalDateTime(dateStr);
        }
        // 快速 codec：仅内置模式加速，自定义模式走原实现
        LocalDateTime fast = fastParseLocalDateTime(dateStr, format);
        if (fast != null) {
            return fast;
        }
        try {
            return LocalDateTime.parse(dateStr, formatter(format));
        } catch (Exception ignored) {
            // 自定义模式解析失败，返回 null（预期行为）
            return null;
        }
    }

    public static int toPrimIntegerValue(Integer value) {
        if (value == null) {
            return 0;
        } else {
            return value;
        }
    }

    public static int[] toPrimIntegerArrayValue(Integer[] value) {
        if (value == null) {
            return new int[0];
        } else {
            int[] intArray = new int[value.length];
            for (int i = 0; i < value.length; ++i) {
                if (value[i] == null) {
                    intArray[i] = 0;
                } else {
                    intArray[i] = value[i];
                }
            }
            return intArray;
        }
    }

    public static byte toPrimByteValue(Byte value) {
        if (value == null) {
            return 0;
        } else {
            return value;
        }
    }

    public static byte[] toPrimByteArrayValue(Byte[] value) {
        if (value == null) {
            return new byte[0];
        } else {
            byte[] bytes = new byte[value.length];
            for (int i = 0; i < value.length; ++i) {
                if (value[i] == null) {
                    bytes[i] = 0;
                } else {
                    bytes[i] = value[i];
                }
            }
            return bytes;
        }
    }

    public static char toPrimCharacterValue(Character value) {
        if (value == null) {
            return 0;
        } else {
            return value;
        }
    }

    public static float toPrimFloatValue(Float value) {
        if (value == null) {
            return 0f;
        } else {
            return value;
        }
    }

    public static short toPrimShortValue(Short value) {
        if (value == null) {
            return 0;
        } else {
            return value;
        }
    }

    public static long toPrimLongValue(Long value) {
        if (value == null) {
            return 0;
        } else {
            return value;
        }
    }

    public static boolean toPrimBooleanValue(Boolean value) {
        if (value == null) {
            return false;
        } else {
            return value;
        }
    }

    public static double toPrimDoubleValue(Double value) {
        if (value == null) {
            return 0d;
        } else {
            return value;
        }
    }

    public static Integer toWrapIntegerValue(int value) {
        return value;
    }

    public static Integer[] toWrapIntegerArrayValue(int[] value) {
        if (value == null) {
            return new Integer[0];
        } else {
            Integer[] intArray = new Integer[value.length];
            for (int i = 0; i < value.length; ++i) {
                intArray[i] = value[i];
            }
            return intArray;
        }
    }

    public static Byte toWrapByteValue(byte value) {
        return value;
    }

    public static Byte[] toWrapByteArrayValue(byte[] value) {
        if (value == null) {
            return new Byte[0];
        } else {
            Byte[] bytes = new Byte[value.length];
            for (int i = 0; i < value.length; ++i) {
                bytes[i] = value[i];
            }
            return bytes;
        }
    }


    public static Character toWrapCharValue(char value) {
        return value;
    }


    public static Short toWrapShortValue(short value) {
        return value;
    }


    public static Long toWrapLongValue(long value) {
        return value;
    }


    public static Boolean toWrapBooleanValue(boolean value) {
        return value;
    }

    public static Double toWrapDoubleValue(double value) {
        return value;
    }


    public static Float toWrapFloatValue(float value) {
        return value;
    }

    public static String toHex(Number number) {
        if (number == null) {
            return null;
        } else if (number instanceof Byte
                || number instanceof Short
                || number instanceof Integer
                || number instanceof Long
                || number instanceof Double
                || number instanceof Float) {
            if (number instanceof Long) {
                return "0x" + Long.toHexString(number.longValue());
            } else if (number instanceof Double) {
                return "0x" + Double.toHexString(number.doubleValue());
            } else if (number instanceof Float) {
                return "0x" + Float.toHexString(number.floatValue());
            } else {
                return "0x" + Integer.toHexString(number.intValue());
            }
        } else {
            return null;
        }
    }

    public static String toPlain(Number number) {
        if (number == null) {
            return null;
        } else if (number instanceof Byte
                || number instanceof Short
                || number instanceof Integer
                || number instanceof Long) {
            return BigDecimal.valueOf(number.longValue()).toPlainString();
        } else {
            return BigDecimal.valueOf(number.doubleValue()).toPlainString();
        }
    }

    public static String toBinary(Number number) {
        if (number == null) {
            return null;
        } else if (number instanceof Byte
                || number instanceof Short
                || number instanceof Integer
                || number instanceof Long) {
            if (number instanceof Long) {
                return Long.toBinaryString(number.longValue());
            } else {
                return Integer.toBinaryString(number.intValue());
            }
        } else {
            return null;
        }
    }
    public static String toOctal(Number number) {
        if (number == null) {
            return null;
        } else if (number instanceof Byte
                || number instanceof Short
                || number instanceof Integer
                || number instanceof Long) {
            if (number instanceof Long) {
                return "0" + Long.toOctalString(number.longValue());
            } else {
                return "0" + Integer.toOctalString(number.intValue());
            }
        } else {
            return null;
        }
    }


    public static Boolean toBoolean(String value) {
        if (value == null) {
            return null;
        }
        if (Objects.equals(value, "1")) {
            return Boolean.TRUE;
        }
        if (Objects.equals(value, "0")) {
            return Boolean.FALSE;
        } else {
            return Boolean.valueOf(value);
        }
    }

    public static Boolean toBoolean(Number value) {
        if (value == null) {
            return null;
        }
        if (value.longValue() == 1L) {
            return Boolean.TRUE;
        } else {
            return Boolean.FALSE;
        }
    }

    public static Map<String, Object> toMap(Map<?, ?> source) {
        if ((source == null || source.isEmpty())) {
            return new HashMap<>();
        } else {
            Map<String, Object> map = new HashMap<>();
            source.forEach((key, value) -> {
                map.put(String.valueOf(key), value);
            });
            return map;
        }

    }

    public static Object setNumberScale(Object value, BeanField beanField) {
        if (beanField == null || value == null) {
            return value;
        }
        if (beanField.scale() > 0 && value instanceof BigDecimal) {
            BigDecimal bigDecimalValue = (BigDecimal) value;
            return bigDecimalValue.setScale(beanField.scale(), beanField.getRoundingMode());
        } else if (beanField.scale() > 0 && value instanceof Double) {
            BigDecimal bigDecimalValue = BigDecimal.valueOf((Double) value);
            return bigDecimalValue.setScale(beanField.scale(), beanField.getRoundingMode()).doubleValue();
        } else if (beanField.scale() > 0 && value instanceof Float) {
            BigDecimal bigDecimalValue = BigDecimal.valueOf((Float) value);
            return bigDecimalValue.setScale(beanField.scale(), beanField.getRoundingMode()).floatValue();
        } else {
            return value;
        }
    }

    public static Object setNumberScale(Object value, AutoBindField autoBind) {
        if (autoBind == null || value == null) {
            return value;
        }
        if (autoBind.scale() > 0 && value instanceof BigDecimal) {
            BigDecimal bigDecimalValue = (BigDecimal) value;
            return bigDecimalValue.setScale(autoBind.scale(), autoBind.roundingMode());
        } else if (autoBind.scale() > 0 && value instanceof Double) {
            BigDecimal bigDecimalValue = BigDecimal.valueOf((Double) value);
            return bigDecimalValue.setScale(autoBind.scale(), autoBind.roundingMode()).doubleValue();
        } else if (autoBind.scale() > 0 && value instanceof Float) {
            BigDecimal bigDecimalValue = BigDecimal.valueOf((Float) value);
            return bigDecimalValue.setScale(autoBind.scale(), autoBind.roundingMode()).floatValue();
        } else {
            return value;
        }
    }

    public static Object setNumberScale(Object value, int scale, RoundingMode roundingMode) {
        if (value == null || scale < 0) {
            return value;
        }
        RoundingMode mode = Optional.ofNullable(roundingMode).orElse(RoundingMode.HALF_UP);
        if (value instanceof BigDecimal) {
            BigDecimal bigDecimalValue = (BigDecimal) value;
            return bigDecimalValue.setScale(scale, mode);
        } else if (value instanceof Double) {
            BigDecimal bigDecimalValue = BigDecimal.valueOf((Double) value);
            return bigDecimalValue.setScale(scale, mode).doubleValue();
        } else if (value instanceof Float) {
            BigDecimal bigDecimalValue = BigDecimal.valueOf((Float) value);
            return bigDecimalValue.setScale(scale, mode).floatValue();
        } else {
            return value;
        }
    }


    public static String decimalFormat(Number number, String format) {
        if (number == null || StringUtils.isNullOrEmpty(format)) {
            return null;
        } else {
            return decimalFormatter(format).format(number);
        }
    }

    @SuppressWarnings("unchecked")
    public static <T> T castSafe(Object object) {
        return (T) object;
    }


    public static String getRecvFieldName(AutoBindField autoBind, Field field) {
        if (autoBind == null && field == null) {
            return null;
        } else if (autoBind == null) {
            return field.getName();
        } else {
            if (!StringUtils.isNullOrEmpty(autoBind.fieldName())) {
                return autoBind.fieldName();
            } else {
                return field.getName();
            }
        }
    }


    public static String getRoundingModeStr(RoundingMode roundingMode) {
        if (roundingMode == null) {
            return "java.math.RoundingMode.UP";
        } else if (roundingMode == RoundingMode.CEILING) {
            return "java.math.RoundingMode.CELLING";
        } else if (roundingMode == RoundingMode.DOWN) {
            return "java.math.RoundingMode.DOWN";
        } else if (roundingMode == RoundingMode.FLOOR) {
            return "java.math.RoundingMode.FLOOR";
        } else if (roundingMode == RoundingMode.HALF_DOWN) {
            return "java.math.RoundingMode.HALF_DOWN";
        } else if (roundingMode == RoundingMode.HALF_EVEN) {
            return "java.math.RoundingMode.HALF_EVEN";
        } else if (roundingMode == RoundingMode.HALF_UP) {
            return "java.math.RoundingMode.HALF_UP";
        } else if (roundingMode == RoundingMode.UNNECESSARY) {
            return "java.math.RoundingMode.UNNECESSARY";
        } else if (roundingMode == RoundingMode.UP) {
            return "java.math.RoundingMode.UP";
        } else {
            return "java.math.RoundingMode.UP";
        }
    }

    public static String getDisplayName(Object fieldAnnotation, Field field) {
        if (!(fieldAnnotation instanceof AutoBindField)) {
            return field.getName();
        } else {
            AutoBindField autoBind = (AutoBindField) fieldAnnotation;
            if (!StringUtils.isNullOrEmpty(autoBind.fieldName())) {
                return autoBind.fieldName();
            } else {
                return field.getName();
            }
        }
    }

    public static Object convert(Object value, Class<?> targetType) {
        ResolvableConverter resolver = ResolvableConverters.getConverter(targetType);
        try {
            Result<Object> result = resolver.convert(value, Types.getType(targetType), ResolveConfigs.defaultConfig());
            if (result == null || !result.success() || result.instance() == null) {
                return null;
            } else {
                return result.instance();
            }
        } catch (Exception e) {
            return value;
        }
    }

    public static <T> T getBeanFieldAnnotation(BeanField beanField, Class<T> annotationClass) {
        if (beanField == null || annotationClass == null) {
            return null;
        }
        if (beanField.getFieldAnnotationType() == annotationClass) {
            return CastUtils.castSafe(beanField.getFieldAnnotation());
        } else {
            return null;
        }
    }

    public static boolean deepSeek(ResolveConfig config) {
        if (!(config instanceof AutoBindResolveConfig)) {
            return false;
        } else {
            AutoBindResolveConfig autoBindResolveConfig = (AutoBindResolveConfig) config;
            return autoBindResolveConfig.deepSeek();
        }
    }

    public static String classNameToDescription(Class<?> clazz) {
        if (clazz == null) {
            return null;
        }
        String className = clazz.getName();
        return className.replace(".", "/");
    }

}
