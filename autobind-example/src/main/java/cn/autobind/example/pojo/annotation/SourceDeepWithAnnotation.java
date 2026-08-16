package cn.autobind.example.pojo.annotation;


import cn.autobind.core.AutoBind;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/01/18
 */
@AutoBind
public class SourceDeepWithAnnotation {

    private SourceWithAnnotation source;

    public SourceWithAnnotation getSource() {
        return source;
    }

    public void setSource(SourceWithAnnotation source) {
        this.source = source;
    }
}
