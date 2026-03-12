package jdd.skyWar.tasks;

import jdd.skyWar.Message;
import jdd.skyWar.Game.Game;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.apache.commons.lang3.time.DurationFormatUtils;
import org.bukkit.scheduler.BukkitRunnable;

public class ChestRefillCountdown extends BukkitRunnable {
    
    private final Game game;
    private final int REFILL_TIME;
    private int secondsLeft;
    private String timeLeftFormatted;

    public ChestRefillCountdown(Game game) {
        this.game = game;
        REFILL_TIME = game.getGameConfiguration().getChestRefillCooldown();
        secondsLeft = REFILL_TIME;
    }

    @Override
    public void run() {
        timeLeftFormatted = DurationFormatUtils.formatDuration(secondsLeft * 1000L, "mm':'ss");

        if (game.isActive()){
            game.updateScoreboardChestRefill();

            if (secondsLeft == 0){
                game.getChestManager().fillAllChestsOnStart();
                game.broadcastTitle(MiniMessage.miniMessage().deserialize(Message.CHEST_REFILLED.text()),
                        Component.empty(), null);
                secondsLeft = REFILL_TIME;
            }

            secondsLeft--;
        }else
            cancel();
    }

    public int getTimeLeftInSeconds(){
        return secondsLeft;
    }

    public String getTimeLeftFormatted() {
        if (timeLeftFormatted==null)
            return "null";
        return timeLeftFormatted;
    }
}
