package opentera.module.pit;

import java.util.Collections;
import java.util.Set;
import opentera.config.BooleanOption;
import opentera.module.profile.ProfileList;

final class DropWatch {
    final ProfileList profiles;
    final BooleanOption dropOption;
    final BooleanOption joinOption;
    final BooleanOption dropSoundOption;
    final BooleanOption joinSoundOption;
    Set<String> presentEntityNames = Collections.emptySet();
    Set<String> listedNames = Collections.emptySet();

    DropWatch(ProfileList profiles, BooleanOption dropOption, BooleanOption joinOption,
            BooleanOption dropSoundOption, BooleanOption joinSoundOption) {
        this.profiles = profiles;
        this.dropOption = dropOption;
        this.joinOption = joinOption;
        this.dropSoundOption = dropSoundOption;
        this.joinSoundOption = joinSoundOption;
    }
}
