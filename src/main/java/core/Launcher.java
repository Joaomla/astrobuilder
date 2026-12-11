package core;

import utils.Consts;

public class Launcher {

    public static void main(String[] args) {
        boolean failed = false;
        try (WindowManager window = new WindowManager(Consts.TITLE, 1600, 900, false)) {
            EngineManager engine = new EngineManager(window);
            try {
                engine.start();
            } catch (Exception e) {
                failed = true;
                e.printStackTrace();
            }
        }
        if (failed) {
            System.exit(1);
        }
    }
}
