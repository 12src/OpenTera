package opentera.game.pit;

import net.minecraft.util.EnumChatFormatting;

public enum PitEnchantmentType {
    S_BEAT_THE_SPAMMERS("Beat the Spammers", "BTS", PitItemType.SWORD, false, false, EnumChatFormatting.YELLOW),
    S_BOUNTY_REAPER("Bounty Reaper", "BR", PitItemType.SWORD, false, true, EnumChatFormatting.GOLD),
    S_COMBO_DAMAGE("Combo: Damage", "CD", PitItemType.SWORD, false, true, EnumChatFormatting.DARK_RED),
    S_DIAMOND_STOMP("Diamond Stomp", "DS", PitItemType.SWORD, false, true, EnumChatFormatting.AQUA),
    S_FANCY_RAIDER("Fancy Raider", "FR", PitItemType.SWORD, false, true, EnumChatFormatting.YELLOW),
    S_GRASSHOPPER("Grasshopper", "Grasshopper", PitItemType.SWORD, false, false, EnumChatFormatting.YELLOW),
    S_GOLD_AND_BOOSTED("Gold and Boosted", "GAB", PitItemType.SWORD, false, false, EnumChatFormatting.YELLOW),
    S_KING_BUSTER("King Buster", "KB", PitItemType.SWORD, false, true, EnumChatFormatting.YELLOW),
    S_PAIN_FOCUS("Pain Focus", "PF", PitItemType.SWORD, false, true, EnumChatFormatting.DARK_RED),
    S_PUNISHER("Punisher", "Punisher", PitItemType.SWORD, false, true, EnumChatFormatting.YELLOW),
    S_SHARK("Shark", "Shark", PitItemType.SWORD, false, true, EnumChatFormatting.DARK_RED),
    S_SHARP("Sharp", "Sharp", PitItemType.SWORD, false, true, EnumChatFormatting.YELLOW),
    S_COMBO_XP("Combo: XP", "CXP", PitItemType.SWORD, false, false, EnumChatFormatting.AQUA),
    S_SWEATY("Sweaty", "SW", PitItemType.SWORD, false, true, EnumChatFormatting.AQUA),
    S_XP_BOOST("XP Boost", "XP Boost", PitItemType.SWORD, false, false, EnumChatFormatting.AQUA),
    S_XP_BUMP("XP Bump", "XP Bump", PitItemType.SWORD, false, false, EnumChatFormatting.AQUA),
    S_CRITICALLY_RICH("Critically Rich", "CR", PitItemType.SWORD, false, false, EnumChatFormatting.GOLD),
    S_GOLD_BOOST("Gold Boost", "GBOOST", PitItemType.SWORD, false, true, EnumChatFormatting.GOLD),
    S_GOLD_BUMP("Gold Bump", "GBUMP", PitItemType.SWORD, false, true, EnumChatFormatting.GOLD),
    S_MOCTEZUMA("Moctezuma", "MOCT", PitItemType.SWORD, false, true, EnumChatFormatting.GOLD),
    S_PITPOCKET("Pitpocket", "Pitpocket", PitItemType.SWORD, false, false, EnumChatFormatting.GOLD),
    S_SIERRA("Sierra", "Sierra", PitItemType.SWORD, false, false, EnumChatFormatting.GRAY),
    S_STRIKE_GOLD("Strike Gold", "Strike Gold", PitItemType.SWORD, false, false, EnumChatFormatting.GOLD),
    S_PANTS_RADAR("Pants Radar", "Pants Radar", PitItemType.SWORD, false, false, EnumChatFormatting.LIGHT_PURPLE),
    S_BERSERKER("Berserker", "Berserker", PitItemType.SWORD, false, false, EnumChatFormatting.YELLOW),
    S_BRUISER("Bruiser", "BR", PitItemType.SWORD, false, true, EnumChatFormatting.BLUE),
    S_BULLET_TIME("Bullet Time", "BT", PitItemType.SWORD, false, true, EnumChatFormatting.BLUE),
    S_COMBO_HEAL("Combo: Heal", "CHEAL", PitItemType.SWORD, false, true, EnumChatFormatting.RED),
    S_COMBO_SWIFT("Combo: Swift", "SWIFT", PitItemType.SWORD, false, true, EnumChatFormatting.YELLOW),
    S_COUNTER_JANITOR("Counter-Janitor", "JANITOR", PitItemType.SWORD, false, false, EnumChatFormatting.BLUE),
    S_CRUSH("Crush", "Crush", PitItemType.SWORD, false, true, EnumChatFormatting.YELLOW),
    S_DUELIST("Duelist", "Duelist", PitItemType.SWORD, false, true, EnumChatFormatting.DARK_RED),
    S_GUTS("Guts", "Guts", PitItemType.SWORD, false, false, EnumChatFormatting.RED),
    S_LIFESTEAL("Lifesteal", "LS", PitItemType.SWORD, false, true, EnumChatFormatting.RED),
    S_REVENGEANCE("Revengeance", "Revengeance", PitItemType.SWORD, false, false, EnumChatFormatting.YELLOW),
    S_SPEEDY_KILL("Speedy Kill", "Speedy Kill", PitItemType.SWORD, false, false, EnumChatFormatting.BLUE),
    S_BILLIONAIRE("Billionaire", "BILL", PitItemType.SWORD, true, true, EnumChatFormatting.DARK_RED),
    S_COMBO_PERUNS_WRATH("Combo: Perun's Wrath", "PERUN", PitItemType.SWORD, true, true, EnumChatFormatting.DARK_RED),
    S_COMBO_STUN("Combo: Stun", "STUN", PitItemType.SWORD, true, true, EnumChatFormatting.RED),
    S_EXECUTIONER("Executioner", "EXE", PitItemType.SWORD, true, true, EnumChatFormatting.GOLD),
    S_GAMBLE("Gamble", "Gamble", PitItemType.SWORD, true, true, EnumChatFormatting.YELLOW),
    S_HEALER("Healer", "Healer", PitItemType.SWORD, true, true, EnumChatFormatting.RED),
    S_HEMORRHAGE("Hemorrhage", "HEMO", PitItemType.SWORD, true, true, EnumChatFormatting.DARK_RED),
    S_KNOCKBACK("Knockback", "Knockback", PitItemType.SWORD, true, true, EnumChatFormatting.BLUE),
    S_SPEEDY_HIT("Speedy Hit", "Speedy Hit", PitItemType.SWORD, true, false, EnumChatFormatting.BLUE),
    S_THE_PUNCH("The Punch", "PUNCH", PitItemType.SWORD, true, true, EnumChatFormatting.YELLOW),

    B_BOTTOMLESS_QUIVER("Bottomless Quiver", "BQ", PitItemType.BOW, false, false, EnumChatFormatting.GRAY),
    B_FIRST_SHOT("First Shot", "First Shot", PitItemType.BOW, false, false, EnumChatFormatting.YELLOW),
    B_FLETCHING("Fletching", "Fletching", PitItemType.BOW, false, false, EnumChatFormatting.YELLOW),
    B_JUMPSPAMMER("Jumpspammer", "Jumpspammer", PitItemType.BOW, false, false, EnumChatFormatting.YELLOW),
    B_SNIPER("Sniper", "Sniper", PitItemType.BOW, false, false, EnumChatFormatting.YELLOW),
    B_SPAMMER_AND_PROUD("Spammer and Proud", "SAP", PitItemType.BOW, false, false, EnumChatFormatting.YELLOW),
    B_SWEATY("Sweaty", "SW", PitItemType.BOW, false, false, EnumChatFormatting.AQUA),
    B_XP_BOOST("XP Boost", "XP Boost", PitItemType.BOW, false, false, EnumChatFormatting.AQUA),
    B_XP_BUMP("XP Bump", "XP Bump", PitItemType.BOW, false, false, EnumChatFormatting.AQUA),
    B_CRITICALLY_RICH("Critically Rich", "CR", PitItemType.BOW, false, false, EnumChatFormatting.GOLD),
    B_GOLD_BOOST("Gold Boost", "GBOOST", PitItemType.BOW, false, false, EnumChatFormatting.GOLD),
    B_GOLD_BUMP("Gold Bump", "GBUMP", PitItemType.BOW, false, false, EnumChatFormatting.GOLD),
    B_MOCTEZUMA("Moctezuma", "MOCT", PitItemType.BOW, false, false, EnumChatFormatting.GOLD),
    B_STRIKE_GOLD("Strike Gold", "Strike Gold", PitItemType.BOW, false, false, EnumChatFormatting.GOLD),
    B_PANTS_RADAR("Pants Radar", "Pants Radar", PitItemType.BOW, false, false, EnumChatFormatting.LIGHT_PURPLE),
    B_ARROW_ARMORY("Arrow Armory", "Arrow Armory", PitItemType.BOW, false, false, EnumChatFormatting.YELLOW),
    B_CHIPPING("Chipping", "Chipping", PitItemType.BOW, false, true, EnumChatFormatting.YELLOW),
    B_FASTER_THAN_THEIR_SHADOW("Faster than their shadow", "FTTS", PitItemType.BOW, false, true, EnumChatFormatting.BLUE),
    B_MIXED_COMBAT("Mixed Combat", "Mixed Combat", PitItemType.BOW, false, false, EnumChatFormatting.YELLOW),
    B_PARASITE("Parasite", "Parasite", PitItemType.BOW, false, true, EnumChatFormatting.RED),
    B_PIN_DOWN("Pin down", "PIN", PitItemType.BOW, false, true, EnumChatFormatting.YELLOW),
    B_PUSH_COMES_TO_SHOVE("Push comes to shove", "PCTS", PitItemType.BOW, false, true, EnumChatFormatting.BLUE),
    B_SPRINT_DRAIN("Sprint Drain", "DRAIN", PitItemType.BOW, false, true, EnumChatFormatting.BLUE),
    B_WHAT_DOESNT_KILL_YOU("What doesn't kill you", "WDKS", PitItemType.BOW, false, true, EnumChatFormatting.YELLOW),
    B_WASP("Wasp", "Wasp", PitItemType.BOW, false, true, EnumChatFormatting.DARK_RED),
    B_DEVIL_CHICKS("Devil Chicks!", "Devil Chicks!", PitItemType.BOW, true, true, EnumChatFormatting.RED),
    B_EXPLOSIVE("Explosive", "Explosive", PitItemType.BOW, true, true, EnumChatFormatting.RED),
    B_LUCKY_SHOT("Lucky Shot", "Lucky Shot", PitItemType.BOW, true, true, EnumChatFormatting.DARK_RED),
    B_MEGA_LONGBOW("Mega Longbow", "MLB", PitItemType.BOW, true, true, EnumChatFormatting.GREEN),
    B_PULLBOW("Pullbow", "Pullbow", PitItemType.BOW, true, true, EnumChatFormatting.BLUE),
    B_TELEBOW("Telebow", "Telebow", PitItemType.BOW, true, true, EnumChatFormatting.YELLOW),
    B_TRUE_SHOT("True Shot", "True Shot", PitItemType.BOW, true, true, EnumChatFormatting.DARK_RED),
    B_VOLLEY("Volley", "Volley", PitItemType.BOW, true, true, EnumChatFormatting.YELLOW),
    B_ROBINHOOD("Robinhood", "Robinhood", PitItemType.BOW, true, true, EnumChatFormatting.DARK_RED),

    P_BILLY("Billy", "Billy", PitItemType.PANTS, false, false, EnumChatFormatting.GOLD),
    P_CRICKET("Cricket", "Cricket", PitItemType.PANTS, false, false, EnumChatFormatting.BLUE),
    P_DAVID_AND_GOLIATH("David and Goliath", "DAG", PitItemType.PANTS, false, true, EnumChatFormatting.YELLOW),
    P_DIAMOND_ALLERGY("Diamond Allergy", "DA", PitItemType.PANTS, false, false, EnumChatFormatting.BLUE),
    P_MCSWIMMER("McSwimmer", "McSwimmer", PitItemType.PANTS, false, false, EnumChatFormatting.BLUE),
    P_NOT_GLADIATOR("\"Not\" Gladiator", "NG", PitItemType.PANTS, false, true, EnumChatFormatting.BLUE),
    P_PROTECTION("Protection", "PROT", PitItemType.PANTS, false, false, EnumChatFormatting.BLUE),
    P_RING_ARMOR("Ring Armor", "Ring Armor", PitItemType.PANTS, false, false, EnumChatFormatting.BLUE),
    P_SWEATY("Sweaty", "SW", PitItemType.PANTS, false, true, EnumChatFormatting.AQUA),
    P_XP_BOOST("XP Boost", "XP Boost", PitItemType.PANTS, false, false, EnumChatFormatting.AQUA),
    P_XP_BUMP("XP Bump", "XP Bump", PitItemType.PANTS, false, false, EnumChatFormatting.AQUA),
    P_CRITICALLY_RICH("Critically Rich", "CR", PitItemType.PANTS, false, false, EnumChatFormatting.GOLD),
    P_GOLD_BOOST("Gold Boost", "GBOOST", PitItemType.PANTS, false, true, EnumChatFormatting.GOLD),
    P_GOLD_BUMP("Gold Bump", "GBUMP", PitItemType.PANTS, false, true, EnumChatFormatting.GOLD),
    P_LODBROK("Lodbrok", "Lodbrok", PitItemType.PANTS, false, false, EnumChatFormatting.GRAY),
    P_MOCTEZUMA("Moctezuma", "MOCT", PitItemType.PANTS, false, true, EnumChatFormatting.GOLD),
    P_NEGOTIATOR("Negotiator", "NEGO", PitItemType.PANTS, false, true, EnumChatFormatting.GOLD),
    P_PEBBLE("Pebble", "Pebble", PitItemType.PANTS, false, false, EnumChatFormatting.GOLD),
    P_PURPLE_GOLD("Purple Gold", "Purple Gold", PitItemType.PANTS, false, false, EnumChatFormatting.GRAY),
    P_SELF_CHECKOUT("Self-checkout", "SCO", PitItemType.PANTS, false, false, EnumChatFormatting.GOLD),
    P_STRIKE_GOLD("Strike Gold", "Strike Gold", PitItemType.PANTS, false, false, EnumChatFormatting.GOLD),
    P_PANTS_RADAR("Pants Radar", "Pants Radar", PitItemType.PANTS, false, false, EnumChatFormatting.GRAY),
    P_BOO_BOO("Boo-boo", "Boo-boo", PitItemType.PANTS, false, true, EnumChatFormatting.RED),
    P_COUNTER_OFFENSIVE("Counter-Offensive", "CO", PitItemType.PANTS, false, true, EnumChatFormatting.BLUE),
    P_CREATIVE("Creative", "Creative", PitItemType.PANTS, false, false, EnumChatFormatting.GRAY),
    P_CRITICALLY_FUNKY("Critically Funky", "CF", PitItemType.PANTS, false, true, EnumChatFormatting.BLUE),
    P_DANGER_CLOSE("Danger Close", "DC", PitItemType.PANTS, false, false, EnumChatFormatting.BLUE),
    P_EGGS("Eggs", "Eggs", PitItemType.PANTS, false, false, EnumChatFormatting.GRAY),
    P_ELECTROLYTES("Electrolytes", "Electrolytes", PitItemType.PANTS, false, false, EnumChatFormatting.GRAY),
    P_EXCESS("Excess", "Excess", PitItemType.PANTS, false, true, EnumChatFormatting.RED),
    P_GOLDEN_HEART("Golden Heart", "GH", PitItemType.PANTS, false, true, EnumChatFormatting.GOLD),
    P_GOTTA_GO_FAST("Gotta go fast", "GTGF", PitItemType.PANTS, false, true, EnumChatFormatting.YELLOW),
    P_HEARTS("Hearts", "Hearts", PitItemType.PANTS, false, false, EnumChatFormatting.RED),
    P_HUNT_THE_HUNTER("Hunt the Hunter", "HTH", PitItemType.PANTS, false, true, EnumChatFormatting.GOLD),
    P_LAST_STAND("Last Stand", "LS", PitItemType.PANTS, false, true, EnumChatFormatting.BLUE),
    P_MIRROR("Mirror", "MIR", PitItemType.PANTS, false, true, EnumChatFormatting.AQUA),
    P_PEROXIDE("Peroxide", "PERO", PitItemType.PANTS, false, true, EnumChatFormatting.RED),
    P_PRICK("Prick", "Prick", PitItemType.PANTS, false, true, EnumChatFormatting.DARK_RED),
    P_RESPAWN_ABSORPTION("Respawn: Absorption", "ABS", PitItemType.PANTS, false, true, EnumChatFormatting.GOLD),
    P_RESPAWN_RESISTANCE("Respawn: Resistance", "RES", PitItemType.PANTS, false, true, EnumChatFormatting.BLUE),
    P_REVITALIZE("Revitalize", "REVI", PitItemType.PANTS, false, true, EnumChatFormatting.RED),
    P_STEAKS("Steaks", "Steaks", PitItemType.PANTS, false, false, EnumChatFormatting.YELLOW),
    P_TNT("TNT", "TNT", PitItemType.PANTS, false, false, EnumChatFormatting.RED),
    P_ASSASSIN("Assassin", "Assassin", PitItemType.PANTS, true, true, EnumChatFormatting.YELLOW),
    P_DIVINE_MIRACLE("Divine Miracle", "DIVINE", PitItemType.PANTS, true, false, EnumChatFormatting.AQUA),
    P_ESCAPE_POD("Escape Pod", "POD", PitItemType.PANTS, true, true, EnumChatFormatting.RED),
    P_GOMRAWS_HEART("Gomraw's Heart", "GOMRAW", PitItemType.PANTS, true, false, EnumChatFormatting.GRAY),
    P_INSTABOOM("Instaboom", "INSTA", PitItemType.PANTS, true, true, EnumChatFormatting.RED),
    P_MARTYRDOM("Martyrdom", "Martyrdom", PitItemType.PANTS, true, true, EnumChatFormatting.GREEN),
    P_PHOENIX("Phoenix", "Phoenix", PitItemType.PANTS, true, true, EnumChatFormatting.RED),
    P_PIT_BLOB("Pit Blob", "Blob", PitItemType.PANTS, true, true, EnumChatFormatting.GREEN),
    P_RETRO_GRAVITY_MICROCOSM("Retro-Gravity Microcosm", "RGM", PitItemType.PANTS, true, true, EnumChatFormatting.DARK_RED),
    P_SINGULARITY("Singularity", "SING", PitItemType.PANTS, true, true, EnumChatFormatting.BLUE),
    P_SOLITUDE("Solitude", "SOLI", PitItemType.PANTS, true, true, EnumChatFormatting.BLUE),
    P_SNOWBALLS("Snowballs", "Snowballs", PitItemType.PANTS, true, false, EnumChatFormatting.GRAY),
    P_SNOWMEN_ARMY("Snowmen Army", "Snowmen Army", PitItemType.PANTS, true, false, EnumChatFormatting.GRAY),
    P_WOLF_PACK("Wolf Pack", "Wolf Pack", PitItemType.PANTS, true, true, EnumChatFormatting.YELLOW),
    P_PIT_MBA("Pit MBA", "MBA", PitItemType.PANTS, false, true, EnumChatFormatting.GOLD),
    P_FRACTIONAL_RESERVE("Fractional Reserve", "FRAC", PitItemType.PANTS, false, true, EnumChatFormatting.GOLD),
    P_PAPARAZZI("Paparazzi", "PAPA", PitItemType.PANTS, true, true, EnumChatFormatting.GOLD),
    P_DOUBLE_JUMP("Double-jump", "Double-jump", PitItemType.PANTS, false, true, EnumChatFormatting.YELLOW),
    P_ACE_OF_SPADES("Ace of Spades", "Ace of Spades", PitItemType.PANTS, false, true, EnumChatFormatting.BLUE),
    P_BRAKES("Brakes!", "Brakes!", PitItemType.PANTS, false, false, EnumChatFormatting.BLUE),
    P_COMBO_BREACHING_CHARGE("Combo: Breaching Charge", "BREACH", PitItemType.PANTS, false, true, EnumChatFormatting.DARK_RED),
    P_DO_IT_LIKE_THE_FRENCH("Do it like the French", "FRENCH", PitItemType.PANTS, false, true, EnumChatFormatting.DARK_RED),
    P_HEIGH_HO("Heigh-Ho", "Heigh-Ho", PitItemType.PANTS, false, true, EnumChatFormatting.DARK_RED),
    P_NEW_DEAL("New Deal", "New Deal", PitItemType.PANTS, false, true, EnumChatFormatting.GOLD),
    P_REALLY_TOXIC("Really Toxic", "TOXIC", PitItemType.PANTS, false, true, EnumChatFormatting.GREEN),
    P_SYBIL("Sybil", "Sybil", PitItemType.PANTS, false, true, EnumChatFormatting.YELLOW),
    P_REGULARITY("Regularity", "REG", PitItemType.PANTS, true, true, EnumChatFormatting.DARK_RED),
    P_THINK_OF_THE_PEOPLE("Think of the People", "TOTP", PitItemType.PANTS, true, true, EnumChatFormatting.YELLOW),
    P_SOMBER("Somber", "Somber", PitItemType.PANTS, false, true, EnumChatFormatting.LIGHT_PURPLE),
    P_GRIM_REAPER("Grim Reaper", "Grim Reaper", PitItemType.PANTS, false, true, EnumChatFormatting.LIGHT_PURPLE),
    P_HEDGE_FUND("Hedge Fund", "Hedge Fund", PitItemType.PANTS, false, true, EnumChatFormatting.LIGHT_PURPLE),
    P_LYCANTHROPY("Lycanthropy", "Lycanthropy", PitItemType.PANTS, false, true, EnumChatFormatting.LIGHT_PURPLE),
    P_MIND_ASSAULT("Mind Assault", "Mind Assault", PitItemType.PANTS, false, true, EnumChatFormatting.LIGHT_PURPLE),
    P_MISERY("Misery", "Misery", PitItemType.PANTS, false, true, EnumChatFormatting.LIGHT_PURPLE),
    P_NEEDLESS_SUFFERING("Needless Suffering", "Needless Suffering", PitItemType.PANTS, false, true, EnumChatFormatting.LIGHT_PURPLE),
    P_SANGUISUGE("Sanguisuge", "Sanguisuge", PitItemType.PANTS, false, true, EnumChatFormatting.LIGHT_PURPLE),
    P_SPITE("Spite", "Spite", PitItemType.PANTS, false, true, EnumChatFormatting.LIGHT_PURPLE),
    P_COMBO_VENOM("Combo: Venom", "Venom", PitItemType.PANTS, false, true, EnumChatFormatting.GREEN),
    P_GOLDEN_HANDCUFFS("Golden Handcuffs", "Golden Handcuffs", PitItemType.PANTS, false, true, EnumChatFormatting.LIGHT_PURPLE),
    P_HEARTRIPPER("Heartripper", "Heartripper", PitItemType.PANTS, false, true, EnumChatFormatting.LIGHT_PURPLE),
    P_NOSTALGIA("Nostalgia", "Nostalgia", PitItemType.PANTS, false, true, EnumChatFormatting.LIGHT_PURPLE),
    P_AEGIS("Aegis", "Aegis", PitItemType.PANTS, false, true, EnumChatFormatting.DARK_GREEN),
    P_HIDDEN_JEWEL("Hidden Jewel", "Hidden Jewel", PitItemType.PANTS, false, true, EnumChatFormatting.DARK_GREEN),
    P_WORM("Worm", "Worm", PitItemType.PANTS, false, true, EnumChatFormatting.DARK_GREEN),
    P_TRASH_PANDA("Trash Panda", "Trash Panda", PitItemType.PANTS, true, false, EnumChatFormatting.DARK_GREEN),
    P_CLUB_ROD("Club Rod", "Club Rod", PitItemType.PANTS, false, true, EnumChatFormatting.AQUA),
    GRANDMASTER("Grandmaster", "Grandmaster", PitItemType.PANTS, false, true, EnumChatFormatting.AQUA),
    LUCK_OF_THE_POND("Luck", "Luck", PitItemType.PANTS, false, true, EnumChatFormatting.AQUA),
    PORTABLE_POND("Portable Pond", "Portable Pond", PitItemType.PANTS, false, true, EnumChatFormatting.AQUA),
    RODBACK("Rodback", "Rodback", PitItemType.PANTS, false, true, EnumChatFormatting.AQUA),
    ROGUE("Rogue", "Rogue", PitItemType.PANTS, false, true, EnumChatFormatting.AQUA),
    TOUGH_CREW("Tough", "Tough", PitItemType.PANTS, false, true, EnumChatFormatting.AQUA),
    TROPHY("Trophy", "Trophy", PitItemType.PANTS, false, true, EnumChatFormatting.AQUA),
    UNITE("Unite", "Unite", PitItemType.PANTS, false, true, EnumChatFormatting.AQUA),
    STEREO("Stereo", "Stereo", PitItemType.PANTS, true, true, EnumChatFormatting.AQUA),

    C_GUARDIAN("Guardian", "Guardian", PitItemType.CHESTPLATE, false, true, EnumChatFormatting.AQUA);

    private final String name;
    private final String shortName;
    private final PitItemType itemType;
    private final boolean rare;
    private final boolean strong;
    private final EnumChatFormatting color;

    PitEnchantmentType(String name, String shortName, PitItemType itemType,
            boolean rare, boolean strong, EnumChatFormatting color) {
        this.name = name;
        this.shortName = shortName;
        this.itemType = itemType;
        this.rare = rare;
        this.strong = strong;
        this.color = color;
    }

    public static PitEnchantmentType find(String name, PitItemType itemType) {
        for (PitEnchantmentType type : values()) {
            if (type.name.equals(name) && type.itemType == itemType) return type;
        }
        return null;
    }

    public String getName() {
        return name;
    }

    public String getShortName() {
        return shortName;
    }

    public PitItemType getItemType() {
        return itemType;
    }

    public boolean isRare() {
        return rare;
    }

    public boolean isStrong() {
        return strong;
    }

    public EnumChatFormatting getColor() {
        return color;
    }
}
