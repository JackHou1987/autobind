package cn.autobind.core.config;

import cn.autobind.core.*;
import cn.autobind.core.utils.CastUtils;
import com.google.common.base.Strings;

import java.math.RoundingMode;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;


/**
 * 运行时配置，分为全局配置和单字段配置,当两者都有时,局部配置会覆盖全局配置
 * @author houqq
 * @date: 2025年7月4日
 * @see AutoBindField
 * @see ResolveConfig#merge
 */
public class ResolveConfig {

    private boolean fastMode;

    private int scale;

    private String format;

    private String decimalFormat;

    private RoundingMode roundingMode;

    private String defaultValue;

    private String charset;

    private Converter<?, ?> customConverter;

    /**
     * 全局校验器
     */
    private Validator validator;

    private boolean deepSeek;

    /**
     * 是否快速失败 throws Exception
     */
    private boolean failFast;

    private boolean validationDisable;

    private ConvertFeature[] features = new ConvertFeature[0];

    private MapConvertFeature[] mapConvertFeatures = new MapConvertFeature[0];

    private Map<String, Object> attributes = new HashMap<>();

    public static ResolveConfig defaultConfig() {
        return new ResolveConfig();
    }

    private ResolveConfig() {
    }

    private ResolveConfig(ResolveConfig origin) {
        ResolveConfig config = Optional.ofNullable(origin).orElse(ResolveConfig.defaultConfig());
        this.fastMode = config.fastMode;
        if (config.features != null && config.features.length != 0) {
            this.features = new ConvertFeature[config.features.length];
            System.arraycopy(config.features, 0, this.features, 0, config.features.length);
        }
        if (config.mapConvertFeatures != null && config.mapConvertFeatures.length != 0) {
            this.mapConvertFeatures = new MapConvertFeature[config.mapConvertFeatures.length];
            System.arraycopy(config.mapConvertFeatures, 0, this.mapConvertFeatures, 0, config.mapConvertFeatures.length);
        }
        this.format = config.format;
        this.roundingMode = config.roundingMode;
        this.scale = config.scale;
        this.defaultValue = config.defaultValue;
        this.decimalFormat = config.decimalFormat;
        this.validator = config.validator;
        this.customConverter = config.customConverter;
        this.charset = config.charset;
        this.attributes.putAll(config.attributes);
        this.deepSeek = config.deepSeek;
        this.failFast = config.failFast;
        this.validationDisable = config.validationDisable;
    }

    public <S, T> Converter<S, T> getCustomConverter() {
        return CastUtils.castSafe(this.customConverter);
    }

    public ResolveConfig customConverter(Class<?> cls) {
        if (cls != null && cls != Void.class) {
            try {
                this.customConverter = (Converter<?, ?>) cls.newInstance();
            } catch (Exception e) {
                throw new IllegalStateException("create custom converter error");
            }
        }
        return this;
    }

    /**
     * 配置合并
     * @param: 全局配置
     * @param: 局部配置
     * @return: 合并后的配置
     */
    public static ResolveConfig merge(ResolveConfig config, AutoBindField autoBind) {
        ResolveConfig resolveConfig = ResolveConfig.create(config);
        if (autoBind != null) {
            boolean deepSeek = resolveConfig.deepSeek && autoBind.deepSeek();
            if (!Strings.isNullOrEmpty(autoBind.recvFieldName()) && autoBind.recvFieldName().contains(".")) {
                deepSeek = false;
            }
            return resolveConfig.format(autoBind.format())
                    .scale(autoBind.scale())
                    .deepSeek(deepSeek)
                    .charset(autoBind.charset())
                    .roundingMode(autoBind.roundingMode())
                    .defaultValue(autoBind.defaultValue())
                    .decimalFormat(autoBind.decimalFormat())
                    .convertFeature(autoBind.features())
                    .mapConvertFeature(autoBind.mapConvertFeatures())
                    .customConverter(autoBind.customConverter());
        } else {
            return resolveConfig;
        }
    }

    public static ResolveConfig create() {
        return new ResolveConfig(ResolveConfig.defaultConfig());
    }

    public static ResolveConfig create(ResolveConfig config) {
        return new ResolveConfig(config);
    }

    public boolean fastMode() {
        return fastMode;
    }

    public ResolveConfig fastMode(boolean fastMode) {
        this.fastMode = fastMode;
        return this;
    }

    public boolean deepSeek() {
        return deepSeek;
    }

    public ResolveConfig deepSeek(boolean deepSeek) {
        this.deepSeek = deepSeek;
        return this;
    }

    public int scale() {
        return scale;
    }

    public ResolveConfig scale(int scale) {
        this.scale = scale;
        return this;
    }

    public String format() {
        return format;
    }

    public ResolveConfig format(String format) {
        this.format = format;
        return this;
    }

    public String decimalFormat() {
        return decimalFormat;
    }

    public ResolveConfig decimalFormat(String decimalFormat) {
        this.decimalFormat = decimalFormat;
        return this;
    }

    public RoundingMode roundingMode() {
        return roundingMode;
    }

    public ResolveConfig roundingMode(RoundingMode roundingMode) {
        this.roundingMode = roundingMode;
        return this;
    }

    public String charset() {
        return charset;
    }

    public ResolveConfig charset(String charset) {
        this.charset = charset;
        return this;
    }

    public String defaultValue() {
        return this.defaultValue;
    }

    public ResolveConfig defaultValue(String defaultValue) {
        this.defaultValue = defaultValue;
        return this;
    }

    public ResolveConfig removeConvertFeature(ConvertFeature feature) {
        if (feature != null && this.features != null && this.features.length != 0) {
            ConvertFeature[] newFeatures = new ConvertFeature[this.features.length - 1];
            for (int i = 0; i < this.features.length; i++) {
                if (features[i] != feature) {
                    newFeatures[i] = features[i];
                }
            }
            this.features = newFeatures;
        }
        return this;
    }

    public ResolveConfig convertFeature(ConvertFeature... features) {
        if (features != null && features.length != 0) {
            ConvertFeature[] convertFeatures = new ConvertFeature[this.features.length + features.length];
            System.arraycopy(this.features, 0, convertFeatures, 0, this.features.length);
            System.arraycopy(features, 0, convertFeatures, this.features.length, features.length);
            this.features = convertFeatures;
        }
        return this;
    }

    public ConvertFeature[] convertFeature() {
        return this.features;
    }

    public MapConvertFeature[] mapConvertFeature() {
        return this.mapConvertFeatures;
    }

    public ResolveConfig mapConvertFeature(MapConvertFeature... features) {
        if (features != null && features.length != 0) {
            MapConvertFeature[] convertFeatures = new MapConvertFeature[this.mapConvertFeatures.length + features.length];
            System.arraycopy(this.mapConvertFeatures, 0, convertFeatures, 0, this.mapConvertFeatures.length);
            System.arraycopy(features, 0, convertFeatures, this.mapConvertFeatures.length, features.length);
            this.mapConvertFeatures = convertFeatures;
        }
        return this;
    }

    public Validator validator() {
        return this.validator;
    }

    public ResolveConfig validator(Validator validator) {
        this.validator = validator;
        return this;
    }

    public boolean failFast() {
        return failFast;
    }

    public ResolveConfig failFast(boolean failFast) {
        this.failFast = failFast;
        return this;
    }

    public boolean validationDisable() {
        return validationDisable;
    }

    public ResolveConfig validationDisable(boolean validationDisable) {
        this.validationDisable = validationDisable;
        return this;
    }
}
