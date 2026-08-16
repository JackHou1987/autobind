package cn.autobind.example.pojo.annotation;


import cn.autobind.core.AutoBind;
import cn.autobind.core.AutoBindField;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/01/18
 */
@AutoBind
public class TargetDeepWithAnnotation {

    @AutoBindField(fieldName = "source.firstName")
    private String fullName;

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }
}
