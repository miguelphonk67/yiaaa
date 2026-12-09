package com.example.nieblafog;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * /niebla <subcomando>               -> afecta a TODOS los jugadores
 * /niebla <jugadores> <subcomando>   -> afecta solo a los jugadores del selector (@a, @p, nombre, @a[distance=..50]...)
 * /fog es un alias.
 */
public final class FogCommands {
    private static final String PREFIX = "\u00a7b[Niebla]\u00a7r ";
    private static final String TARGETS = "jugadores";

    private static final Map<String, int[]> COLORES = new LinkedHashMap<>();
    private static final Object[][] PRESETS = {
            {"suave", 0.0, 260.0},
            {"normal", -30.0, 130.0},
            {"densa", -60.0, 70.0},
            {"espesa", -150.0, 35.0}
    };

    static {
        COLORES.put("defecto", FogState.DEF_RGB);
        COLORES.put("gris", new int[]{160, 160, 165});
        COLORES.put("blanco", new int[]{235, 235, 240});
        COLORES.put("negro", new int[]{15, 15, 18});
        COLORES.put("azul", new int[]{80, 120, 190});
        COLORES.put("rojo", new int[]{170, 50, 50});
        COLORES.put("verde", new int[]{90, 140, 90});
        COLORES.put("naranja", new int[]{210, 130, 60});
        COLORES.put("amarillo", new int[]{210, 200, 120});
        COLORES.put("morado", new int[]{130, 90, 160});
    }

    private FogCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("niebla")
                .requires(src -> src.hasPermission(2))
                .executes(FogCommands::usage);
        addActions(root, false);

        RequiredArgumentBuilder<CommandSourceStack, ?> targets =
                Commands.argument(TARGETS, EntityArgument.players());
        addActions(targets, true);
        root.then(targets);

        LiteralCommandNode<CommandSourceStack> node = dispatcher.register(root);
        dispatcher.register(Commands.literal("fog").requires(src -> src.hasPermission(2)).redirect(node));
    }

    private static void addActions(ArgumentBuilder<CommandSourceStack, ?> n, boolean t) {
        n.then(Commands.literal("estado").executes(c -> estado(c, t)));

        n.then(Commands.literal("on").executes(c -> update(c, t, s -> s.enabled = true,
                s -> "Niebla \u00a7aactivada")));
        n.then(Commands.literal("off").executes(c -> update(c, t, s -> s.enabled = false,
                s -> "Niebla \u00a7cdesactivada")));
        n.then(Commands.literal("toggle").executes(c -> update(c, t, s -> s.enabled = !s.enabled,
                s -> "Niebla " + (s.enabled ? "\u00a7aactivada" : "\u00a7cdesactivada"))));

        n.then(Commands.literal("lluvia")
                .then(Commands.literal("on").executes(c -> update(c, t, s -> s.onlyRain = true,
                        s -> "Solo con lluvia: \u00a7aon")))
                .then(Commands.literal("off").executes(c -> update(c, t, s -> s.onlyRain = false,
                        s -> "Solo con lluvia: \u00a7cno (siempre)")))
                .then(Commands.literal("toggle").executes(c -> update(c, t, s -> s.onlyRain = !s.onlyRain,
                        s -> "Solo con lluvia: " + (s.onlyRain ? "\u00a7aon" : "\u00a7cno (siempre)")))));

        LiteralArgumentBuilder<CommandSourceStack> color = Commands.literal("color");
        for (Map.Entry<String, int[]> e : COLORES.entrySet()) {
            int[] rgb = e.getValue();
            color.then(Commands.literal(e.getKey()).executes(c -> setColor(c, t, rgb[0], rgb[1], rgb[2])));
        }
        color.then(Commands.literal("hex").then(Commands.argument("codigo", StringArgumentType.word())
                .executes(c -> setHex(c, t))));
        color.then(Commands.argument("r", IntegerArgumentType.integer(0, 255))
                .then(Commands.argument("g", IntegerArgumentType.integer(0, 255))
                        .then(Commands.argument("b", IntegerArgumentType.integer(0, 255))
                                .executes(c -> setColor(c, t,
                                        IntegerArgumentType.getInteger(c, "r"),
                                        IntegerArgumentType.getInteger(c, "g"),
                                        IntegerArgumentType.getInteger(c, "b"))))));
        n.then(color);

        n.then(Commands.literal("inicio").then(Commands.argument("bloques", DoubleArgumentType.doubleArg(-500.0, 500.0))
                .executes(c -> {
                    double v = DoubleArgumentType.getDouble(c, "bloques");
                    return update(c, t, s -> s.start = v, s -> "Inicio: \u00a7f" + fmt(s.start) + "\u00a7r bloques");
                })));

        n.then(Commands.literal("fin").then(Commands.argument("bloques", DoubleArgumentType.doubleArg(1.0, 1000.0))
                .executes(c -> {
                    double v = DoubleArgumentType.getDouble(c, "bloques");
                    return update(c, t, s -> s.end = v,
                            s -> "Fin (niebla total): \u00a7f" + fmt(s.end) + "\u00a7r bloques");
                })));

        n.then(Commands.literal("densidad").then(Commands.argument("factor", DoubleArgumentType.doubleArg(0.13, 100.0))
                .executes(c -> {
                    double f = DoubleArgumentType.getDouble(c, "factor");
                    double end = Math.max(1.0, Math.min(1000.0, FogState.DEF_END / f));
                    return update(c, t, s -> s.end = end,
                            s -> "Densidad x" + fmt(f) + " (fin = " + fmt(s.end) + " bloques)");
                })));

        LiteralArgumentBuilder<CommandSourceStack> preset = Commands.literal("preset");
        for (Object[] p : PRESETS) {
            String name = (String) p[0];
            double st = (Double) p[1];
            double en = (Double) p[2];
            preset.then(Commands.literal(name).executes(c -> update(c, t, s -> {
                s.start = st;
                s.end = en;
            }, s -> "Preset " + name + ": inicio " + fmt(st) + ", fin " + fmt(en))));
        }
        n.then(preset);

        n.then(Commands.literal("reset").executes(c -> update(c, t, s -> {
            s.start = FogState.DEF_START;
            s.end = FogState.DEF_END;
            s.red = FogState.DEF_RGB[0];
            s.green = FogState.DEF_RGB[1];
            s.blue = FogState.DEF_RGB[2];
            s.onlyRain = false;
        }, s -> "Valores restaurados por defecto")));
    }

    // ---------------------------------------------------------------- ejecucion

    private static int update(CommandContext<CommandSourceStack> c, boolean targeted,
                              Consumer<FogState> change, Function<FogState, String> msg) throws CommandSyntaxException {
        Collection<ServerPlayer> targets = targeted ? EntityArgument.getPlayers(c, TARGETS) : null;
        FogState result = FogManager.update(c.getSource().getServer(), targets, change);
        String scope = targeted ? " \u00a77(" + targets.size() + " jugador" + (targets.size() == 1 ? "" : "es") + ")"
                : " \u00a77(todos)";
        reply(c, msg.apply(result) + scope);
        return 1;
    }

    private static int setColor(CommandContext<CommandSourceStack> c, boolean t, int r, int g, int b)
            throws CommandSyntaxException {
        return update(c, t, s -> {
            s.red = r;
            s.green = g;
            s.blue = b;
        }, s -> "Color: " + rgbTxt(r, g, b));
    }

    private static int setHex(CommandContext<CommandSourceStack> c, boolean t) throws CommandSyntaxException {
        String code = StringArgumentType.getString(c, "codigo");
        if (code.startsWith("#")) code = code.substring(1);
        if (!code.matches("[0-9a-fA-F]{6}")) {
            c.getSource().sendFailure(Component.literal(
                    PREFIX + "\u00a7cHex invalido. Usa 6 digitos, por ejemplo: /niebla color hex 6F849E"));
            return 0;
        }
        int v = Integer.parseInt(code, 16);
        return setColor(c, t, (v >> 16) & 255, (v >> 8) & 255, v & 255);
    }

    private static int estado(CommandContext<CommandSourceStack> c, boolean targeted) throws CommandSyntaxException {
        if (targeted) {
            for (ServerPlayer p : EntityArgument.getPlayers(c, TARGETS)) {
                reply(c, "\u00a7e" + p.getGameProfile().getName() + "\u00a7r -> " + describe(FogManager.effective(p)));
            }
        } else {
            reply(c, "\u00a7eGlobal\u00a7r -> " + describe(FogManager.data(c.getSource().getServer()).global));
        }
        return 1;
    }

    private static int usage(CommandContext<CommandSourceStack> c) {
        reply(c, "Uso: /niebla [jugadores] on|off|toggle|lluvia|color|inicio|fin|densidad|preset|reset|estado");
        return 1;
    }

    // ---------------------------------------------------------------- helpers

    private static void reply(CommandContext<CommandSourceStack> c, String text) {
        c.getSource().sendSuccess(() -> Component.literal(PREFIX + text), true);
    }

    private static String describe(FogState s) {
        return "Niebla " + (s.enabled ? "\u00a7aactivada" : "\u00a7cdesactivada") + "\u00a7r"
                + " | Solo con lluvia: " + (s.onlyRain ? "si" : "no (siempre)")
                + " | Color: " + rgbTxt(s.red, s.green, s.blue)
                + " | Inicio: " + fmt(s.start)
                + " | Fin: " + fmt(s.end)
                + " | Densidad aprox.: x" + fmt(FogState.DEF_END / s.end);
    }

    private static String rgbTxt(int r, int g, int b) {
        return String.format(Locale.ROOT, "%d %d %d (#%02X%02X%02X)", r, g, b, r, g, b);
    }

    private static String fmt(double v) {
        if (v == Math.rint(v)) return String.valueOf((long) v);
        return String.format(Locale.ROOT, "%.2f", v);
    }
}
