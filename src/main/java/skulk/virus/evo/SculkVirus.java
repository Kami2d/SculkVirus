package skulk.virus.evo;

import org.bukkit.NamespacedKey;
import org.bukkit.plugin.java.JavaPlugin;
import skulk.virus.evo.commands.SculkVirusCommand;
import skulk.virus.evo.items.InfectionBottle;
import skulk.virus.evo.listeners.PlayerListener;
import skulk.virus.evo.managers.PluginManager;

public class SculkVirus extends JavaPlugin {

    private static SculkVirus instance;

    @Override
    public void onEnable() {
        instance = this;

        PluginManager.getInstance().initialize();

        getServer().getPluginManager().registerEvents(new PlayerListener(), this);

        getCommand("sculkvirus").setExecutor(new SculkVirusCommand());

        NamespacedKey key = new NamespacedKey(this, "infection_bottle");
        getServer().addRecipe(InfectionBottle.getRecipe(key));

        getLogger().info(getDescription().getName() + " has been enabled!");
    }

    @Override
    public void onDisable() {
        getLogger().info(getDescription().getName() + " has been disabled!");
    }

    public static SculkVirus getInstance() {
        return instance;
    }
}
