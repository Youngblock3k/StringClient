package me.juusk.gameclient.module.settings;

public class StringSetting extends Setting {


  private String value;


  public StringSetting(String name, String value) {
      super(name);
      this.value = value;

  }



  public String getValue() {
      return value;
  }


  public void setValue(String value) {
      //value = clamp(value, this.min, this.max);
      //value = Math.round(value * (1.0 / this.increment)) / (1.0 / this.increment);
      this.value = value;
  }

}
