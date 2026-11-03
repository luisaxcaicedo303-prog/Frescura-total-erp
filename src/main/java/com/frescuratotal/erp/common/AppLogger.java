package com.frescuratotal.erp.common;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.FileHandler;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/**
 * PROCESO: Guarda un diario de lo que pasa en el programa (errores y
 * operaciones importantes) en el archivo logs/erp.log. No escribe en
 * pantalla para no mezclarse con los menus.
 *
 * @author LUISA CAICEDO
 */
public final class AppLogger {

    private static boolean configured = false;

    private AppLogger() {
    }

    // entrega el registrador de la clase que lo pide
    public static synchronized Logger get(Class<?> owner) {
        configure();
        return Logger.getLogger(owner.getName());
    }

    // prepara el archivo de registro una sola vez
    private static void configure() {
        if (configured) {
            return;
        }
        configured = true;

        Logger root = Logger.getLogger("");

        // quita la salida a pantalla que Java trae por defecto
        for (Handler handler : root.getHandlers()) {
            root.removeHandler(handler);
        }

        try {
            System.setProperty("java.util.logging.SimpleFormatter.format",
                    "%1$tF %1$tT %4$s %3$s - %5$s%6$s%n");
            Files.createDirectories(Path.of("logs"));
            FileHandler file = new FileHandler("logs/erp.log", 500_000, 3, true);
            file.setEncoding("UTF-8");
            file.setFormatter(new SimpleFormatter());
            root.addHandler(file);
        } catch (IOException | SecurityException e) {
            // si no se puede crear el archivo el programa sigue sin diario
        }

        root.setLevel(Level.INFO);
    }
}
