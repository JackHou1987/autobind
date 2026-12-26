package cn.autobind.core;

import cn.autobind.api.AutoBind;
import cn.autobind.core.config.ResolveConfigs;
import cn.autobind.excel.AutoBindExcelField;
import org.junit.Assert;
import org.junit.Test;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * Excel 扩展点回归测试：@AutoBindExcelField 全属性经 core 扩展点生效 + scale/ignore 修复。
 *
 * <p>背景：core 不能依赖 integrations（分层约束），@AutoBindExcelField 的字段实现与配置合并
 * 经 ServiceLoader 扩展点（BeanFieldFactory / BeanFieldConfigMerger）由 integrations 注册分派。
 * 本测试固化扩展点链路 + scale（Number→BigDecimal）+ ignore（注解无关过滤）修复语义。</p>
 *
 * <p>用 Map 模拟 ExcelReader 输出（列头为 key），免 POI 文件依赖，聚焦扩展点机制。</p>
 *
 * @author houqq
 * @version 1.0.0
 */
public class ExcelExtensionCoverageTest {

    // ==================== 测试 bean ====================

    /** excelName + dateFormat + scale + roundingMode + ignore 全属性 */
    public static class FullUser {
        @AutoBindExcelField(excelName = "姓名")
        private String name;
        @AutoBindExcelField(excelName = "生日", dateFormat = "yyyy/MM/dd")
        private Date birthday;
        @AutoBindExcelField(excelName = "金额", scale = 2, roundingMode = RoundingMode.HALF_UP)
        private BigDecimal amount;
        @AutoBindExcelField(ignore = true)
        private String secret;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public Date getBirthday() { return birthday; }
        public void setBirthday(Date birthday) { this.birthday = birthday; }
        public BigDecimal getAmount() { return amount; }
        public void setAmount(BigDecimal amount) { this.amount = amount; }
        public String getSecret() { return secret; }
        public void setSecret(String secret) { this.secret = secret; }
    }

    /** 回归：@AutoBindField(ignore=true) 此前构造抛 IllegalStateException，现应被排除不崩溃 */
    public static class IgnoreUser {
        @cn.autobind.core.AutoBindField(ignore = true)
        private String hidden;
        private String name;

        public String getHidden() { return hidden; }
        public void setHidden(String hidden) { this.hidden = hidden; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
    }

    /** 回归：@AutoBindField(fieldName) 列映射（扩展点不干扰默认路径） */
    public static class AliasUser {
        @cn.autobind.core.AutoBindField(fieldName = "姓名")
        private String name;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
    }

    /** 模拟 ExcelReader 输出：列头为 key 的 Map */
    private static Map<String, Object> excelRow() {
        Map<String, Object> row = new HashMap<>();
        row.put("姓名", "张三");
        row.put("生日", "2026/05/15");
        row.put("金额", 27.638);
        row.put("secret", "leak");
        return row;
    }

    // ==================== excelName 列映射（BeanFieldFactory 扩展点）====================

    @Test
    public void testExcelNameColumnMapping() {
        // Map 列头 "姓名" → bean.name 经 @AutoBindExcelField(excelName="姓名") 映射
        FullUser user = AutoBind.mapToBean(excelRow(), FullUser.class);
        Assert.assertEquals("张三", user.getName());
    }

    // ==================== dateFormat（BeanFieldConfigMerger 扩展点）====================

    @Test
    public void testDateFormatFromAnnotation() {
        // "生日" 列 String "2026/05/15" → Date 经 @AutoBindExcelField(dateFormat="yyyy/MM/dd") 解析
        FullUser user = AutoBind.mapToBean(excelRow(), FullUser.class);
        Assert.assertNotNull(user.getBirthday());
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.setTime(user.getBirthday());
        Assert.assertEquals(2026, cal.get(java.util.Calendar.YEAR));
        Assert.assertEquals(5, cal.get(java.util.Calendar.MONTH) + 1);
        Assert.assertEquals(15, cal.get(java.util.Calendar.DAY_OF_MONTH));
    }

    // ==================== scale（NumberConverter Number→BigDecimal 修复）====================

    @Test
    public void testScaleFromAnnotation() {
        // "金额" 列 27.638（Number）→ BigDecimal 经 @AutoBindExcelField(scale=2) 舍入为 27.64
        FullUser user = AutoBind.mapToBean(excelRow(), FullUser.class);
        Assert.assertEquals(new BigDecimal("27.64"), user.getAmount());
    }

    @Test
    public void testNumberToBigDecimalScaleDefaultUnchanged() {
        // 回归：scale=0（默认）Number→BigDecimal 不舍入（scale 修复不引入回归）
        BigDecimal bd = AutoBind.convert(27.638, BigDecimal.class);
        Assert.assertEquals(BigDecimal.valueOf(27.638), bd);
    }

    @Test
    public void testNumberToBigDecimalScaleApplied() {
        // scale>0 时 Number→BigDecimal 舍入（scale 修复生效，对齐 String→BigDecimal 语义）
        BigDecimal bd = AutoBind.convert(27.638, BigDecimal.class,
                ResolveConfigs.defaultConfig().withScale(2));
        Assert.assertEquals(new BigDecimal("27.64"), bd);
    }

    // ==================== ignore（注解无关过滤）====================

    @Test
    public void testExcelFieldIgnoreExcluded() {
        // @AutoBindExcelField(ignore=true) 字段被排除（secret 不映射）
        FullUser user = AutoBind.mapToBean(excelRow(), FullUser.class);
        Assert.assertNull(user.getSecret());
        // 其他字段正常
        Assert.assertEquals("张三", user.getName());
    }

    @Test
    public void testAutoBindFieldIgnoreNoCrash() {
        // 回归：@AutoBindField(ignore=true) 此前构造抛 IllegalStateException，现被排除不崩溃
        IgnoreUser source = new IgnoreUser();
        source.setName("n");
        source.setHidden("h");
        IgnoreUser target = AutoBind.convert(source, IgnoreUser.class);
        Assert.assertEquals("n", target.getName());
        // hidden 被 ignore 排除，不映射
        Assert.assertNull(target.getHidden());
    }

    // ==================== 回归：默认路径不受扩展点干扰 ====================

    @Test
    public void testAutoBindFieldFieldNamePreserved() {
        // @AutoBindField(fieldName) 列映射仍正常（扩展点不干扰默认 @AutoBindField 路径）
        Map<String, Object> row = new HashMap<>();
        row.put("姓名", "李四");
        AliasUser user = AutoBind.mapToBean(row, AliasUser.class);
        Assert.assertEquals("李四", user.getName());
    }

    @Test
    public void testPlainBeanConversionPreserved() {
        // 回归：无注解 bean 转换不受扩展点影响
        AliasUser source = new AliasUser();
        source.setName("direct");
        AliasUser target = AutoBind.convert(source, AliasUser.class);
        Assert.assertEquals("direct", target.getName());
    }
}