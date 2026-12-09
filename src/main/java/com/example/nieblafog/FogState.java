package com.example.nieblafog;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

/** Estado de la niebla (lo que antes vivia en FogConfig). Sin referencias a clases de cliente. */
public class FogState {
    public static final double DEF_START = -30.0;
    public static final double DEF_END = 130.0;
    public static final int[] DEF_RGB = {111, 132, 158};

    public boolean enabled = true;
    public boolean onlyRain = false;
    public double start = DEF_START;
    public double end = DEF_END;
    public int red = DEF_RGB[0];
    public int green = DEF_RGB[1];
    public int blue = DEF_RGB[2];

    public static FogState disabled() {
        FogState s = new FogState();
        s.enabled = false;
        return s;
    }

    public FogState copy() {
        FogState s = new FogState();
        s.enabled = enabled;
        s.onlyRain = onlyRain;
        s.start = start;
        s.end = end;
        s.red = red;
        s.green = green;
        s.blue = blue;
        return s;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(enabled);
        buf.writeBoolean(onlyRain);
        buf.writeDouble(start);
        buf.writeDouble(end);
        buf.writeInt(red);
        buf.writeInt(green);
        buf.writeInt(blue);
    }

    public static FogState decode(FriendlyByteBuf buf) {
        FogState s = new FogState();
        s.enabled = buf.readBoolean();
        s.onlyRain = buf.readBoolean();
        s.start = buf.readDouble();
        s.end = buf.readDouble();
        s.red = buf.readInt();
        s.green = buf.readInt();
        s.blue = buf.readInt();
        return s;
    }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putBoolean("enabled", enabled);
        t.putBoolean("onlyRain", onlyRain);
        t.putDouble("start", start);
        t.putDouble("end", end);
        t.putInt("red", red);
        t.putInt("green", green);
        t.putInt("blue", blue);
        return t;
    }

    public static FogState load(CompoundTag t) {
        FogState s = new FogState();
        if (t.contains("enabled")) s.enabled = t.getBoolean("enabled");
        s.onlyRain = t.getBoolean("onlyRain");
        if (t.contains("start")) s.start = t.getDouble("start");
        if (t.contains("end")) s.end = t.getDouble("end");
        if (t.contains("red")) s.red = t.getInt("red");
        if (t.contains("green")) s.green = t.getInt("green");
        if (t.contains("blue")) s.blue = t.getInt("blue");
        return s;
    }
}
