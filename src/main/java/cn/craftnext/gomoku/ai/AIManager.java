package cn.craftnext.gomoku.ai;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * @author LT_Name
 */
public class AIManager {

    private static final LinkedHashMap<String, Class<? extends BaseAI>> AI_MAP = new LinkedHashMap<>();

    public static void registerAI(String name, Class<? extends BaseAI> aiClass) {
        AI_MAP.put(name, aiClass);
    }

    public static Class<? extends BaseAI> getAIClass(String name) {
        return AI_MAP.get(name);
    }

    public static String getAIName(Class<? extends BaseAI> aiClass) {
        for (String name : AI_MAP.keySet()) {
            if (AI_MAP.get(name).equals(aiClass)) {
                return name;
            }
        }
        return "Unknown AI";
    }

    public static List<String> getAIList() {
        return new ArrayList<>(AI_MAP.keySet());
    }

}
