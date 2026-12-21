package com.tylermessick.shinobipath.client.guide;

import com.tylermessick.shinobipath.client.input.Keys;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Guide text with {key} tokens swapped for the player's actual key bindings, so "press {ninja_mode}" reads "press R". */
public final class GuideText {
    private GuideText() {}

    private static final Pattern TOKEN = Pattern.compile("\\{([a-z_0-9]+)}");

    static KeyMapping key(String id) {
        Minecraft mc = Minecraft.getInstance();
        return switch (id) {
            case "ninja_mode" -> Keys.NINJA_MODE;
            case "jutsu_scroll" -> Keys.JUTSU_SCROLL;
            case "shinobi_card" -> Keys.SHINOBI_CARD;
            case "charge" -> Keys.CHARGE;
            case "dash" -> Keys.DASH;
            case "leap" -> Keys.LEAP;
            case "substitute" -> Keys.SUBSTITUTE;
            case "handbook" -> Keys.HANDBOOK;
            case "skill_tree" -> Keys.SKILL_TREE;
            case "rare_1" -> Keys.RARE.get(0);
            case "rare_2" -> Keys.RARE.get(1);
            case "rare_3" -> Keys.RARE.get(2);
            case "slot_1" -> mc.options.keyHotbarSlots[0];
            case "slot_10" -> Keys.SLOT_10;
            case "sneak" -> mc.options.keyShift;
            case "use" -> mc.options.keyUse;
            case "attack" -> mc.options.keyAttack;
            case "forward" -> mc.options.keyUp;
            default -> null;
        };
    }

    static final Map<String, String> WORDS = Map.of("rare_keys", "rare_1|rare_2|rare_3", "slots", "slot_1|slot_10");

    public static String keyName(String id) {
        if (WORDS.containsKey(id)) {
            String[] k = WORDS.get(id).split("\\|");
            return keyName(k[0]) + (id.equals("slots") ? "-" : "/") + keyName(k[1]) + (k.length > 2 ? "/" + keyName(k[2]) : "");
        }
        KeyMapping m = key(id);
        return m == null ? id : m.getTranslatedKeyMessage().getString().toUpperCase(java.util.Locale.ROOT);
    }

    /** The translated text of {@code langKey} with every {token} replaced. */
    public static String of(String langKey, Object... args) {
        String raw = Component.translatable(langKey, args).getString();
        Matcher m = TOKEN.matcher(raw);
        StringBuilder out = new StringBuilder();
        while (m.find()) m.appendReplacement(out, Matcher.quoteReplacement("[" + keyName(m.group(1)) + "]"));
        m.appendTail(out);
        return out.toString();
    }
}
