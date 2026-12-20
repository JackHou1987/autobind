package cn.autobind.core.converter.resolvable;

import cn.autobind.core.ResolveConfig;
import cn.autobind.core.TypeInfo;
import cn.autobind.core.converter.AbstractResolvableConverter;
import cn.autobind.core.converter.ConfigurableConverter;
import cn.autobind.core.result.Result;
import cn.autobind.core.result.DefaultResult;
import cn.autobind.core.utils.CastUtils;
import cn.autobind.core.utils.StringUtils;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.OffsetTime;
import java.time.Period;
import java.time.Year;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Calendar;
import java.util.Date;
import java.util.Objects;


/**
 * 日期converter
 * @author houqq
 * @date: 2025年7月10日
 */
public class DateConverter extends AbstractResolvableConverter {

    public static DateConverter instance = new DateConverter();

    private DateConverter() {
        registerToDateConverters();
        registerToInstantConverters();
        registerToCalendarConverters();
        registerToLocalDateConverters();
        registerToLocalTimeConverters();
        registerToLocalDateTimeConverters();
        registerToZonedDateTimeConverters();
        registerToOffsetDateTimeConverters();
        registerToOffsetTimeConverters();
        registerToDurationConverters();
        registerToPeriodConverters();
        registerToYearMonthConverters();
        registerToYearConverters();
    }


    @Override
    protected <T> Result<T> doConvert(Object source, TypeInfo targetType, ResolveConfig config) {
        if (source == null) {
            return DefaultResult.successResult();
        } else {
            Class<?> targetClass = targetType.resolve();
            try {
                ConfigurableConverter<Object, Object> converter = CastUtils.castSafe(getConfigurableConverter(source.getClass(), targetClass));
                if (converter == null) {
                    throw new IllegalStateException("can not convert source to number");
                } else {
                    return DefaultResult.successResult(CastUtils.castSafe(converter.convert(source, config)));
                }
            } catch (Exception e) {
                return DefaultResult.errorResult(e.getMessage());
            }
        }
    }

    private void registerToDateConverters() {
        registerConfigurableConverter(String.class, Date.class, (value, config) -> CastUtils.parseDateTime(value, config.dateFormat()));
        registerConfigurableConverter(Date.class, Date.class, (value, config) -> value);
        registerConfigurableConverter(Instant.class, Date.class, (value, config) -> Date.from(value));
        registerConfigurableConverter(LocalDate.class, Date.class, (value, config) -> Date.from(value.atStartOfDay(ZoneId.systemDefault()).toInstant()));
        registerConfigurableConverter(LocalTime.class, Date.class, (value, config) -> {
            Instant instant = LocalDate.now().atTime(value).atZone(ZoneId.systemDefault()).toInstant();
            return Date.from(instant);
        });
        registerConfigurableConverter(LocalDateTime.class, Date.class, (value, config) -> Date.from(value.atZone(ZoneId.systemDefault()).toInstant()));
        registerConfigurableConverter(Calendar.class, Date.class, (value, config) -> value.getTime());
        registerConfigurableConverter(ZonedDateTime.class, Date.class, (value, config) -> Date.from(value.toInstant()));
        registerConfigurableConverter(OffsetDateTime.class, Date.class, (value, config) -> Date.from(value.toInstant()));
        registerConfigurableConverter(OffsetTime.class, Date.class, (value, config) -> {
            Instant instant = LocalDate.now().atTime(value).toInstant();
            return Date.from(instant);
        });
        registerConfigurableConverter(Long.class, Date.class, (value, config) -> new Date(value));
        registerConfigurableConverter(long.class, Date.class, (value, config) -> new Date(value));
    }


    private void registerToInstantConverters() {
        registerConfigurableConverter(String.class, Instant.class, (value, config) -> Objects.requireNonNull(CastUtils.parseDateTime(value, config.dateFormat())).toInstant());
        registerConfigurableConverter(Instant.class, Instant.class, (value, config) -> value);
        registerConfigurableConverter(Date.class, Instant.class, (value, config) -> value.toInstant());
        registerConfigurableConverter(LocalDate.class, Instant.class, (value, config) -> value.atStartOfDay().atZone(ZoneId.systemDefault()).toInstant());
        registerConfigurableConverter(LocalTime.class, Instant.class, (value, config) -> LocalDate.now().atTime(value).atZone(ZoneId.systemDefault()).toInstant());
        registerConfigurableConverter(LocalDateTime.class, Instant.class, (value, config) -> value.atZone(ZoneId.systemDefault()).toInstant());
        registerConfigurableConverter(Calendar.class, Instant.class, (value, config) -> value.getTime().toInstant());
        registerConfigurableConverter(ZonedDateTime.class, Instant.class, (value, config) -> value.toInstant());
        registerConfigurableConverter(OffsetDateTime.class, Instant.class, (value, config) -> value.toInstant());
        registerConfigurableConverter(OffsetTime.class, Instant.class, (value, config) -> LocalDate.now().atTime(value).toInstant());
    }

    private void registerToCalendarConverters() {
        registerConfigurableConverter(String.class, Calendar.class, (value, config) -> {
            Calendar calendar = Calendar.getInstance();
            calendar.setTime(Objects.requireNonNull(CastUtils.parseDateTime(value, config.dateFormat())));
            return calendar;
        });
        registerConfigurableConverter(Instant.class, Calendar.class, (value, config) -> {
            Calendar calendar = Calendar.getInstance();
            calendar.setTime(Date.from(value));
            return calendar;
        });
        registerConfigurableConverter(Calendar.class, Calendar.class, (value, config) -> value);
        registerConfigurableConverter(Date.class, Calendar.class, (value, config) -> {
            Calendar calendar = Calendar.getInstance();
            calendar.setTime(value);
            return calendar;
        });
        registerConfigurableConverter(LocalDate.class, Calendar.class, (value, config) -> {
            Instant instant = value.atStartOfDay(ZoneId.systemDefault()).toInstant();
            Calendar calendar = Calendar.getInstance();
            calendar.setTime(Date.from(instant));
            return calendar;
        });
        registerConfigurableConverter(LocalTime.class, Calendar.class, (value, config) -> {
            Instant instant = LocalDate.now().atTime(value).atZone(ZoneId.systemDefault()).toInstant();
            Calendar calendar = Calendar.getInstance();
            calendar.setTime(Date.from(instant));
            return calendar;
        });
        registerConfigurableConverter(LocalDateTime.class, Calendar.class, (value, config) -> {
            Instant instant = value.atZone(ZoneId.systemDefault()).toInstant();
            Calendar calendar = Calendar.getInstance();
            calendar.setTime(Date.from(instant));
            return calendar;
        });
        registerConfigurableConverter(ZonedDateTime.class, Calendar.class, (value, config) -> {
            Calendar calendar = Calendar.getInstance();
            calendar.setTime(Date.from(value.toInstant()));
            return calendar;
        });
        registerConfigurableConverter(OffsetDateTime.class, Calendar.class, (value, config) -> {
            Calendar calendar = Calendar.getInstance();
            calendar.setTime(Date.from(value.toInstant()));
            return calendar;
        });
        registerConfigurableConverter(OffsetTime.class, Calendar.class, (value, config) -> {
            Calendar calendar = Calendar.getInstance();
            calendar.setTime(Date.from(LocalDate.now().atTime(value).toInstant()));
            return calendar;
        });
        registerConfigurableConverter(Long.class, Calendar.class, (value, config) -> {
            Calendar calendar = Calendar.getInstance();
            calendar.setTimeInMillis(value);
            return calendar;
        });
        registerConfigurableConverter(long.class, Calendar.class, (value, config) -> {
            Calendar calendar = Calendar.getInstance();
            calendar.setTimeInMillis(value);
            return calendar;
        });
    }

    private void registerToLocalDateConverters() {
        registerConfigurableConverter(String.class, LocalDate.class, (value, config) -> CastUtils.parseLocalDate(value, config.dateFormat()));
        registerConfigurableConverter(Instant.class, LocalDate.class, (value, config) -> value.atZone(ZoneId.systemDefault()).toLocalDate());
        registerConfigurableConverter(Calendar.class, LocalDate.class, (value, config) -> value.toInstant().atZone(ZoneId.systemDefault()).toLocalDate());
        registerConfigurableConverter(Date.class, LocalDate.class, (value, config) -> value.toInstant().atZone(ZoneId.systemDefault()).toLocalDate());
        registerConfigurableConverter(LocalDate.class, LocalDate.class, (value, config) -> value);
        registerConfigurableConverter(LocalTime.class, LocalDate.class, (value, config) -> LocalDate.now());
        registerConfigurableConverter(LocalDateTime.class, LocalDate.class, (value, config) -> value.toLocalDate());
        registerConfigurableConverter(ZonedDateTime.class, LocalDate.class, (value, config) -> value.toLocalDate());
        registerConfigurableConverter(OffsetDateTime.class, LocalDate.class, (value, config) -> value.toLocalDate());
        registerConfigurableConverter(OffsetTime.class, LocalDate.class, (value, config) -> LocalDate.now());
    }

    private void registerToLocalTimeConverters() {
        registerConfigurableConverter(String.class, LocalTime.class, (value, config) -> CastUtils.parseLocalTime(value, config.dateFormat()));
        registerConfigurableConverter(Instant.class, LocalTime.class, (value, config) -> value.atZone(ZoneId.systemDefault()).toLocalTime());
        registerConfigurableConverter(Calendar.class, LocalTime.class, (value, config) -> value.toInstant().atZone(ZoneId.systemDefault()).toLocalTime());
        registerConfigurableConverter(Date.class, LocalTime.class, (value, config) -> value.toInstant().atZone(ZoneId.systemDefault()).toLocalTime());
        registerConfigurableConverter(LocalDate.class, LocalTime.class, (value, config) -> LocalDate.now().atStartOfDay().toLocalTime());
        registerConfigurableConverter(LocalTime.class, LocalTime.class, (value, config) -> value);
        registerConfigurableConverter(LocalDateTime.class, LocalTime.class, (value, config) -> value.toLocalTime());
        registerConfigurableConverter(ZonedDateTime.class, LocalTime.class, (value, config) -> value.toLocalTime());
        registerConfigurableConverter(OffsetDateTime.class, LocalTime.class, (value, config) -> value.toLocalTime());
        registerConfigurableConverter(OffsetTime.class, LocalTime.class, (value, config) -> value.toLocalTime());
    }

    private void registerToLocalDateTimeConverters() {
        registerConfigurableConverter(String.class, LocalDateTime.class, (value, config) -> CastUtils.parseLocalDateTime(value, config.dateFormat()));
        registerConfigurableConverter(Instant.class, LocalDateTime.class, (value, config) -> value.atZone(ZoneId.systemDefault()).toLocalDateTime());
        registerConfigurableConverter(Calendar.class, LocalDateTime.class, (value, config) -> value.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime());
        registerConfigurableConverter(Date.class, LocalDateTime.class, (value, config) -> value.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime());
        registerConfigurableConverter(LocalDate.class, LocalDateTime.class, (value, config) -> value.atStartOfDay());
        registerConfigurableConverter(LocalTime.class, LocalDateTime.class, (value, config) -> LocalDate.now().atTime(value));
        registerConfigurableConverter(LocalDateTime.class, LocalDateTime.class, (value, config) -> value);
        registerConfigurableConverter(ZonedDateTime.class, LocalDateTime.class, (value, config) -> value.toLocalDateTime());
        registerConfigurableConverter(OffsetDateTime.class, LocalDateTime.class, (value, config) -> value.toLocalDateTime());
        registerConfigurableConverter(OffsetTime.class, LocalDateTime.class, (value, config) -> value.atDate(LocalDate.now()).toLocalDateTime());
    }

    private void registerToZonedDateTimeConverters() {
        registerConfigurableConverter(String.class, ZonedDateTime.class, (value, config) -> {
            Date date = CastUtils.parseDateTime(value, config.dateFormat());
            if (date == null) {
                return null;
            } else {
                Instant instant = date.toInstant();
                return instant.atZone(ZoneId.systemDefault());
            }
        });
        registerConfigurableConverter(Instant.class, ZonedDateTime.class, (value, config) -> value.atZone(ZoneId.systemDefault()));
        registerConfigurableConverter(Calendar.class, ZonedDateTime.class, (value, config) -> value.toInstant().atZone(ZoneId.systemDefault()));
        registerConfigurableConverter(Date.class, ZonedDateTime.class, (value, config) -> value.toInstant().atZone(ZoneId.systemDefault()));
        registerConfigurableConverter(LocalDate.class, ZonedDateTime.class, (value, config) -> value.atStartOfDay(ZoneId.systemDefault()));
        registerConfigurableConverter(LocalTime.class, ZonedDateTime.class, (value, config) -> value.atDate(LocalDate.now()).atZone(ZoneId.systemDefault()));
        registerConfigurableConverter(LocalDateTime.class, ZonedDateTime.class, (value, config) -> value.atZone(ZoneId.systemDefault()));
        registerConfigurableConverter(ZonedDateTime.class, ZonedDateTime.class, (value, config) -> value);
        registerConfigurableConverter(OffsetDateTime.class, ZonedDateTime.class, (value, config) -> value.toZonedDateTime());
        registerConfigurableConverter(OffsetTime.class, ZonedDateTime.class, (value, config) -> value.atDate(LocalDate.now()).toZonedDateTime());
    }

    private void registerToOffsetDateTimeConverters() {
        registerConfigurableConverter(String.class, OffsetDateTime.class, (value, config) -> {
            Date date = CastUtils.parseDateTime(value, config.dateFormat());
            if (date == null) {
                return null;
            } else {
                return date.toInstant().atZone(ZoneId.systemDefault()).toOffsetDateTime();
            }
        });
        registerConfigurableConverter(Instant.class, OffsetDateTime.class, (value, config) -> value.atZone(ZoneId.systemDefault()).toOffsetDateTime());
        registerConfigurableConverter(Calendar.class, OffsetDateTime.class, (value, config) -> value.toInstant().atZone(ZoneId.systemDefault()).toOffsetDateTime());
        registerConfigurableConverter(Date.class, OffsetDateTime.class, (value, config) -> value.toInstant().atZone(ZoneId.systemDefault()).toOffsetDateTime());
        registerConfigurableConverter(LocalDate.class, OffsetDateTime.class, (value, config) -> value.atStartOfDay(ZoneId.systemDefault()).toOffsetDateTime());
        registerConfigurableConverter(LocalTime.class, OffsetDateTime.class, (value, config) -> value.atDate(LocalDate.now()).atZone(ZoneId.systemDefault()).toOffsetDateTime());
        registerConfigurableConverter(LocalDateTime.class, OffsetDateTime.class, (value, config) -> value.atZone(ZoneId.systemDefault()).toOffsetDateTime());
        registerConfigurableConverter(ZonedDateTime.class, OffsetDateTime.class, (value, config) -> value.toOffsetDateTime());
        registerConfigurableConverter(OffsetDateTime.class, OffsetDateTime.class, (value, config) -> value);
        registerConfigurableConverter(OffsetTime.class, OffsetDateTime.class, (value, config) -> value.atDate(LocalDate.now()));
    }

    private void registerToOffsetTimeConverters() {
        registerConfigurableConverter(String.class, OffsetTime.class, (value, config) -> {
            // 优先：完整 datetime 解析后提取 OffsetTime（既有语义，如 "2026-05-15 12:34:56"）
            Date date = CastUtils.parseDateTime(value, config.dateFormat());
            if (date != null) {
                return date.toInstant().atZone(ZoneId.systemDefault()).toOffsetDateTime().toOffsetTime();
            }
            // 回退：偏移时间串（如 "12:34:56+08:00"）按 ISO 解析（修复纯偏移时间串返回 null 的缺陷）
            try {
                return OffsetTime.parse(value);
            } catch (Exception ignored) {
                return null;
            }
        });
        registerConfigurableConverter(Instant.class, OffsetTime.class, (value, config) -> value.atZone(ZoneId.systemDefault()).toOffsetDateTime().toOffsetTime());
        registerConfigurableConverter(Calendar.class, OffsetTime.class, (value, config) -> value.toInstant().atZone(ZoneId.systemDefault()).toOffsetDateTime().toOffsetTime());
        registerConfigurableConverter(Date.class, OffsetTime.class, (value, config) -> value.toInstant().atZone(ZoneId.systemDefault()).toOffsetDateTime().toOffsetTime());
        registerConfigurableConverter(LocalDate.class, OffsetTime.class, (value, config) -> value.atStartOfDay(ZoneId.systemDefault()).toOffsetDateTime().toOffsetTime());
        registerConfigurableConverter(LocalTime.class, OffsetTime.class, (value, config) -> value.atDate(LocalDate.now()).atZone(ZoneId.systemDefault()).toOffsetDateTime().toOffsetTime());
        registerConfigurableConverter(LocalDateTime.class, OffsetTime.class, (value, config) -> value.atZone(ZoneId.systemDefault()).toOffsetDateTime().toOffsetTime());
        registerConfigurableConverter(ZonedDateTime.class, OffsetTime.class, (value, config) -> value.toOffsetDateTime().toOffsetTime());
        registerConfigurableConverter(OffsetDateTime.class, OffsetTime.class, (value, config) -> value.toOffsetTime());
        registerConfigurableConverter(OffsetTime.class, OffsetTime.class, (value, config) -> value);
    }

    /**
     * Duration 转换：String 源按 ISO-8601（如 "PT1H30M"）解析；
     * 秒数源按秒解释；Duration 同类型直传
     */
    private void registerToDurationConverters() {
        registerConfigurableConverter(String.class, Duration.class, (value, config) -> {
            if (StringUtils.isNullOrEmpty(value)) {
                return null;
            }
            try {
                return Duration.parse(value);
            } catch (Exception ignored) {
                return null;
            }
        });
        registerConfigurableConverter(Number.class, Duration.class, (value, config) -> Duration.ofSeconds(value.longValue()));
        registerConfigurableConverter(Duration.class, Duration.class, (value, config) -> value);
    }

    /**
     * Period 转换：String 源按 ISO-8601（如 "P1Y2M3D"）解析；Period 同类型直传
     */
    private void registerToPeriodConverters() {
        registerConfigurableConverter(String.class, Period.class, (value, config) -> {
            if (StringUtils.isNullOrEmpty(value)) {
                return null;
            }
            try {
                return Period.parse(value);
            } catch (Exception ignored) {
                return null;
            }
        });
        registerConfigurableConverter(Period.class, Period.class, (value, config) -> value);
    }

    /**
     * YearMonth 转换：String 源按 ISO-8601（如 "2026-05"）或默认日期格式提取年月；
     * LocalDate/LocalDateTime 源提取年月；YearMonth 同类型直传
     */
    private void registerToYearMonthConverters() {
        registerConfigurableConverter(String.class, YearMonth.class, (value, config) -> {
            if (StringUtils.isNullOrEmpty(value)) {
                return null;
            }
            try {
                return YearMonth.parse(value);
            } catch (Exception ignored) {
                // 回退：完整日期串按默认格式解析后提取年月
            }
            Date date = CastUtils.parseDateTime(value, config.dateFormat());
            if (date == null) {
                return null;
            }
            java.time.LocalDate localDate = date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
            return YearMonth.from(localDate);
        });
        registerConfigurableConverter(LocalDate.class, YearMonth.class, (value, config) -> YearMonth.from(value));
        registerConfigurableConverter(LocalDateTime.class, YearMonth.class, (value, config) -> YearMonth.from(value));
        registerConfigurableConverter(YearMonth.class, YearMonth.class, (value, config) -> value);
    }

    /**
     * Year 转换：String 源按四位年份（如 "2026"）或默认日期格式提取年份；
     * LocalDate/LocalDateTime 源提取年份；Year 同类型直传
     */
    private void registerToYearConverters() {
        registerConfigurableConverter(String.class, Year.class, (value, config) -> {
            if (StringUtils.isNullOrEmpty(value)) {
                return null;
            }
            // 四位年份直解析
            if (value.length() == 4) {
                try {
                    return Year.of(Integer.parseInt(value));
                } catch (Exception ignored) {
                    // 非数字，回退日期解析
                }
            }
            Date date = CastUtils.parseDateTime(value, config.dateFormat());
            if (date == null) {
                return null;
            }
            java.time.LocalDate localDate = date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
            return Year.of(localDate.getYear());
        });
        registerConfigurableConverter(LocalDate.class, Year.class, (value, config) -> Year.of(value.getYear()));
        registerConfigurableConverter(LocalDateTime.class, Year.class, (value, config) -> Year.of(value.getYear()));
        registerConfigurableConverter(Year.class, Year.class, (value, config) -> value);
    }
}
