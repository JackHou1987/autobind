package cn.autobind.example;


import cn.autobind.api.AutoBind;
import cn.autobind.example.pojo.basic.Source;
import cn.autobind.example.pojo.basic.SourceDeep;
import cn.autobind.example.pojo.basic.Target;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.infra.Blackhole;
import org.openjdk.jmh.profile.GCProfiler;
import org.openjdk.jmh.runner.Runner;
import org.openjdk.jmh.runner.options.Options;
import org.openjdk.jmh.runner.options.OptionsBuilder;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * bean→map 与 map→bean 两个方向的吞吐基准，与 fastjson2 同方向操作对比。
 * 数据形态与 AutoBindTestBenchmark 保持一致（pojo.basic.Source/Target），
 * 但 createDate 使用可与目标类型 LocalDate 匹配的干净数据，避免系统性解析失败干扰测量。
 *
 * @author houqq
 * @version 1.0.0
 */
@BenchmarkMode(Mode.Throughput)               // 吞吐量模式
@OutputTimeUnit(TimeUnit.MILLISECONDS)        // 结果单位：每毫秒操作数
@Warmup(iterations = 5, time = 3, timeUnit = TimeUnit.SECONDS)
@Measurement(iterations = 5, time = 3, timeUnit = TimeUnit.SECONDS)
@Fork(value = 1)
@Threads(3)
@State(Scope.Benchmark)
public class MapBeanBenchmark {

    private Source source;

    private Map<String, Object> map;

    @Setup(Level.Trial)
    public void init() {
        source = new Source();
        source.setId(1L);
        source.setName("jack");
        source.setAge(18);
        source.setBirthday(new Date());
        source.setUpdateTime("2026-05-15 12:34:56");
        source.setCreateDate("2026-05-15 12:34:56");
        source.setMapKey("mapKey");
        SourceDeep sourceDeep = new SourceDeep();
        Map<String, Object> deepMap = new HashMap<>();
        deepMap.put("age", 18);
        deepMap.put("name", "jack");
        sourceDeep.setMap(deepMap);
        sourceDeep.setObject("source deep");
        source.setDeep(sourceDeep);

        map = new HashMap<>();
        map.put("id", 1L);
        map.put("name", "jack");
        map.put("age", 18);
        map.put("birthday", new Date());
        map.put("updateTime", "2026-05-15 12:34:56");
        map.put("createDate", "2026-05-15 12:34:56");
        map.put("mapKey", "mapKey");
    }

    @Benchmark
    public void AutoBindBeanToMap(Blackhole bh) {
        Map<String, Object> result = AutoBind.beanToMap(source);
        bh.consume(result);
    }

    @Benchmark
    public void FastjsonBeanToMap(Blackhole bh) {
        Object result = JSON.toJSON(source);
        bh.consume(result);
    }

    @Benchmark
    public void AutoBindMapToBean(Blackhole bh) {
        Target target = AutoBind.mapToBean(map, Target.class);
        bh.consume(target);
    }

    @Benchmark
    public void FastjsonMapToBean(Blackhole bh) {
        Target target = new JSONObject(map).toJavaObject(Target.class);
        bh.consume(target);
    }

    public static void main(String[] args) throws Exception {
        Options opt = new OptionsBuilder()
                .include(MapBeanBenchmark.class.getSimpleName())
                .addProfiler(GCProfiler.class)
                .build();
        new Runner(opt).run();
    }

}