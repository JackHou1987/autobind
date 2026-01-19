package cn.autobind.api.pojo.annotation;

import cn.autobind.core.AutoBindField;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/01/17
 */
public class SourceWithAnnotation {

    private String firstName;

    private String lastName;

    private int age;

    @AutoBindField(sendFieldName = "desc")
    private String description;

    private SourceDeepWithAnnotation sourceDeepWithAnnotation;

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public int getAge() {
        return age;
    }

    public void setAge(int age) {
        this.age = age;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public SourceDeepWithAnnotation getSourceDeepWithAnnotation() {
        return sourceDeepWithAnnotation;
    }

    public void setSourceDeepWithAnnotation(SourceDeepWithAnnotation sourceDeepWithAnnotation) {
        this.sourceDeepWithAnnotation = sourceDeepWithAnnotation;
    }
}
