package me.juusk.gameclient.module.settings;

public class Setting {

  private String name;
  private boolean visible = true;

  public Setting(String name) {
      this.name = name;
  }

  public void setVisible(boolean visible) {
      this.visible = visible;
  }

  public boolean isVisible() {
      return visible;
  }

  public String getName() {
      return name;
  }

}
