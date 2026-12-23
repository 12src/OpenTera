package opentera.module.pit;

import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.network.play.server.S02PacketChat;
import net.minecraft.util.EnumChatFormatting;
import opentera.config.IntOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.EventBus;
import opentera.event.client.ClientTickStartEvent;
import opentera.event.network.PacketReceiveEvent;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;

public class AutoQuickMaths implements Module {
    private static final Pattern CHALLENGE = Pattern.compile("QUICK MATHS! Solve: (.+)");
    private static final Pattern EXPRESSION = Pattern.compile("[\\d+\\-*()]{1,64}");
    private static final Pattern GROUP = Pattern.compile("\\(([^()]+)\\)");
    private static final Pattern PRODUCT = Pattern.compile("(\\d+)\\*(\\d+)");
    private static final Pattern SUM = Pattern.compile("(-?\\d+)([+-])(\\d+)");

    private IntOption minDelay;
    private IntOption maxDelay;
    private volatile int ticksLeft;
    private volatile String answer;

    @Override
    public String getName() {
        return "AutoQuickMaths";
    }

    @Override
    public Category getCategory() {
        return Category.PIT;
    }

    @Override
    public String getDescription() {
        return "Answers the Pit's QUICK MATHS! chat challenge";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        minDelay = general.addInt("Min Delay", 10, 0, 100, " t", "Shortest wait before the answer is sent");
        maxDelay = general.addInt("Max Delay", 30, 0, 100, " t", "Longest wait before the answer is sent");
        ModuleToggle.register(config, false, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        EventBus.CLIENT.register(this, ClientTickStartEvent.class, this::onTick);
        EventBus.CLIENT.register(this, PacketReceiveEvent.class, this::onPacket);
    }

    public void onDisable() {
        EventBus.CLIENT.unregister(this);
        answer = null;
    }

    public void onPacket(PacketReceiveEvent event) {
        if (!(event.getPacket() instanceof S02PacketChat)) return;
        S02PacketChat chat = (S02PacketChat) event.getPacket();
        if (chat.getType() == 2) return;
        String message = EnumChatFormatting.getTextWithoutFormattingCodes(chat.getChatComponent().getUnformattedText());
        Matcher challenge = CHALLENGE.matcher(message);
        if (!challenge.find()) return;
        String expression = challenge.group(1).replace(" ", "");
        if (!EXPRESSION.matcher(expression).matches()) return;
        int low = Math.min(minDelay.get(), maxDelay.get());
        ticksLeft = low + ThreadLocalRandom.current().nextInt(Math.max(maxDelay.get(), low) - low + 1);
        answer = Integer.toString(evaluate(expression));
    }

    public void onTick(ClientTickStartEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (answer == null || mc.thePlayer == null || ticksLeft-- > 0) return;
        mc.thePlayer.sendChatMessage("/ac " + answer);
        answer = null;
    }

    private static int evaluate(String expression) {
        Matcher group = GROUP.matcher(expression);
        if (group.find()) return evaluate(replace(expression, group, evaluate(group.group(1))));
        Matcher product = PRODUCT.matcher(expression);
        if (product.find()) {
            int result = Integer.parseInt(product.group(1)) * Integer.parseInt(product.group(2));
            return evaluate(replace(expression, product, result));
        }
        Matcher sum = SUM.matcher(expression);
        if (sum.find()) {
            int left = Integer.parseInt(sum.group(1));
            int right = Integer.parseInt(sum.group(3));
            return evaluate(replace(expression, sum, sum.group(2).equals("+") ? left + right : left - right));
        }
        return Integer.parseInt(expression);
    }

    private static String replace(String text, Matcher match, int result) {
        return text.substring(0, match.start()) + result + text.substring(match.end());
    }
}
