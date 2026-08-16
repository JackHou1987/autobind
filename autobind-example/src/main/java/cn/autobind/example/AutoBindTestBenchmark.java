package cn.autobind.example;


import cn.autobind.api.AutoBind;
import cn.autobind.core.mapper.BeanMapper;
import cn.autobind.example.pojo.annotation.MapperFactory;
import cn.autobind.example.pojo.annotation.SourceWithAnnotation;
import cn.autobind.example.pojo.annotation.TargetWithAnnotation;
import cn.autobind.example.pojo.basic.SourceDeep;
import cn.hutool.core.convert.Convert;
import cn.autobind.example.pojo.basic.Source;
import cn.autobind.example.pojo.basic.Target;
import com.alibaba.fastjson.JSONObject;
import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.infra.Blackhole;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/05/15
 */
@BenchmarkMode({Mode.Throughput})               // 吞吐量模式
@OutputTimeUnit(TimeUnit.MILLISECONDS)        // 结果单位：每毫秒操作数
@Warmup(iterations = 5, time = 3, timeUnit = TimeUnit.SECONDS)  // 预热加多，确保 JIT 稳定
@Measurement(iterations = 5, time = 3, timeUnit = TimeUnit.SECONDS)
@Fork(value = 1)
@Threads(3)
@State(Scope.Thread)
public class AutoBindTestBenchmark {

    private static SourceWithAnnotation sourceWithAnnotation = new SourceWithAnnotation();

    private static Class<TargetWithAnnotation> targetWithAnnotationClass = TargetWithAnnotation.class;

    private static Source source = new Source();

    private static Class<Target> targetWithClass = Target.class;

    private static DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final BeanMapper<?> SOUECE_BEAN_TO_MAP =
            MapperFactory.SourceWithAnnotation_BEAN_TO_MAP;
    private static final BeanMapper<?> TARGET_MAP_TO_BEAN =
            MapperFactory.TargetWithAnnotation_MAP_TO_BEAN;

    @Setup(Level.Trial)
    public void init() {
        source.setAge(18);
        source.setBirthday(new Date());
        source.setId(1L);
        source.setName("jack");
        source.setMapKey("mapKey");
        source.setCreateDate(formatter.format(LocalDateTime.now()));
        source.setUpdateTime(formatter.format(LocalDateTime.now()));
        SourceDeep sourceDeep = new SourceDeep();
        Map<String, Object> map = new HashMap<>();
        map.put("age", 18);
        map.put("name", "jack");
        sourceDeep.setMap(map);
        sourceDeep.setObject("source deep");
        source.setDeep(sourceDeep);
    }

//    @Benchmark
//    public void testConversion4HutoolWithAnnotation(Blackhole bh) {
//        TargetWithAnnotation target = Convert.convert(targetWithAnnotationClass, sourceWithAnnotation);
//        bh.consume(target);
//    }
//
//    @Benchmark
//    public void testConversionWithAnnotation(Blackhole bh) {
//        TargetWithAnnotation target = AutoBind.convert(sourceWithAnnotation, targetWithAnnotationClass);
//        bh.consume(target);
//    }

    @Benchmark
    public void testConversion4FastJson(Blackhole bh) {
        JSONObject target = JSONObject.parseObject(JSONObject.toJSONString(source));
        bh.consume(target);
    }

    @Benchmark
    public void testConversion4Hutool(Blackhole bh) {
        Map target = Convert.convert(Map.class, source);
        bh.consume(target);
    }

    @Benchmark
    public void testConversion(Blackhole bh) {
        Map target = AutoBind.convert(source, Map.class);
        bh.consume(target);
    }

    public static void main(String[] args) throws Exception {
        source.setAge(18);
        source.setBirthday(new Date());
        source.setId(1L);
        source.setName("jack");
        source.setMapKey("mapKey");
        source.setCreateDate(formatter.format(LocalDateTime.now()));
        source.setUpdateTime(formatter.format(LocalDateTime.now()));
        SourceDeep sourceDeep = new SourceDeep();
        Map<String, Object> map = new HashMap<>();
        map.put("age", 18);
        map.put("name", "jack");
        sourceDeep.setMap(map);
        sourceDeep.setObject("source deep");
        source.setDeep(sourceDeep);
        System.out.println(JSONObject.toJSONString(Convert.convert(Map.class, source)));
        System.out.println(JSONObject.toJSONString(AutoBind.convert(source, Map.class)));
        System.out.println(JSONObject.toJSONString(source));

//        Options opt = new OptionsBuilder()
//                .include(AutoBindTestBenchmark.class.getSimpleName())
//                .addProfiler(GCProfiler.class)
//                .addProfiler(StackProfiler.class)
//                .build();
//        new Runner(opt).run();
    }

}
