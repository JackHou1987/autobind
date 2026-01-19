package cn.autobind.api.pojo.annotation;

import cn.autobind.core.AutoBindField;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/01/17
 */
public class TargetWithAnnotation {

    @AutoBindField(recvFieldName = "firstName")
    private String fullName;

    @AutoBindField(recvFieldName = "age")
    private int userAge;

    @AutoBindField(condition = "userAge >= 18", defaultValue = "未成年")
    private String ageGroup;

    @AutoBindField(defaultValue = "I'm target")
    private String desc;

    public int getUserAge() {
        return userAge;
    }

    public void setUserAge(int userAge) {
        this.userAge = userAge;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getAgeGroup() {
        return ageGroup;
    }

    public void setAgeGroup(String ageGroup) {
        this.ageGroup = ageGroup;
    }

    public String getDesc() {
        return desc;
    }

    public void setDesc(String desc) {
        this.desc = desc;
    }
}
