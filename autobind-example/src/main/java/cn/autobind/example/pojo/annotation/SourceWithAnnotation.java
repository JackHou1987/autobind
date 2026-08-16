package cn.autobind.example.pojo.annotation;

import cn.autobind.core.AutoBind;
import cn.autobind.core.AutoBindField;

import java.math.BigDecimal;
import java.util.Date;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/01/17
 */
@AutoBind
public class SourceWithAnnotation {

    private String firstName;

    private String lastName;

    private int age;

    @AutoBindField(fieldName = "desc")
    private String description;

//    private SourceDeepWithAnnotation sourceDeepWithAnnotation;

    @AutoBindField(dateFormat = "yyyy-MM-dd")
    private Date date1;

    private Date date2;

    private String money1;

    @AutoBindField(scale = 2)
    private BigDecimal money2;

    @AutoBindField
    private BigDecimal money3;

    private Integer hexStr;

    private String base64Str;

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

//    public SourceDeepWithAnnotation getSourceDeepWithAnnotation() {
//        return sourceDeepWithAnnotation;
//    }

//    public void setSourceDeepWithAnnotation(SourceDeepWithAnnotation sourceDeepWithAnnotation) {
//        this.sourceDeepWithAnnotation = sourceDeepWithAnnotation;
//    }

    public Date getDate1() {
        return date1;
    }

    public void setDate1(Date date) {
        this.date1 = date;
    }

    public Date getDate2() {
        return date2;
    }

    public void setDate2(Date date) {
        this.date2 = date;
    }

    public String getMoney1() {
        return money1;
    }

    public void setMoney1(String money1) {
        this.money1 = money1;
    }

    public BigDecimal getMoney2() {
        return money2;
    }

    public void setMoney2(BigDecimal money2) {
        this.money2 = money2;
    }

    public BigDecimal getMoney3() {
        return money3;
    }

    public void setMoney3(BigDecimal money3) {
        this.money3 = money3;
    }

    public Integer getHexStr() {
        return hexStr;
    }

    public void setHexStr(Integer hexStr) {
        this.hexStr = hexStr;
    }

    public String getBase64Str() {
        return base64Str;
    }

    public void setBase64Str(String base64Str) {
        this.base64Str = base64Str;
    }
}
