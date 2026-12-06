package cn.autobind.example;


import cn.autobind.api.AutoBind;
import com.alibaba.fastjson.JSONObject;
import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.infra.Blackhole;
import org.openjdk.jmh.runner.Runner;
import org.openjdk.jmh.runner.options.Options;
import org.openjdk.jmh.runner.options.OptionsBuilder;

import java.time.LocalDate;
import java.util.Date;
import java.util.concurrent.TimeUnit;

/**
 * 转换成本隔离诊断基准：
 * 对比"纯标量类型字段（无日期机制）"与"带日期类型字段"两种 bean→bean 场景，
 * 并各配 fastjson 对照，用于定位剩余性能差距的来源（转换机器 vs 日期格式化/解析内部机制）。
 * 诊断用途：结论以同一次运行内的吞吐比值为准。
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
public class ConversionCostBenchmark {

    private ScalarSource scalarSource;

    private DateBeanSource dateBeanSource;

    @Setup(Level.Trial)
    public void init() {
        scalarSource = new ScalarSource();
        scalarSource.setId("1");
        scalarSource.setName("jack");
        scalarSource.setAge("25");
        scalarSource.setRate("17.39");
        scalarSource.setFlag("true");

        dateBeanSource = new DateBeanSource();
        dateBeanSource.setId(1L);
        dateBeanSource.setName("jack");
        dateBeanSource.setBirthday(new Date());
        dateBeanSource.setUpdateTime("2026-05-15 12:34:56");
        dateBeanSource.setCreateDate("2026-05-15 12:34:56");
    }

    @Benchmark
    public void scalarAutoBind(Blackhole bh) {
        bh.consume(AutoBind.convert(scalarSource, ScalarTarget.class));
    }

    @Benchmark
    public void scalarFastJson(Blackhole bh) {
        bh.consume(JSONObject.parseObject(JSONObject.toJSONString(scalarSource), ScalarTarget.class));
    }

    @Benchmark
    public void dateAutoBind(Blackhole bh) {
        bh.consume(AutoBind.convert(dateBeanSource, DateTarget.class));
    }

    @Benchmark
    public void dateFastJson(Blackhole bh) {
        bh.consume(JSONObject.parseObject(JSONObject.toJSONString(dateBeanSource), DateTarget.class));
    }

    public static void main(String[] args) throws Exception {
        Options opt = new OptionsBuilder()
                .include(ConversionCostBenchmark.class.getSimpleName())
                .build();
        new Runner(opt).run();
    }

    // ==================== 诊断 POJO ====================

    /**
     * 纯标量字段：String → Long/String/Integer/Double/Boolean，
     * 全部走 Number/String/Boolean 转换器，无日期格式化解析机制
     */
    public static class ScalarSource {

        private String id;

        private String name;

        private String age;

        private String rate;

        private String flag;

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getAge() { return age; }
        public void setAge(String age) { this.age = age; }
        public String getRate() { return rate; }
        public void setRate(String rate) { this.rate = rate; }
        public String getFlag() { return flag; }
        public void setFlag(String flag) { this.flag = flag; }
    }

    public static class ScalarTarget {

        private Long id;

        private String name;

        private Integer age;

        private Double rate;

        private Boolean flag;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public Integer getAge() { return age; }
        public void setAge(Integer age) { this.age = age; }
        public Double getRate() { return rate; }
        public void setRate(Double rate) { this.rate = rate; }
        public Boolean getFlag() { return flag; }
        public void setFlag(Boolean flag) { this.flag = flag; }
    }

    /**
     * 带日期字段：Date→String、String→Date、String→LocalDate + 2 个标量字段，
     * 与主基准 AutoBindTestBenchmark 的日期转换形态一致
     */
    public static class DateBeanSource {

        private Long id;

        private String name;

        private Date birthday;

        private String updateTime;

        private String createDate;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public Date getBirthday() { return birthday; }
        public void setBirthday(Date birthday) { this.birthday = birthday; }
        public String getUpdateTime() { return updateTime; }
        public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }
        public String getCreateDate() { return createDate; }
        public void setCreateDate(String createDate) { this.createDate = createDate; }
    }

    public static class DateTarget {

        private Long id;

        private String name;

        private String birthday;

        private Date updateTime;

        private LocalDate createDate;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getBirthday() { return birthday; }
        public void setBirthday(String birthday) { this.birthday = birthday; }
        public Date getUpdateTime() { return updateTime; }
        public void setUpdateTime(Date updateTime) { this.updateTime = updateTime; }
        public LocalDate getCreateDate() { return createDate; }
        public void setCreateDate(LocalDate createDate) { this.createDate = createDate; }
    }
}