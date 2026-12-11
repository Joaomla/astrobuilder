package core;

import math.Matrix4f;
import org.lwjgl.glfw.Callbacks;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWErrorCallback;
import org.lwjgl.glfw.GLFWVidMode;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.nio.IntBuffer;

public class WindowManager implements AutoCloseable {
    public static final float FOV = 60.0f;
    public static final float Z_NEAR = 0.01f;
    public static final float Z_FAR = 1000.0f;

    private final String title;

    private int width;
    private int height;
    private long window = MemoryUtil.NULL;
    private boolean glfwInitialized;
    private GLFWErrorCallback errorCallback;

    private boolean resize;
    private boolean vSync;

    private Matrix4f projectionMatrix;

    public WindowManager(String title, int width, int height, boolean vSync) {
        this.title = title;
        this.width = width;
        this.height = height;
        this.vSync = vSync;

        this.projectionMatrix = new Matrix4f();
    }

    public void init() {
        if (window != MemoryUtil.NULL) {
            throw new IllegalStateException("core.WindowManager is already initialized");
        }

        errorCallback = GLFWErrorCallback.createPrint(System.err).set();

        if (!GLFW.glfwInit()) {
            cleanup();
            throw new IllegalStateException("Unable to initialize GLFW");
        }
        glfwInitialized = true;

        GLFW.glfwDefaultWindowHints();
        GLFW.glfwWindowHint(GLFW.GLFW_VISIBLE, GLFW.GLFW_FALSE);
        GLFW.glfwWindowHint(GLFW.GLFW_RESIZABLE, GLFW.GLFW_TRUE);
        GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MAJOR, 3);
        GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MINOR, 2);
        GLFW.glfwWindowHint(GLFW.GLFW_OPENGL_PROFILE, GLFW.GLFW_OPENGL_CORE_PROFILE);
        GLFW.glfwWindowHint(GLFW.GLFW_OPENGL_FORWARD_COMPAT, GLFW.GLFW_TRUE);

        boolean maximized = false;
        if (width <= 0 || height <= 0) {
            width = 100;
            height = 100;
            GLFW.glfwWindowHint(GLFW.GLFW_MAXIMIZED, GLFW.GLFW_TRUE);
            maximized = true;
        }

        window = GLFW.glfwCreateWindow(width, height, title, MemoryUtil.NULL, MemoryUtil.NULL);
        if (window == MemoryUtil.NULL) {
            cleanup();
            throw new RuntimeException("Failed to create the GLFW window");
        }

        GLFW.glfwSetFramebufferSizeCallback(window, (win, fbWidth, fbHeight) -> {
            this.width = fbWidth;
            this.height = fbHeight;
            this.resize = true;
            if (fbWidth > 0 && fbHeight > 0) {
                GL11.glViewport(0, 0, fbWidth, fbHeight);
                updateProjectionMatrix();
            }
        });

        GLFW.glfwSetKeyCallback(window, (win, key, scancode, action, mods) -> {
            if (key == GLFW.GLFW_KEY_ESCAPE && action == GLFW.GLFW_RELEASE) {
                GLFW.glfwSetWindowShouldClose(win, true);
            }
        });

        if (maximized) {
            GLFW.glfwMaximizeWindow(window);
        } else {
            long primaryMonitor = GLFW.glfwGetPrimaryMonitor();
            GLFWVidMode vidMode = primaryMonitor != MemoryUtil.NULL ? GLFW.glfwGetVideoMode(primaryMonitor) : null;
            if (vidMode != null) {
                GLFW.glfwSetWindowPos(window, (vidMode.width() - width) / 2, (vidMode.height() - height) / 2);
            }
        }

        GLFW.glfwMakeContextCurrent(window);
        GLFW.glfwSwapInterval(vSync ? 1 : 0);
        GLFW.glfwShowWindow(window);

        GL.createCapabilities();

        // Sync width/height with actual framebuffer dimensions (handles HiDPI scaling & maximization).
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer fbWidth = stack.mallocInt(1);
            IntBuffer fbHeight = stack.mallocInt(1);
            GLFW.glfwGetFramebufferSize(window, fbWidth, fbHeight);
            this.width = fbWidth.get(0);
            this.height = fbHeight.get(0);
        }

        if (width > 0 && height > 0) {
            GL11.glViewport(0, 0, width, height);
        }
        GL11.glClearColor(0.0f, 0.0f, 0.0f, 1.0f);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glEnable(GL11.GL_STENCIL_TEST);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glCullFace(GL11.GL_BACK);

        updateProjectionMatrix();
    }

    public void pollEvents() {
        requireWindow();
        GLFW.glfwPollEvents();
    }

    public void update() {
        GLFW.glfwSwapBuffers(requireWindow());
    }

    public void cleanup() {
        if (window != MemoryUtil.NULL) {
            Callbacks.glfwFreeCallbacks(window);
            GLFW.glfwDestroyWindow(window);
            window = MemoryUtil.NULL;
        }
        if (glfwInitialized) {
            GLFW.glfwTerminate();
            glfwInitialized = false;
        }
        if (errorCallback != null) {
            GLFW.glfwSetErrorCallback(null);
            errorCallback.free();
            errorCallback = null;
        }
    }

    @Override
    public void close() {
        cleanup();
    }

    public void setClearColour(float r, float g, float b, float a) {
        requireWindow();
        GL11.glClearColor(r, g, b, a);
    }

    public boolean isKeyPressed(int keycode) {
        return GLFW.glfwGetKey(requireWindow(), keycode) == GLFW.GLFW_PRESS;
    }

    public boolean windowShouldClose() {
        return GLFW.glfwWindowShouldClose(requireWindow());
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        GLFW.glfwSetWindowTitle(requireWindow(), title);
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public long getWindow() {
        return window;
    }

    public Matrix4f getProjectionMatrix() {
        return projectionMatrix;
    }

    public Matrix4f updateProjectionMatrix() {
        if (width > 0 && height > 0) {
            float aspectRatio = (float) width / height;
            projectionMatrix = Matrix4f.perspective(FOV, aspectRatio, Z_NEAR, Z_FAR);
        }
        return projectionMatrix;
    }

    public boolean isResize() {
        return resize;
    }

    public void setResize(boolean resize) {
        this.resize = resize;
    }

    public boolean isvSync() {
        return vSync;
    }

    public void setvSync(boolean vSync) {
        this.vSync = vSync;
        if (window != MemoryUtil.NULL) {
            GLFW.glfwSwapInterval(vSync ? 1 : 0);
        }
    }

    private long requireWindow() {
        if (window == MemoryUtil.NULL) {
            throw new IllegalStateException("core.WindowManager has not been initialized; call init() first.");
        }
        return window;
    }
}
