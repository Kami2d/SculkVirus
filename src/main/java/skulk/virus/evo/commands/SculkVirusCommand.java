package skulk.virus.evo.commands;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import skulk.virus.evo.data.PlayerData;
import skulk.virus.evo.managers.InfectionManager;
import skulk.virus.evo.managers.StageManager;

import java.util.ArrayList;
import java.util.List;

public class SculkVirusCommand implements CommandExecutor, TabCompleter {

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (args.length < 1) {
            sender.sendMessage("§8[§3SculkVirus§8] §7Uso: /sculkvirus <give|stage|cure> [player] [stage]");
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "give" -> handleGive(sender, args);
            case "stage" -> handleStage(sender, args);
            case "cure" -> handleCure(sender, args);
            default -> sender.sendMessage("§8[§3SculkVirus§8] §7Subcomandos: give, stage, cure");
        }
        return true;
    }

    private void handleGive(CommandSender sender, String[] args) {
        if (!sender.hasPermission("sculkvirus.give")) {
            sender.sendMessage("§8[§3SculkVirus§8] §cSem permissão!");
            return;
        }
        if (args.length < 2) {
            sender.sendMessage("§8[§3SculkVirus§8] §7Uso: /sculkvirus give <player>");
            return;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            sender.sendMessage("§8[§3SculkVirus§8] §cJogador não encontrado.");
            return;
        }

        InfectionManager.getInstance().applyInfection(target);
        sender.sendMessage("§8[§3SculkVirus§8] §7Infectado §e" + target.getName() + "§7.");
    }

    private void handleStage(CommandSender sender, String[] args) {
        if (!sender.hasPermission("sculkvirus.stage")) {
            sender.sendMessage("§8[§3SculkVirus§8] §cSem permissão!");
            return;
        }
        if (args.length < 3) {
            sender.sendMessage("§8[§3SculkVirus§8] §7Uso: /sculkvirus stage <player> <1-3>");
            return;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            sender.sendMessage("§8[§3SculkVirus§8] §cJogador não encontrado.");
            return;
        }

        int stage;
        try {
            stage = Integer.parseInt(args[2]);
        } catch (NumberFormatException e) {
            sender.sendMessage("§8[§3SculkVirus§8] §cEstágio inválido. Use 1, 2 ou 3.");
            return;
        }
        if (stage < 1 || stage > 3) {
            sender.sendMessage("§8[§3SculkVirus§8] §cEstágio inválido. Use 1, 2 ou 3.");
            return;
        }

        PlayerData data = InfectionManager.getInstance().getOrCreatePlayerData(target.getUniqueId());
        data.setInfected(true);
        data.setStage(stage);
        data.setInfectionStartTime(System.currentTimeMillis() - (stage == 1 ? 0 : stage == 2 ? 600_000 : 1_200_000));
        StageManager.getInstance().updateMaxHealth(target, stage);

        sender.sendMessage("§8[§3SculkVirus§8] §7Estágio §e" + stage + " §7aplicado a §e" + target.getName() + "§7.");
        target.sendMessage("§8[§3SculkVirus§8] §7Seu estágio foi alterado para §e" + stage + "§7.");
    }

    private void handleCure(CommandSender sender, String[] args) {
        if (!sender.hasPermission("sculkvirus.cure")) {
            sender.sendMessage("§8[§3SculkVirus§8] §cSem permissão!");
            return;
        }
        if (args.length < 2) {
            sender.sendMessage("§8[§3SculkVirus§8] §7Uso: /sculkvirus cure <player>");
            return;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            sender.sendMessage("§8[§3SculkVirus§8] §cJogador não encontrado.");
            return;
        }

        InfectionManager.getInstance().curePlayer(target);
        sender.sendMessage("§8[§3SculkVirus§8] §7Curado §e" + target.getName() + "§7.");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        List<String> completions = new ArrayList<>();
        if (args.length == 1) {
            completions.add("give");
            completions.add("stage");
            completions.add("cure");
        } else if (args.length == 2) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                completions.add(p.getName());
            }
        } else if (args.length == 3 && args[0].equalsIgnoreCase("stage")) {
            completions.add("1");
            completions.add("2");
            completions.add("3");
        }
        return completions;
    }
}
