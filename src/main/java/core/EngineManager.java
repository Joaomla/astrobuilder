package core;

import utils.Consts;

import java.util.Objects;

public class EngineManager {
    public static final long NANOSECOND = 1000000000L;
    public static final float FRAMERATE = 1000.0f;

    private static final double FRAME_TIME = 1.0 / FRAMERATE;
    private static final double MAX_FRAME_DELTA = 0.25;
    private static final int MAX_UPDATES_PER_FRAME = 10;

    private int fps;
    private boolean isRunning;

    private final WindowManager window;

    public EngineManager(WindowManager window) {
        this.window = Objects.requireNonNull(window, "window must not be null");
    }

    private void init() {
        window.init();
    }

    public void start() {
        if (isRunning) {
            return;
        }
        init();
        run();
    }

    public void run() {
        isRunning = true;
        int frames = 0;
        long frameCounter = 0;
        long lastTime = System.nanoTime();
        double unprocessedTime = 0;

        try {
            while (isRunning) {
                boolean render = false;
                long startTime = System.nanoTime();
                long passedTime = startTime - lastTime;
                lastTime = startTime;

                double deltaSeconds = Math.min(passedTime / (double) NANOSECOND, MAX_FRAME_DELTA);
                unprocessedTime += deltaSeconds;
                frameCounter += passedTime;

                window.pollEvents();
                if (window.windowShouldClose()) {
                    stop();
                    break;
                }

                input();

                int updates = 0;
                while (unprocessedTime >= FRAME_TIME && updates < MAX_UPDATES_PER_FRAME) {
                    update();
                    unprocessedTime -= FRAME_TIME;
                    render = true;
                    updates++;
                }

                if (frameCounter >= NANOSECOND) {
                    setFps(frames);
                    window.setTitle("%s FPS: %d".formatted(Consts.TITLE, getFps()));
                    frames = 0;
                    frameCounter = 0;
                }

                if (render) {
                    render();
                    frames++;
                } else {
                    Thread.onSpinWait();
                }
            }
        } finally {
            isRunning = false;
            cleanup();
        }
    }

    private void stop() {
        if (!isRunning) {
            return;
        }
        isRunning = false;
    }

    private void input() {

    }

    private void render() {
        window.update();
    }

    private void update() {

    }

    private void cleanup() {
        window.cleanup();
    }

    public int getFps() {
        return fps;
    }

    private void setFps(int fps) {
        this.fps = fps;
    }
}
