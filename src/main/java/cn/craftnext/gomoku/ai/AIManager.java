package cn.craftnext.gomoku.ai;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * @author LT_Name
 */
public class AIManager {

    private static final LinkedHashMap<String, Class<? extends BaseAI>> AI_MAP = new LinkedHashMap<>();

    /**
     * 旧版本把中文显示名直接保存为AI类型，加载时转换为稳定ID
     */
    private static final Map<String, String> LEGACY_IDS = Map.of(
            "简单", "easy",
            "中等", "medium",
            "困难(实验性)", "hard"
    );

    public static void registerAI(String id, Class<? extends BaseAI> aiClass) {
        AI_MAP.put(id, aiClass);
    }

    @Nullable
    public static String normalizeAIId(@Nullable String id) {
        if (id == null) {
            return null;
        }
        return LEGACY_IDS.getOrDefault(id, id);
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
