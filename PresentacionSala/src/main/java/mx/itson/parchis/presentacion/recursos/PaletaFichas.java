package mx.itson.parchis.presentacion.recursos;

import java.awt.Color;
import mx.itson.parchis.dtos.ColorFicha;

public final class PaletaFichas {

    private PaletaFichas() {
    }

    public static Color de(ColorFicha color) {
        if (color == null) {
            return Color.GRAY;
        }
        return switch (color) {
            case ROJO -> new Color(0xD32F2F);
            case AZUL -> new Color(0x1976D2);
            case AMARILLO -> new Color(0xF9A825);
            case VERDE -> new Color(0x388E3C);
        };
    }

    public static String nombre(ColorFicha color) {
        String n = color.name();
        return n.charAt(0) + n.substring(1).toLowerCase();
    }
}
