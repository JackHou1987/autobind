package cn.autobind.core;

import cn.autobind.api.AutoBind;
import cn.autobind.core.config.ResolveConfigs;
import cn.autobind.core.mapper.BeanMapper;
import cn.autobind.core.mapper.BeanMappers;
import cn.autobind.core.type.Types;
import org.junit.Assert;
import org.junit.Test;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * 直接转换路径（直线字节码）下 config 格式化语义的定向回归测试：
 * mapToBean 直线与 beanToBean 直线中，dateFormat/scale/decimalFormat 均
 * 经合并后的 fieldConfig 在转换器内生效后再 setter 写入，
 * 与原（非直线）路径行为一致。mapper 类名断言确认测试确实命中直线生成。
 *
 * @author houqq
 * @version 1.0.0
 */
public class DirectPathFormatSemanticsTest {

    // ==================== 测试 POJO（无校验注解/无 deepSeek，命中直线门控） ====================

    public static class FmtSource {
        private Date birthday;
        private String amount;
        private BigDecimal plainDecimal;
        private Date srcDate;

        public Date getBirthday() {
            return birthday;
        }

        public void setBirthday(Date birthday) {
            this.birthday = birthday;
        }

        public String getAmount() {
            return amount;
        }

        public void setAmount(String amount) {
            this.amount = amount;
        }

        public BigDecimal getPlainDecimal() {
            return plainDecimal;
        }

        public void setPlainDecimal(BigDecimal plainDecimal) {
            this.plainDecimal = plainDecimal;
        }

        public Date getSrcDate() {
            return srcDate;
        }

        public void setSrcDate(Date srcDate) {
            this.srcDate = srcDate;
        }
    }

    public static class FmtTarget {
        private String birthday;
        private BigDecimal amount;
        private String plainDecimal;
        @cn.autobind.core.AutoBindField(dateFormat = "yyyy/MM/dd", fieldName = "srcDate")
        private String fmtDate;

        public String getBirthday() {
            return birthday;
        }

        public void setBirthday(String birthday) {
            this.birthday = birthday;
        }

        public BigDecimal getAmount() {
            return amount;
        }

        public void setAmount(BigDecimal amount) {
            this.amount = amount;
        }

        public String getPlainDecimal() {
            return plainDecimal;
        }

        public void setPlainDecimal(String plainDecimal) {
            this.plainDecimal = plainDecimal;
        }

        public String getFmtDate() {
            return fmtDate;
        }

        public void setFmtDate(String fmtDate) {
            this.fmtDate = fmtDate;
        }
    }

    public static class AnnoBeanSource {
        @cn.autobind.core.AutoBindField(dateFormat = "yyyy/MM/dd")
        private Date srcDate;

        public Date getSrcDate() {
            return srcDate;
        }

        public void setSrcDate(Date srcDate) {
            this.srcDate = srcDate;
        }
    }

    public static class AnnoBeanTarget {
        private String srcDate;

        public String getSrcDate() {
            return srcDate;
        }

        public void setSrcDate(String srcDate) {
            this.srcDate = srcDate;
        }
    }

    private FmtSource fmtSource() throws ParseException {
        FmtSource source = new FmtSource();
        source.setBirthday(parse("2026-05-15 12:34:56"));
        source.setAmount("27.639");
        source.setPlainDecimal(new BigDecimal("36978.689"));
        source.setSrcDate(parse("2026-05-15 12:34:56"));
        return source;
    }

    private Date parse(String text) throws ParseException {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(text);
    }

    private Map<String, Object> fmtMap() {
        Map<String, Object> map = new HashMap<>();
        map.put("birthday", new Date(parseDate("2026-05-15 12:34:56")));
        map.put("amount", "27.639");
        map.put("plainDecimal", new BigDecimal("36978.689"));
        // target 侧 fmtDate 带 fieldName="srcDate" 注解：map→bean 取值键为 fieldName 声明的 "srcDate"
        map.put("srcDate", new Date(parseDate("2026-05-15 12:34:56")));
        return map;
    }

    private long parseDate(String text) {
        try {
            return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(text).getTime();
        } catch (ParseException e) {
            throw new IllegalStateException(e);
        }
    }

    // ==================== mapToBean 直线路径：全局 config 语义在转换器内生效后 set ====================

    @Test
    public void testMapToBeanDirectAppliesGlobalDateFormat() {
        // 确认命中 map→bean 直线生成
        BeanMapper<?> mapper = BeanMappers.getMapper(HashMap.class,
                Types.getType(FmtTarget.class), ResolveConfigs.defaultConfig().withDateFormat("yyyy-MM-dd"));
        Assert.assertTrue("should hit direct mapToBean generation: " + mapper.getClass().getName(),
                mapper.getClass().getName().contains("DirectMapper"));
        // map 中 Date 值 → target String 字段：全局 dateFormat 在 DateConverter 内生效后写入
        FmtTarget target = AutoBind.mapToBean(fmtMap(), FmtTarget.class,
                ResolveConfigs.defaultConfig().withDateFormat("yyyy-MM-dd"));
        Assert.assertEquals("2026-05-15", target.getBirthday());
    }

    @Test
    public void testMapToBeanDirectAppliesGlobalScale() {
        // map 中 String 值 → target BigDecimal 字段：全局 scale/roundingMode 在 NumberConverter 内生效后写入
        FmtTarget target = AutoBind.mapToBean(fmtMap(), FmtTarget.class,
                ResolveConfigs.defaultConfig().withScale(2).withRoundingMode(RoundingMode.DOWN));
        Assert.assertEquals(new BigDecimal("27.63"), target.getAmount());
    }

    @Test
    public void testMapToBeanDirectAppliesGlobalDecimalFormat() {
        // map 中 BigDecimal 值 → target String 字段：全局 decimalFormat 在 StringConverter 内生效后写入
        FmtTarget target = AutoBind.mapToBean(fmtMap(), FmtTarget.class,
                ResolveConfigs.defaultConfig().withDecimalFormat("#,###.00"));
        Assert.assertEquals("36,978.69", target.getPlainDecimal());
    }

    @Test
    public void testMapToBeanDirectTargetAnnotationWins() {
        // target 侧注解（yyyy/MM/dd）优先于全局（yyyy-MM-dd）
        FmtTarget target = AutoBind.mapToBean(fmtMap(), FmtTarget.class,
                ResolveConfigs.defaultConfig().withDateFormat("yyyy-MM-dd"));
        Assert.assertEquals("2026/05/15", target.getFmtDate());
        // 无注解字段仍走全局
        Assert.assertEquals("2026-05-15", target.getBirthday());
    }

    // ==================== beanToBean 直线路径 ====================

    @Test
    public void testBeanToBeanDirectAppliesGlobalDateFormat() throws ParseException {
        // 确认命中 bean→bean 直线生成
        BeanMapper<?> mapper = BeanMappers.getMapper(FmtSource.class,
                Types.getType(FmtTarget.class), ResolveConfigs.defaultConfig().withDateFormat("yyyy-MM-dd"));
        Assert.assertTrue("should hit direct beanToBean generation: " + mapper.getClass().getName(),
                mapper.getClass().getName().contains("DirectMapper"));
        // target 侧语义：Date → String，全局 dateFormat 在转换器内生效后写入
        FmtTarget target = AutoBind.convert(fmtSource(), FmtTarget.class,
                ResolveConfigs.defaultConfig().withDateFormat("yyyy-MM-dd"));
        Assert.assertEquals("2026-05-15", target.getBirthday());
        // target 侧注解优先于全局
        Assert.assertEquals("2026/05/15", target.getFmtDate());
    }

    @Test
    public void testBeanToBeanDirectAppliesGlobalScaleAndDecimal() throws ParseException {
        FmtTarget target = AutoBind.convert(fmtSource(), FmtTarget.class,
                ResolveConfigs.defaultConfig().withScale(2).withRoundingMode(RoundingMode.DOWN)
                        .withDecimalFormat("#,###.00"));
        Assert.assertEquals(new BigDecimal("27.63"), target.getAmount());
        Assert.assertEquals("36,978.69", target.getPlainDecimal());
    }

    @Test
    public void testBeanToBeanDirectSourceAnnotationRender() throws ParseException {
        // source 侧注解格式化：直线生成内联渲染（getter 读取后、转换前），
        // Date 按注解 dateFormat 渲染为字符串后写入 String 字段
        BeanMapper<?> mapper = BeanMappers.getMapper(AnnoBeanSource.class,
                Types.getType(AnnoBeanTarget.class), ResolveConfigs.defaultConfig());
        Assert.assertTrue(mapper.getClass().getName().contains("DirectMapper"));
        AnnoBeanSource source = new AnnoBeanSource();
        source.setSrcDate(parse("2026-05-15 12:34:56"));
        AnnoBeanTarget target = AutoBind.convert(source, AnnoBeanTarget.class);
        Assert.assertEquals("2026/05/15", target.getSrcDate());
    }
}
