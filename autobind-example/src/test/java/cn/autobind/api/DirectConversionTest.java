package cn.autobind.api;

import cn.autobind.api.AutoBind;
import cn.autobind.core.AutoBindField;
import cn.autobind.core.config.ResolveConfigs;
import cn.autobind.core.exception.ConvertException;
import cn.autobind.core.mapper.BeanMapper;
import cn.autobind.core.mapper.BeanMappers;
import cn.autobind.core.result.Result;
import cn.autobind.core.type.Types;
import cn.autobind.core.validator.Validator;
import org.junit.Assert;
import org.junit.Test;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * bean→bean 直接转换路径（DirectConversionInterceptor）定向测试：
 * 基本类型字段装箱/拆箱、嵌套 bean 递归转换、字段名映射、缺失字段、
 * 错误消息格式、failFast、校验器回退、实例隔离、"." 路径门控回退
 *
 * @author houqq
 * @version 1.0.0
 */
public class DirectConversionTest {

    // ==================== 定向用例 ====================

    @Test
    public void testDirectAllPrimitiveFields() throws ParseException {
        DirectSource source = new DirectSource();
        source.setId(1L);
        source.setName("张三");
        source.setIntField(42);
        source.setLongField(1234567890123L);
        source.setBoolField(true);
        source.setByteField((byte) 7);
        source.setShortField((short) 1234);
        source.setFloatField(1.5f);
        source.setDoubleField(2.75d);
        source.setCharField('X');
        source.setBoxedField(99);
        source.setDateField(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse("2026-05-15 12:34:56"));
        DirectTarget target = AutoBind.convert(source, DirectTarget.class);
        Assert.assertNotNull(target);
        Assert.assertEquals(Long.valueOf(1L), target.getId());
        Assert.assertEquals("张三", target.getName());
        Assert.assertEquals(42, target.getIntField());
        Assert.assertEquals(1234567890123L, target.getLongField());
        Assert.assertTrue(target.getBoolField());
        Assert.assertEquals((byte) 7, target.getByteField());
        Assert.assertEquals((short) 1234, target.getShortField());
        Assert.assertEquals(1.5f, target.getFloatField(), 0.0001f);
        Assert.assertEquals(2.75d, target.getDoubleField(), 0.0001d);
        Assert.assertEquals('X', target.getCharField());
        Assert.assertEquals(Integer.valueOf(99), target.getBoxedField());
        // Date → String 默认格式
        Assert.assertEquals("2026-05-15 12:34:56", target.getDateField());
    }

    @Test
    public void testDirectNestedBeanConversion() {
        DirectSource source = new DirectSource();
        source.setIntField(1);
        NestedSource nested = new NestedSource();
        nested.setCode("inner-code");
        source.setNestedField(nested);
        DirectTarget target = AutoBind.convert(source, DirectTarget.class);
        Assert.assertNotNull(target);
        Assert.assertNotNull(target.getNestedField());
        Assert.assertEquals("inner-code", target.getNestedField().getCode());
    }

    @Test
    public void testDirectFieldNameMapping() {
        DirectSource source = new DirectSource();
        source.setIntField(2);
        source.setMappedField("mapped-value");
        DirectTarget target = AutoBind.convert(source, DirectTarget.class);
        // target 侧 fieldName 注解：renamed ← source.mappedField
        Assert.assertEquals("mapped-value", target.getRenamed());
    }

    @Test
    public void testDirectMissingSourceField() {
        DirectSource source = new DirectSource();
        source.setIntField(5);
        DirectTarget target = AutoBind.convert(source, DirectTarget.class);
        Assert.assertNull(target.getMissingField());
    }

    @Test
    public void testDirectErrorResultMessage() {
        ErrorSource source = new ErrorSource();
        source.setCode("abc");
        Result<ErrorTarget> result = AutoBind.safeConvert(source, ErrorTarget.class, ResolveConfigs.defaultConfig());
        Assert.assertFalse(result.success());
        // 错误消息格式与原校验收集一致：fieldName.resultMsg
        Assert.assertTrue(result.resultMsg().contains("code"));
        Assert.assertNotNull(result.instance());
    }

    @Test
    public void testDirectFailFast() {
        ErrorSource source = new ErrorSource();
        source.setCode("abc");
        try {
            AutoBind.safeConvert(source, ErrorTarget.class, ResolveConfigs.defaultConfig().enableFailFast());
            Assert.fail("should throw ConvertException");
        } catch (ConvertException expected) {
            // 字段级 failFast 异常消息为"目标类型+原始错误"格式（与原路径一致，不含字段名）
            Assert.assertTrue(expected.getMessage().contains("For input string"));
        }
    }

    @Test
    public void testValidatorFallbackViaMapperApi() {
        DirectSource source = new DirectSource();
        source.setIntField(3);
        source.setName("fallback");
        BeanMapper<DirectTarget> mapper = BeanMappers.getMapper(DirectSource.class,
                Types.getType(DirectTarget.class), ResolveConfigs.defaultConfig());
        Validator validator = (object, errors) -> errors.collectError("marker", "marker error");
        Result<DirectTarget> result = mapper.beanToBean(source, validator);
        // validator 非 null 时生成代码回退父类原实现，校验语义不丢失
        Assert.assertFalse(result.success());
        Assert.assertTrue(result.resultMsg().contains("marker"));
        Assert.assertEquals("fallback", result.instance().getName());
    }

    @Test
    public void testGlobalValidatorBlocksDirectGeneration() {
        DirectSource source = new DirectSource();
        source.setIntField(4);
        source.setName("cfgv");
        Validator validator = (object, errors) -> errors.collectError("cfgvErr", "cfgvErr message");
        Result<DirectTarget> result = AutoBind.safeConvert(source, DirectTarget.class,
                ResolveConfigs.defaultConfig().setValidator(validator));
        // 全局校验器使前置条件不满足，走原路径且校验器执行
        Assert.assertFalse(result.success());
        Assert.assertTrue(result.resultMsg().contains("cfgvErr"));
    }

    @Test
    public void testDirectInstanceIsolation() {
        DirectSource source = new DirectSource();
        source.setIntField(8);
        source.setName("instance");
        DirectTarget first = AutoBind.convert(source, DirectTarget.class);
        DirectTarget second = AutoBind.convert(source, DirectTarget.class);
        Assert.assertNotSame(first, second);
        Assert.assertEquals("instance", first.getName());
        Assert.assertEquals("instance", second.getName());
        // 修改第一次的结果不影响第二次
        first.setName("changed");
        Assert.assertEquals("instance", second.getName());
    }

    @Test
    public void testDotPathFieldBlocksDirectGeneration() {
        PathSource source = new PathSource();
        InnerSource inner = new InnerSource();
        inner.setVal("inner-val");
        source.setInner(inner);
        PathTarget target = AutoBind.convert(source, PathTarget.class);
        // "." 路径字段依赖中间 Map 嵌套结构，走回退路径仍能取到嵌套值
        Assert.assertNotNull(target);
        Assert.assertEquals("inner-val", target.getVal());
    }

    // ==================== 测试 POJO ====================
    // 注意：库的字段读取约定为 "get" 前缀（含 boolean），故布尔字段 getter 为 getBoolField

    public static class DirectSource {

        private Long id;

        private String name;

        private int intField;

        private long longField;

        private boolean boolField;

        private byte byteField;

        private short shortField;

        private float floatField;

        private double doubleField;

        private char charField;

        private Integer boxedField;

        private Date dateField;

        private NestedSource nestedField;

        private String mappedField;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public int getIntField() { return intField; }
        public void setIntField(int intField) { this.intField = intField; }
        public long getLongField() { return longField; }
        public void setLongField(long longField) { this.longField = longField; }
        public boolean getBoolField() { return boolField; }
        public void setBoolField(boolean boolField) { this.boolField = boolField; }
        public byte getByteField() { return byteField; }
        public void setByteField(byte byteField) { this.byteField = byteField; }
        public short getShortField() { return shortField; }
        public void setShortField(short shortField) { this.shortField = shortField; }
        public float getFloatField() { return floatField; }
        public void setFloatField(float floatField) { this.floatField = floatField; }
        public double getDoubleField() { return doubleField; }
        public void setDoubleField(double doubleField) { this.doubleField = doubleField; }
        public char getCharField() { return charField; }
        public void setCharField(char charField) { this.charField = charField; }
        public Integer getBoxedField() { return boxedField; }
        public void setBoxedField(Integer boxedField) { this.boxedField = boxedField; }
        public Date getDateField() { return dateField; }
        public void setDateField(Date dateField) { this.dateField = dateField; }
        public NestedSource getNestedField() { return nestedField; }
        public void setNestedField(NestedSource nestedField) { this.nestedField = nestedField; }
        public String getMappedField() { return mappedField; }
        public void setMappedField(String mappedField) { this.mappedField = mappedField; }
    }

    public static class DirectTarget {

        private Long id;

        private String name;

        private int intField;

        private long longField;

        private boolean boolField;

        private byte byteField;

        private short shortField;

        private float floatField;

        private double doubleField;

        private char charField;

        private Integer boxedField;

        private String dateField;

        private NestedTarget nestedField;

        @AutoBindField(fieldName = "mappedField")
        private String renamed;

        private String missingField;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public int getIntField() { return intField; }
        public void setIntField(int intField) { this.intField = intField; }
        public long getLongField() { return longField; }
        public void setLongField(long longField) { this.longField = longField; }
        public boolean getBoolField() { return boolField; }
        public void setBoolField(boolean boolField) { this.boolField = boolField; }
        public byte getByteField() { return byteField; }
        public void setByteField(byte byteField) { this.byteField = byteField; }
        public short getShortField() { return shortField; }
        public void setShortField(short shortField) { this.shortField = shortField; }
        public float getFloatField() { return floatField; }
        public void setFloatField(float floatField) { this.floatField = floatField; }
        public double getDoubleField() { return doubleField; }
        public void setDoubleField(double doubleField) { this.doubleField = doubleField; }
        public char getCharField() { return charField; }
        public void setCharField(char charField) { this.charField = charField; }
        public Integer getBoxedField() { return boxedField; }
        public void setBoxedField(Integer boxedField) { this.boxedField = boxedField; }
        public String getDateField() { return dateField; }
        public void setDateField(String dateField) { this.dateField = dateField; }
        public NestedTarget getNestedField() { return nestedField; }
        public void setNestedField(NestedTarget nestedField) { this.nestedField = nestedField; }
        public String getRenamed() { return renamed; }
        public void setRenamed(String renamed) { this.renamed = renamed; }
        public String getMissingField() { return missingField; }
        public void setMissingField(String missingField) { this.missingField = missingField; }
    }

    public static class NestedSource {

        private String code;

        public String getCode() { return code; }
        public void setCode(String code) { this.code = code; }
    }

    public static class NestedTarget {

        private String code;

        public String getCode() { return code; }
        public void setCode(String code) { this.code = code; }
    }

    public static class ErrorSource {

        private String code;

        public String getCode() { return code; }
        public void setCode(String code) { this.code = code; }
    }

    public static class ErrorTarget {

        private Integer code;

        public Integer getCode() { return code; }
        public void setCode(Integer code) { this.code = code; }
    }

    public static class PathSource {

        private InnerSource inner;

        public InnerSource getInner() { return inner; }
        public void setInner(InnerSource inner) { this.inner = inner; }
    }

    public static class InnerSource {

        private String val;

        public String getVal() { return val; }
        public void setVal(String val) { this.val = val; }
    }

    public static class PathTarget {

        @AutoBindField(fieldName = "inner.val")
        private String val;

        public String getVal() { return val; }
        public void setVal(String val) { this.val = val; }
    }
}