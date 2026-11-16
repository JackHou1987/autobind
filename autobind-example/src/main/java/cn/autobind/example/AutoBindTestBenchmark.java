package cn.autobind.example;


import cn.autobind.api.AutoBind;
import cn.autobind.example.pojo.basic.SourceDeep;
import cn.hutool.core.convert.Convert;
import cn.autobind.example.pojo.basic.Source;
import cn.autobind.example.pojo.basic.Target;
import com.alibaba.fastjson.JSONObject;
import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.infra.Blackhole;
import org.openjdk.jmh.profile.GCProfiler;
import org.openjdk.jmh.profile.StackProfiler;
import org.openjdk.jmh.runner.Runner;
import org.openjdk.jmh.runner.options.Options;
import org.openjdk.jmh.runner.options.OptionsBuilder;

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

    private static final Source source = new Source();

    private static final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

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

    @Benchmark
    public void testConversion4FastJson(Blackhole bh) {
        Target target = JSONObject.parseObject(JSONObject.toJSONString(source), Target.class);
        bh.consume(target);
    }

    @Benchmark
    public void testConversion4Hutool(Blackhole bh) {
        Target target = Convert.convert(Target.class, source);
        bh.consume(target);
    }

    @Benchmark
    public void testConversion(Blackhole bh) {
        Target target = AutoBind.convert(source, Target.class);
        bh.consume(target);
    }

    public static void main(String[] args) throws Exception {
        Options opt = new OptionsBuilder()
                .include(AutoBindTestBenchmark.class.getSimpleName())
                .addProfiler(GCProfiler.class)
                .addProfiler(StackProfiler.class)
                .build();
        new Runner(opt).run();
//        source.setAge(18);
//        source.setBirthday(new Date());
//        source.setId(1L);
//        source.setName("jack");
//        source.setMapKey("mapKey");
//        source.setCreateDate(formatter.format(LocalDateTime.now()));
//        source.setUpdateTime(formatter.format(LocalDateTime.now()));
//        SourceDeep sourceDeep = new SourceDeep();
//        Map<String, Object> map = new HashMap<>();
//        map.put("age", 18);
//        map.put("name", "jack");
//        sourceDeep.setMap(map);
//        sourceDeep.setObject("source deep");
//        source.setDeep(sourceDeep);
//        System.out.println(JSONObject.toJSONString(AutoBind.convert(source, Target.class)));
//        System.out.println(JSONObject.toJSONString(Convert.convert(Target.class, source)));
//        System.out.println(JSONObject.toJSONString(JSONObject.parseObject(JSONObject.toJSONString(source), Target.class)));
    }

}
