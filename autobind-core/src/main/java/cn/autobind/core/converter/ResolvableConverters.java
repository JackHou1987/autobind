package cn.autobind.core.converter;

import cn.autobind.core.TypeInfo;
import cn.autobind.core.converter.resolvable.*;
import cn.autobind.core.utils.TypeUtils;

import java.io.File;
import java.lang.ref.SoftReference;
import java.lang.ref.WeakReference;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.WildcardType;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.net.URI;
import java.net.URL;
import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.nio.file.Path;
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
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Calendar;
import java.util.Collection;
import java.util.Date;
import java.util.Deque;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Hashtable;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NavigableMap;
import java.util.NavigableSet;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.PriorityQueue;
import java.util.Properties;
import java.util.Queue;
import java.util.Set;
import java.util.SortedMap;
import java.util.SortedSet;
import java.util.TimeZone;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ConcurrentNavigableMap;
import java.util.concurrent.Future;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.ConcurrentSkipListSet;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicIntegerArray;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicLongArray;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.atomic.AtomicReferenceArray;
import java.util.stream.Stream;


/**
 * @ClassName: TypeValueResolvers
 * @Description: resolver 工厂
 * @author houqq
 * @date: 2025年6月17日
 *
 */
public class ResolvableConverters {

    private static final Map<Class<?>, ResolvableConverter> resolvableConverters = new ConcurrentHashMap<>();

    private static final Class<?>[] DATE_TYPES = new Class<?> [] {Date.class, Instant.class,
            LocalDate.class, LocalTime.class, LocalDateTime.class, Calendar.class,
            ZonedDateTime.class, OffsetDateTime.class, OffsetTime.class,
            Duration.class, Period.class, YearMonth.class, Year.class};

    private static final Class<?>[] sqlDateTypes = new Class<?> [] {java.sql.Date.class, java.sql.Time.class,
            java.sql.Timestamp.class};

    private static final Class<?>[] numberTypes = new Class<?> [] {byte.class, Byte.class,
            short.class, Short.class, int.class, Integer.class, long.class,
            Long.class, float.class, Float.class, double.class, Double.class,
            BigInteger.class, BigDecimal.class, OptionalInt.class,
            OptionalDouble.class, OptionalLong.class};

    private static final Class<?>[] genericTypes = new Class<?> [] {Optional.class, ThreadLocal.class,
            SoftReference.class, WeakReference.class, AtomicReference.class, Stream.class, CompletableFuture.class};

    private static final Class<?>[] stringTypes = new Class<?> [] {String.class, char[].class,
            StringBuffer.class, StringBuilder.class, char.class, Character.class};

    private static final Class<?>[] normalTypes = new Class<?> [] {UUID.class, URL.class,
            URI.class, File.class, Charset.class, Locale.class,
            ZoneId.class, Class.class, Path.class, Boolean.class, boolean.class,
            ByteBuffer.class, TimeZone.class, EnumSet.class, EnumMap.class, BitSet.class};

    private static final Class<?>[] atomicTypes = new Class<?> [] {AtomicIntegerArray.class,
            AtomicLongArray.class, AtomicReferenceArray.class,
            AtomicLong.class, AtomicInteger.class, AtomicBoolean.class};

    /**
     * 可实例化的接口白名单：assignable 回溯仅放行 Spring CollectionFactory
     * 支持实例化的接口（具体类一律有反射实例化兜底），
     * 其余接口（如 BlockingQueue）不参与回溯，保持 converter not found 的明确失败语义
     */
    private static final Set<Class<?>> INSTANTIABLE_INTERFACES = new HashSet<>(Arrays.asList(
            Collection.class, List.class, Set.class, SortedSet.class, NavigableSet.class,
            Queue.class, Deque.class, Map.class, SortedMap.class, NavigableMap.class, ConcurrentMap.class));

    static {
        resolvableConverters.put(Collection.class, CollectionConverter.instance);
        resolvableConverters.put(List.class, CollectionConverter.instance);
        resolvableConverters.put(ArrayList.class, CollectionConverter.instance);
        resolvableConverters.put(LinkedList.class, CollectionConverter.instance);
        resolvableConverters.put(CopyOnWriteArrayList.class, CollectionConverter.instance);
        resolvableConverters.put(Set.class, CollectionConverter.instance);
        resolvableConverters.put(SortedSet.class, CollectionConverter.instance);
        resolvableConverters.put(NavigableSet.class, CollectionConverter.instance);
        resolvableConverters.put(LinkedHashSet.class, CollectionConverter.instance);
        resolvableConverters.put(TreeSet.class, CollectionConverter.instance);
        resolvableConverters.put(HashSet.class, CollectionConverter.instance);
        resolvableConverters.put(CopyOnWriteArraySet.class, CollectionConverter.instance);
        // Queue/Deque 族此前未注册，字段级转换报 converter not found
        resolvableConverters.put(Queue.class, CollectionConverter.instance);
        resolvableConverters.put(Deque.class, CollectionConverter.instance);
        resolvableConverters.put(ArrayDeque.class, CollectionConverter.instance);
        resolvableConverters.put(PriorityQueue.class, CollectionConverter.instance);
        resolvableConverters.put(ConcurrentLinkedQueue.class, CollectionConverter.instance);
        resolvableConverters.put(ConcurrentSkipListSet.class, CollectionConverter.instance);
        resolvableConverters.put(Map.class, MapConverter.instance);
        resolvableConverters.put(SortedMap.class, MapConverter.instance);
        resolvableConverters.put(NavigableMap.class, MapConverter.instance);
        resolvableConverters.put(TreeMap.class, MapConverter.instance);
        resolvableConverters.put(HashMap.class, MapConverter.instance);
        resolvableConverters.put(LinkedHashMap.class, MapConverter.instance);
        resolvableConverters.put(ConcurrentHashMap.class, MapConverter.instance);
        // 并发/遗留 Map 容器此前未注册，字段级转换报 converter not found
        resolvableConverters.put(ConcurrentMap.class, MapConverter.instance);
        resolvableConverters.put(ConcurrentNavigableMap.class, MapConverter.instance);
        resolvableConverters.put(ConcurrentSkipListMap.class, MapConverter.instance);
        resolvableConverters.put(Hashtable.class, MapConverter.instance);
        resolvableConverters.put(Properties.class, MapConverter.instance);
        resolvableConverters.put(WeakHashMap.class, MapConverter.instance);
        resolvableConverters.put(IdentityHashMap.class, MapConverter.instance);
        for (Class<?> dateType : DATE_TYPES) {
            resolvableConverters.put(dateType, DateConverter.instance);
        }
        for (Class<?> dateType : sqlDateTypes) {
            resolvableConverters.put(dateType, SqlDateConverter.instance);
        }
        for (Class<?> numberType : numberTypes) {
            resolvableConverters.put(numberType, NumberConverter.instance);
        }
        for (Class<?> genericType : genericTypes) {
            resolvableConverters.put(genericType, ParameterizedTypeConverter.instance);
        }
        for (Class<?> stringType : stringTypes) {
            resolvableConverters.put(stringType, StringConverter.instance);
        }
        // CharSequence 接口目标由 StringConverter 承接（返回 String，String 实现 CharSequence）
        resolvableConverters.put(CharSequence.class, StringConverter.instance);
        // Future/CompletionStage 为 CompletableFuture 父接口，由 ParameterizedTypeConverter 承接
        resolvableConverters.put(Future.class, ParameterizedTypeConverter.instance);
        resolvableConverters.put(CompletionStage.class, ParameterizedTypeConverter.instance);
        for (Class<?> normalType : normalTypes) {
            resolvableConverters.put(normalType, NormalConverter.instance);
        }
        for (Class<?> atomicType : atomicTypes) {
            resolvableConverters.put(atomicType, AtomicConverter.instance);
        }
        // byte[]/Byte[] 目标由 ClassBytesConverter 承接：Class 源读取 .class 字节内容，
        // 非 Class 源回退 ArrayConverter 既有数组语义（精确注册优先于 resolveConverter 的数组回溯）
        resolvableConverters.put(byte[].class, ClassBytesConverter.instance);
        resolvableConverters.put(Byte[].class, ClassBytesConverter.instance);
        resolvableConverters.put(Object.class, ObjectConverter.instance);
    }
    /**
     * @Title: getResolver
     * @Description: 获得目标Type value resolver
     * @param: targetClass
     * @return: TypeValueResolver
     */
    public static ResolvableConverter getConverter(Class<?> targetClass) {
        if (targetClass == null) {
            return null;
        }
        ResolvableConverter valueResolver = resolvableConverters.get(targetClass);
        if (valueResolver != null) {
            return valueResolver;
        }
        // 未精确命中时一次性解析并缓存：assignable/数组/枚举/JavaBean 的结果
        // 都落入注册表，后续同 target 精确命中，热路径零遍历
        return resolvableConverters.computeIfAbsent(targetClass, ResolvableConverters::resolveConverter);
    }

    /**
     * 精确匹配未命中时的解析顺序：
     * <ol>
     * <li>assignable 回溯（如 Deque/自定义 List 子类 → CollectionConverter）：
     *     Object.class 仅精确匹配生效、永不参与回溯，否则会拦截一切类型</li>
     * <li>数组 → ArrayConverter</li>
     * <li>枚举 → EnumConverter</li>
     * <li>JavaBean → JavaBeanConverter</li>
     * <li>其余返回 null（computeIfAbsent 对 null 不缓存，保持原有"找不到转换器"语义）</li>
     * </ol>
     */
    private static ResolvableConverter resolveConverter(Class<?> targetClass) {
        if (!targetClass.isInterface() || INSTANTIABLE_INTERFACES.contains(targetClass)) {
            ResolvableConverter assignable = findMostSpecificAssignable(targetClass);
            if (assignable != null) {
                return assignable;
            }
        }
        if (TypeUtils.isArrayClass(targetClass)) {
            return ArrayConverter.instance;
        } else if (TypeUtils.isEnumClass(targetClass)) {
            return EnumConverter.instance;
        } else if (TypeUtils.isJavaBeanClass(targetClass)) {
            return JavaBeanConverter.instance;
        } else {
            return null;
        }
    }

    /**
     * 在注册表中查找 targetClass 的 assignable 命中，多命中时取最具体 key
     * （key 是其他命中 key 的子类时覆盖；兄弟关系保持首个命中）。
     * 遍历为只读弱一致，处于外层 computeIfAbsent 映射函数内也不产生同 map 写操作，无递归风险
     */
    private static ResolvableConverter findMostSpecificAssignable(Class<?> targetClass) {
        ResolvableConverter best = null;
        Class<?> bestKey = null;
        for (Map.Entry<Class<?>, ResolvableConverter> entry : resolvableConverters.entrySet()) {
            Class<?> key = entry.getKey();
            if (key == Object.class || !key.isAssignableFrom(targetClass)) {
                continue;
            }
            if (bestKey == null || bestKey.isAssignableFrom(key)) {
                bestKey = key;
                best = entry.getValue();
            }
        }
        return best;
    }

    /**
     * @Title: getResolver
     * @Description: 获得目标Type value resolver,如果该field type为泛型，则返回VariableValueResolver
     * @param: targetClass
     * @return: TypeValueResolver
     */
    public static ResolvableConverter getConverter(TypeInfo typeInfo) {
        if (typeInfo == null) {
            throw new IllegalArgumentException("target type can not be null");
        }
        if (typeInfo.getType() instanceof TypeVariable
                || typeInfo.getType() instanceof WildcardType) {
            return VariableConverter.instance;
        }
        // resolve() 为 null（类型不可解析）时返回 null，不再触发注册表的 get(null) NPE
        return getConverter(typeInfo.resolve());
    }

}
