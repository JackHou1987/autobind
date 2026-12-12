package cn.autobind.core;

import cn.autobind.api.AutoBind;
import cn.autobind.core.config.EnumMatchMode;
import cn.autobind.core.config.ResolveConfigs;
import cn.autobind.core.result.Result;
import org.junit.Assert;
import org.junit.Test;

/**
 * 枚举转换增强全量覆盖：
 * NAME 默认匹配、ORDINAL 序号匹配、IGNORE_CASE 忽略大小写、
 * enumValue 自定义字段匹配（含回退名称匹配）以及全局/字段级配置合并
 *
 * @author houqq
 * @version 1.0.0
 */
public class EnumMatchCoverageTest {

    public enum Status {
        ACTIVE("A", 1), INACTIVE("B", 2), DELETED("C", 3);

        private final String code;
        private final int seq;

        Status(String code, int seq) {
            this.code = code;
            this.seq = seq;
        }

        public String getCode() {
            return code;
        }

        public int getSeq() {
            return seq;
        }
    }

    // ==================== NAME 默认匹配（向后兼容） ====================

    @Test
    public void testDefaultExactMatch() {
        Assert.assertSame(Status.ACTIVE, AutoBind.convert("ACTIVE", Status.class));
        // 枚举源 → 枚举目标：同名常量直传
        Assert.assertSame(Status.INACTIVE, AutoBind.convert(Status.INACTIVE, Status.class));
        // 大小写敏感：默认模式不匹配小写
        Result<Status> result = AutoBind.safeConvert("active", Status.class, ResolveConfigs.defaultConfig());
        Assert.assertFalse(result.success());
        // 未知名称 → 失败 Result
        Assert.assertFalse(AutoBind.safeConvert("UNKNOWN", Status.class, ResolveConfigs.defaultConfig()).success());
    }

    // ==================== ORDINAL 序号匹配 ====================

    @Test
    public void testOrdinalMatch() {
        Assert.assertSame(Status.ACTIVE, AutoBind.convert("0", Status.class,
                ResolveConfigs.defaultConfig().setEnumMatchMode(EnumMatchMode.ORDINAL).enableFailFast()));
        Assert.assertSame(Status.INACTIVE, AutoBind.convert("1", Status.class,
                ResolveConfigs.defaultConfig().setEnumMatchMode(EnumMatchMode.ORDINAL).enableFailFast()));
        // 越界 → 失败 Result（非 failFast）
        Assert.assertFalse(AutoBind.safeConvert("9", Status.class,
                ResolveConfigs.defaultConfig().setEnumMatchMode(EnumMatchMode.ORDINAL)).success());
        // 非数字源 → 失败 Result
        Assert.assertFalse(AutoBind.safeConvert("ACTIVE", Status.class,
                ResolveConfigs.defaultConfig().setEnumMatchMode(EnumMatchMode.ORDINAL)).success());
        // 负数 → 失败 Result
        Assert.assertFalse(AutoBind.safeConvert("-1", Status.class,
                ResolveConfigs.defaultConfig().setEnumMatchMode(EnumMatchMode.ORDINAL)).success());
    }

    // ==================== IGNORE_CASE 忽略大小写 ====================

    @Test
    public void testIgnoreCaseMatch() {
        Assert.assertSame(Status.ACTIVE, AutoBind.convert("active", Status.class,
                ResolveConfigs.defaultConfig().setEnumMatchMode(EnumMatchMode.IGNORE_CASE).enableFailFast()));
        Assert.assertSame(Status.INACTIVE, AutoBind.convert("InAcTiVe", Status.class,
                ResolveConfigs.defaultConfig().setEnumMatchMode(EnumMatchMode.IGNORE_CASE).enableFailFast()));
        // 精确名称仍匹配
        Assert.assertSame(Status.DELETED, AutoBind.convert("DELETED", Status.class,
                ResolveConfigs.defaultConfig().setEnumMatchMode(EnumMatchMode.IGNORE_CASE).enableFailFast()));
        // 未知名称（任意大小写）→ 失败
        Assert.assertFalse(AutoBind.safeConvert("unknown", Status.class,
                ResolveConfigs.defaultConfig().setEnumMatchMode(EnumMatchMode.IGNORE_CASE)).success());
    }

    // ==================== enumValue 自定义字段匹配 ====================

    @Test
    public void testCustomValueMatch() {
        // 按 code 字段匹配（bean 源 → bean 目标，字段注解 enumValue=code）
        Assert.assertSame(Status.ACTIVE, AutoBind.convert(codeSource("A"), CustomTarget.class).getStatus());
        Assert.assertSame(Status.INACTIVE, AutoBind.convert(codeSource("B"), CustomTarget.class).getStatus());
        Assert.assertSame(Status.DELETED, AutoBind.convert(codeSource("C"), CustomTarget.class).getStatus());
        // code 无匹配时回退名称匹配
        Assert.assertSame(Status.ACTIVE, AutoBind.convert(codeSource("ACTIVE"), CustomTarget.class).getStatus());
        // 完全无匹配 → 失败 Result（safeConvert 非 failFast 语义）
        Assert.assertFalse(AutoBind.safeConvert(codeSource("ZZZ"), CustomTarget.class, ResolveConfigs.defaultConfig()).success());
    }

    @Test
    public void testCustomValueOrdinalCombination() {
        // enumValue 与 ORDINAL 同时配置：enumValue 优先，无匹配回退 ordinal
        // "1" 无 code 匹配 → 回退 ordinal=1 → INACTIVE
        OrdinalCustomTarget target = AutoBind.convert(codeSource("1"), OrdinalCustomTarget.class);
        Assert.assertSame(Status.INACTIVE, target.getStatus());
        // code 匹配优先于 ordinal："A" 命中 code → ACTIVE（而非 ordinal=1 的 INACTIVE）
        OrdinalCustomTarget target2 = AutoBind.convert(codeSource("A"), OrdinalCustomTarget.class);
        Assert.assertSame(Status.ACTIVE, target2.getStatus());
    }

    private EnumSource codeSource(String value) {
        EnumSource source = new EnumSource();
        source.setStatus(value);
        return source;
    }

    // ==================== 全局与字段级配置合并 ====================

    @Test
    public void testGlobalConfigAppliesToBeanField() {
        // 全局 ORDINAL 配置传导到 bean 字段（目标字段无注解，走全局配置）
        EnumSource source = new EnumSource();
        source.setStatus("2");
        PlainEnumTarget target = AutoBind.convert(source, PlainEnumTarget.class,
                ResolveConfigs.defaultConfig().setEnumMatchMode(EnumMatchMode.ORDINAL).enableFailFast());
        Assert.assertSame(Status.DELETED, target.getStatus());
        // 全局 IGNORE_CASE 传导：小写名称可匹配
        EnumSource source2 = new EnumSource();
        source2.setStatus("active");
        PlainEnumTarget target2 = AutoBind.convert(source2, PlainEnumTarget.class,
                ResolveConfigs.defaultConfig().setEnumMatchMode(EnumMatchMode.IGNORE_CASE).enableFailFast());
        Assert.assertSame(Status.ACTIVE, target2.getStatus());
    }

    @Test
    public void testFieldAnnotationOverridesGlobal() {
        // 字段注解 enumMatchMode=IGNORE_CASE 覆盖全局 NAME：全局默认小写不匹配，字段注解可匹配
        EnumSource source = new EnumSource();
        source.setStatus("active");
        // 全局 NAME + 字段 IGNORE_CASE：字段注解生效（合并语义为无条件覆盖）
        EnumTarget target = AutoBind.convert(source, EnumTarget.class,
                ResolveConfigs.defaultConfig().setEnumMatchMode(EnumMatchMode.NAME).enableFailFast());
        Assert.assertSame(Status.ACTIVE, target.getStatus());
        // 无注解字段走全局 NAME：小写不匹配 → 失败
        MixedSource mixedSource = new MixedSource();
        mixedSource.setStatus("active");
        mixedSource.setPlain("active");
        Result<MixedTarget> result = AutoBind.safeConvert(mixedSource, MixedTarget.class,
                ResolveConfigs.defaultConfig().setEnumMatchMode(EnumMatchMode.NAME));
        // plain 字段（无注解，全局 NAME）小写不匹配，记录错误；status 字段（注解 IGNORE_CASE）成功
        Assert.assertFalse(result.success());
    }

    @Test
    public void testBuilderConfig() {
        // 流式构建器配置枚举匹配模式
        Status status = AutoBind.create()
                .enumMatchMode(EnumMatchMode.IGNORE_CASE)
                .convert("active", Status.class);
        Assert.assertSame(Status.ACTIVE, status);
        // 构建器配置 enumValue
        Assert.assertSame(Status.INACTIVE, AutoBind.create()
                .enumValue("code")
                .convert("B", Status.class));
    }

    // ==================== 测试 POJO ====================

    public static class CustomTarget {
        @cn.autobind.core.AutoBindField(enumValue = "code")
        private Status status;

        public Status getStatus() {
            return status;
        }

        public void setStatus(Status status) {
            this.status = status;
        }
    }

    public static class OrdinalCustomTarget {
        @cn.autobind.core.AutoBindField(enumMatchMode = EnumMatchMode.ORDINAL, enumValue = "code")
        private Status status;

        public Status getStatus() {
            return status;
        }

        public void setStatus(Status status) {
            this.status = status;
        }
    }

    public static class EnumSource {
        private String status;

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }
    }

    public static class EnumTarget {
        @cn.autobind.core.AutoBindField(enumMatchMode = EnumMatchMode.IGNORE_CASE)
        private Status status;

        public Status getStatus() {
            return status;
        }

        public void setStatus(Status status) {
            this.status = status;
        }
    }

    public static class PlainEnumTarget {
        private Status status;

        public Status getStatus() {
            return status;
        }

        public void setStatus(Status status) {
            this.status = status;
        }
    }

    public static class MixedSource {
        private String status;
        private String plain;

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }

        public String getPlain() {
            return plain;
        }

        public void setPlain(String plain) {
            this.plain = plain;
        }
    }

    public static class MixedTarget {
        @cn.autobind.core.AutoBindField(enumMatchMode = EnumMatchMode.IGNORE_CASE)
        private Status status;
        private Status plain;

        public Status getStatus() {
            return status;
        }

        public void setStatus(Status status) {
            this.status = status;
        }

        public Status getPlain() {
            return plain;
        }

        public void setPlain(Status plain) {
            this.plain = plain;
        }
    }
}