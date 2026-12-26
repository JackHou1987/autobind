package cn.autobind.core;

import cn.autobind.api.AutoBind;
import cn.autobind.core.utils.TypeUtils;
import org.junit.Assert;
import org.junit.Test;

/**
 * Bean 访问器解析回归测试：is 前缀回退 + initFields 健壮性守卫语义固化。
 * <p>覆盖场景（探针实证后固化）：</p>
 * <ol>
 * <li>boolean is-getter：判定为 bean + 转换正确（is 前缀回退生效）</li>
 * <li>混合 bean（boolean is-getter + String get/set）：转换不再崩溃</li>
 * <li>Boolean 包装类型 + is-getter：同样支持</li>
 * <li>静态字段：健壮跳过不崩溃</li>
 * <li>不完整字段（仅 getter）：跳过该字段，完整字段正常映射</li>
 * <li>get-getter 既有语义保持（回归保护）</li>
 * </ol>
 *
 * @author houqq
 * @version 1.0.0
 */
public class BeanAccessorCoverageTest {

    // ==================== is-getter 判定与转换 ====================

    /**
     * 纯 boolean is-getter bean：此前误判非 bean（isJavaBeanClass=false）
     */
    public static class PureIsGetterBean {
        private boolean enabled;
        private boolean deleted;

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public boolean isDeleted() { return deleted; }
        public void setDeleted(boolean deleted) { this.deleted = deleted; }
    }

    @Test
    public void testPureIsGetterBeanJudgedAndConverted() {
        // is 前缀回退：纯 is-getter bean 现在判定为 bean
        Assert.assertTrue(TypeUtils.isJavaBeanClass(PureIsGetterBean.class));
        PureIsGetterBean source = new PureIsGetterBean();
        source.setEnabled(true);
        source.setDeleted(false);
        PureIsGetterBean target = AutoBind.convert(source, PureIsGetterBean.class);
        Assert.assertTrue(target.isEnabled());
        Assert.assertFalse(target.isDeleted());
    }

    /**
     * 混合 bean：boolean is-getter + String get/set（此前转换抛 IllegalStateException）
     */
    public static class MixedBean {
        private boolean active;
        private String name;

        public boolean isActive() { return active; }
        public void setActive(boolean active) { this.active = active; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
    }

    @Test
    public void testMixedBeanConvertsWithoutCrash() {
        // is-getter 字段不再导致 BeanClass 构造崩溃
        MixedBean source = new MixedBean();
        source.setActive(true);
        source.setName("n");
        MixedBean target = AutoBind.convert(source, MixedBean.class);
        Assert.assertTrue(target.isActive());
        Assert.assertEquals("n", target.getName());
    }

    /**
     * Boolean 包装类型 + is-getter
     */
    public static class WrapperIsGetterBean {
        private Boolean flagged;
        private String name;

        public Boolean isFlagged() { return flagged; }
        public void setFlagged(Boolean flagged) { this.flagged = flagged; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
    }

    @Test
    public void testBooleanWrapperIsGetter() {
        // Boolean 包装类型 is-getter 同样被识别
        Assert.assertTrue(TypeUtils.isJavaBeanClass(WrapperIsGetterBean.class));
        WrapperIsGetterBean source = new WrapperIsGetterBean();
        source.setFlagged(Boolean.TRUE);
        source.setName("w");
        WrapperIsGetterBean target = AutoBind.convert(source, WrapperIsGetterBean.class);
        Assert.assertEquals(Boolean.TRUE, target.isFlagged());
        Assert.assertEquals("w", target.getName());
    }

    // ==================== initFields 健壮性守卫 ====================

    /**
     * 含静态字段 bean：此前 AbstractBeanField 对静态字段抛 IllegalArgumentException
     */
    public static class StaticFieldBean {
        private static final long serialVersionUID = 1L;
        private String value;

        public String getValue() { return value; }
        public void setValue(String value) { this.value = value; }
    }

    @Test
    public void testStaticFieldSkippedRobustly() {
        // 静态字段被健壮跳过，转换不崩溃
        StaticFieldBean source = new StaticFieldBean();
        source.setValue("v");
        StaticFieldBean target = AutoBind.convert(source, StaticFieldBean.class);
        Assert.assertEquals("v", target.getValue());
    }

    /**
     * 不完整字段 bean：complete 有 get+set，readOnlyOnly 仅 getter
     * 此前 readOnlyOnly 缺 setter 致整体崩溃
     */
    public static class IncompleteBean {
        private String complete;
        private String readOnlyOnly;

        public String getComplete() { return complete; }
        public void setComplete(String complete) { this.complete = complete; }
        public String getReadOnlyOnly() { return readOnlyOnly; }
        // readOnlyOnly 无 setter
    }

    @Test
    public void testIncompleteFieldSkippedCompleteMapped() {
        // 不完整字段被跳过，完整字段正常映射，不崩溃
        IncompleteBean source = new IncompleteBean();
        source.setComplete("c");
        IncompleteBean target = AutoBind.convert(source, IncompleteBean.class);
        Assert.assertEquals("c", target.getComplete());
        // readOnlyOnly 无 setter 无法写入，保持 null（被跳过）
        Assert.assertNull(target.getReadOnlyOnly());
    }

    // ==================== get-getter 既有语义保持（回归保护）====================

    /**
     * 标准 get/set bean：既有行为不受 is 前缀回退影响
     */
    public static class StandardBean {
        private String name;
        private int age;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public int getAge() { return age; }
        public void setAge(int age) { this.age = age; }
    }

    @Test
    public void testStandardBeanPreserved() {
        // get-getter 既有语义保持
        Assert.assertTrue(TypeUtils.isJavaBeanClass(StandardBean.class));
        StandardBean source = new StandardBean();
        source.setName("s");
        source.setAge(25);
        StandardBean target = AutoBind.convert(source, StandardBean.class);
        Assert.assertEquals("s", target.getName());
        Assert.assertEquals(25, target.getAge());
    }

    // ==================== bean 字段级 is-getter ====================

    public static class IsGetterSource {
        private boolean enabled;

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
    }

    public static class IsGetterTarget {
        private boolean enabled;

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
    }

    @Test
    public void testBeanFieldLevelIsGetter() {
        // bean 字段级 boolean is-getter 转换
        IsGetterSource source = new IsGetterSource();
        source.setEnabled(true);
        IsGetterTarget target = AutoBind.convert(source, IsGetterTarget.class);
        Assert.assertTrue(target.isEnabled());
    }
}