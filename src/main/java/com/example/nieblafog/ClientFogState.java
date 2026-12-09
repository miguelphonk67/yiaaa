package com.example.nieblafog;

/** Ultimo estado recibido del servidor. Apagada hasta que el servidor mande algo. */
public final class ClientFogState {
    private static volatile FogState current = FogState.disabled();

    private ClientFogState() {}

    public static FogState get() {
        return current;
    }

    public static void set(FogState s) {
        current = s;
    }

    public static void reset() {
        current = FogState.disabled();
    }
}
