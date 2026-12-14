package cn.craftnext.gomoku.utils;

import cn.nukkit.Player;
import cn.nukkit.command.CommandSender;
import cn.nukkit.lang.LangCode;
import cn.nukkit.lang.PluginI18n;
import cn.nukkit.lang.PluginI18nManager;
import cn.nukkit.plugin.PluginBase;
import cn.nukkit.utils.LoginChainData;
import org.jetbrains.annotations.Nullable;

/**
 * 插件多语言入口
 *
 * @author LT_Name
 */
public class I18n {

    private static PluginI18n i18n;

    private I18n() {
        throw new UnsupportedOperationException();
    }

    public static void init(PluginBase plugin) {
        i18n = PluginI18nManager.register(plugin);
        // 目前只提供中英两种语言，其他语言统一使用中文
        i18n.setFallbackLanguage(LangCode.zh_CN);
    }

    public static LangCode getDefaultLang() {
        return i18n.getFallbackLanguage();
    }

    /**
     * 获取发送者客户端的语言，中文、英文的其他地区变体归并到已提供的语言文件
     */
    public static LangCode getLangCode(@Nullable CommandSender sender) {
        if (sender instanceof Player player) {
            LoginChainData loginChainData = player.getLoginChainData();
            String code = loginChainData != null ? loginChainData.getLanguageCode() : null;
            if (code != null) {
                if (code.startsWith("zh")) {
                    return LangCode.zh_CN;
                }
                if (code.startsWith("en")) {
                    return LangCode.en_US;
                }
            }
        }
        return getDefaultLang();
    }

    public static String tr(CommandSender sender, String key, Object... args) {
        return i18n.tr(getLangCode(sender), key, args);
    }

    public static String tr(LangCode lang, String key, Object... args) {
        return i18n.tr(lang, key, args);
    }

}
