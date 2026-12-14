package cn.craftnext.gomoku.command;

import cn.craftnext.gomoku.utils.I18n;
import cn.nukkit.Player;
import cn.nukkit.command.Command;
import cn.nukkit.command.CommandSender;
import cn.nukkit.command.data.CommandParameter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @author SmallasWater
 */
public abstract class BaseCommand extends Command {

    private final ArrayList<BaseSubCommand> subCommand = new ArrayList<>();
    private final ConcurrentHashMap<String, Integer> subCommands = new ConcurrentHashMap<>();

    public BaseCommand(String name, String description) {
        super(name.toLowerCase(Locale.ROOT), description);
    }

    /**
     * 判断权限
     *
     * @param sender 玩家
     * @return 是否拥有权限
     */
    public boolean hasPermission(CommandSender sender) {
        return sender.hasPermission(this.getPermission());
    }

    @Override
    public boolean execute(CommandSender sender, String s, String[] args) {
        if (hasPermission(sender)) {
            if (args.length > 0) {
                String subCommand = args[0].toLowerCase();
                if (subCommands.containsKey(subCommand)) {
                    BaseSubCommand command = this.subCommand.get(this.subCommands.get(subCommand));
                    if (command.canUser(sender)) {
                        return command.execute(sender, s, args);
                    } else if (sender.isPlayer()) {
                        sender.sendMessage(I18n.tr(sender, "gomoku.command.no_permission"));
                    } else {
                        sender.sendMessage(I18n.tr(sender, "gomoku.command.only_in_game"));
                    }
                } else {
                    this.sendHelp(sender);
                }
            } else {
                if (sender instanceof Player) {
                    this.sendGUI((Player) sender);
                } else {
                    this.sendHelp(sender);
                }
            }
            return true;
        }
        sender.sendMessage(I18n.tr(sender, "gomoku.command.no_permission"));
        return true;
    }

    /**
     * 发送帮助
     *
     * @param sender 玩家
     */
    public abstract void sendHelp(CommandSender sender);

    /**
     * 发送GUI
     *
     * @param player 玩家
     */
    public abstract void sendGUI(Player player);

    protected void addSubCommand(BaseSubCommand cmd) {
        this.subCommand.add(cmd);
        int commandId = (this.subCommand.size()) - 1;
        this.subCommands.put(cmd.getName().toLowerCase(), commandId);
        for (String alias : cmd.getAliases()) {
            this.subCommands.put(alias.toLowerCase(), commandId);
        }
        this.loadCommandBase();
    }

    protected void loadCommandBase() {
        this.commandParameters.clear();
        for (BaseSubCommand subCommand : this.subCommand) {
            LinkedList<CommandParameter> parameters = new LinkedList<>();
            parameters.add(CommandParameter.newEnum(subCommand.getName(), new String[]{subCommand.getName()}));
            parameters.addAll(Arrays.asList(subCommand.getParameters()));
            this.commandParameters.put(subCommand.getName(), parameters.toArray(new CommandParameter[0]));
        }
    }

}
