package cn.autobind.example.pojo.annotation;

import cn.autobind.core.AutoBind;
import cn.autobind.core.AutoBindField;
import cn.autobind.core.AutoBindField.Formatter;

import java.math.BigDecimal;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/01/17
 */
@AutoBind
public class TargetWithAnnotation {

    @AutoBindField(fieldName = "firstName")
    private String fullName;

    @AutoBindField(fieldName = "age")
    private int userAge;

    @AutoBindField(condition = "userAge >= 18", defaultValue = "未成年")
    private String ageGroup;

    @AutoBindField(defaultValue = "I'm target")
    private String desc;

    private String date1;

    @AutoBindField(dateFormat = "yyyy-MM-dd")
    private String date2;

    @AutoBindField(scale = 2)
    private BigDecimal money1;

    private String money2;

    @AutoBindField(decimalFormat = "#,###.00")
    private String money3;

    @AutoBindField(formatter = Formatter.HEX)
    private String hexStr;

    @AutoBindField(formatter = Formatter.BASE64_ENCODE)
    private String base64Str;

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

    public String getDate1() {
        return date1;
    }

    public void setDate1(String date1) {
        this.date1 = date1;
    }

    public String getDate2() {
        return date2;
    }

    public void setDate2(String date2) {
        this.date2 = date2;
    }

    public BigDecimal getMoney1() {
        return money1;
    }

    public void setMoney1(BigDecimal money1) {
        this.money1 = money1;
    }

    public String getMoney2() {
        return money2;
    }

    public void setMoney2(String money2) {
        this.money2 = money2;
    }

    public String getMoney3() {
        return money3;
    }

    public void setMoney3(String money3) {
        this.money3 = money3;
    }

    public String getHexStr() {
        return hexStr;
    }

    public void setHexStr(String hexStr) {
        this.hexStr = hexStr;
    }

    public String getBase64Str() {
        return base64Str;
    }

    public void setBase64Str(String base64Str) {
        this.base64Str = base64Str;
    }

}
