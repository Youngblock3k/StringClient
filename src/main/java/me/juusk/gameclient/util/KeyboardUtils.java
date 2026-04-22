package me.juusk.gameclient.util;

import org.lwjgl.glfw.GLFW;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.HashMap;
import java.util.Map;

public class KeyboardUtils {
    public static final int KEYBOARD_SIZE = 229378;


    public static final String[] keyName = new String[KEYBOARD_SIZE];
    public static final Map<String, Integer> keyMap = new HashMap<String, Integer>(253);
    public static int counter;

    static {


        Field[] fields = GLFW.class.getFields();


        try

        {
            for(Field field : fields) {
                if (Modifier.isStatic(field.getModifiers())
                        && Modifier.isPublic(field.getModifiers())
                        && Modifier.isFinal(field.getModifiers())
                        && field.getType().equals(int.class)
                        && field.getName().startsWith("GLFW_KEY_")
                        && !field.getName().endsWith("WIN")
                        && !field.getName().equalsIgnoreCase("GLFW_KEY_UNKNOWN")) {
                    int key = field.getInt(null);
                    String name = field.getName().substring(9);
                    keyName[key] = name;
                    keyMap.put(name, key);
                    counter++;
                }

            }
        } catch(Exception e) {

        }


    }



    public static synchronized int getKeyIndex(String keyName) {
        Integer ret = keyMap.get(keyName);
        if (ret == null) {
            return GLFW.GLFW_KEY_UNKNOWN;

        } else {
            return ret;
        }
    }


    public static synchronized String getKeyName(int key) {
        String returnValue = keyName[key].replace("_", " ");
        returnValue = returnValue.toLowerCase();
        returnValue = capitalizeWords(returnValue);

        return returnValue;
    }

    public static String capitalizeWords(String string) {
        String[] arr = string.split(" ");
        StringBuffer sb = new StringBuffer();

        for (int i = 0; i < arr.length; i++) {
            sb.append(Character.toUpperCase(arr[i].charAt(0)))
                    .append(arr[i].substring(1)).append(" ");
        }
        return sb.toString().trim();
    }
}