package opentera.module.profile;

import java.util.UUID;
import opentera.module.pit.Denicker;

public final class PlayerLists {
    public final ProfileList enemy = ProfileList.enemy();
    public final ProfileList truce = ProfileList.truce();
    public final ProfileList watch = ProfileList.watch();

    public PlayerLists(Denicker aliases) {
        enemy.setAliases(aliases);
        truce.setAliases(aliases);
        watch.setAliases(aliases);
    }

    public boolean contains(UUID id) {
        return enemy.contains(id) || watch.contains(id) || truce.contains(id);
    }
}
