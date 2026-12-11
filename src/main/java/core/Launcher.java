package core;

import utils.Consts;

public class Launcher {

    private static WindowManager window;
    private static EngineManager engine;

    public static void main(String[] args) {
        try (WindowManager newWindow = new WindowManager(Consts.TITLE, 1600, 900, false)) {
            window = newWindow;
            engine = new EngineManager();

            try {
                engine.start();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    public static WindowManager getWindow() {
        return window;
    }
}
