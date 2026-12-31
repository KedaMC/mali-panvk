package com.keda.loopfix;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class Diag {
    private static Object logger;
    private static Method info;

    public static int surfaceAcquires;
    public static int surfacePresents;
    public static int surfaceConfigures;
    public static int surfaceBlits;
    public static int vkAcquires;
    public static int vkPresents;
    public static int vkConfigures;

    private static long reconfigureDue;
    private static long shot1Due;
    private static long shot2Due;
    private static long clearDue;
    private static boolean clearActive;
    private static boolean afterClose;
    private static int clearCalls;
    private static int clearErrors;
    private static Object pendingMc;
    private static int detailedRemaining;

    static {
        try {
            Class<?> lf = Class.forName("org.slf4j.LoggerFactory");
            logger = lf.getMethod("getLogger", String.class).invoke(null, "LoopFixDiag");
            info = Class.forName("org.slf4j.Logger").getMethod("info", String.class);
        } catch (Throwable t) {
            info = null;
        }
    }

    public static void log(String msg) {
        String line = "[LoopFixDiag] " + msg;
        try {
            if (info != null) info.invoke(logger, line);
            else System.out.println(line);
        } catch (Throwable t) {
            System.out.println(line + " (logerr " + t + ")");
        }
    }

    public static Object field(Object o, String name) {
        if (o == null) return null;
        Class<?> c = o.getClass();
        while (c != null) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f.get(o);
            } catch (NoSuchFieldException e) {
                c = c.getSuperclass();
            } catch (Throwable t) {
                return null;
            }
        }
        return null;
    }

    public static Object call(Object o, String name, Class<?>... types) {
        if (o == null) return null;
        try {
            Method m = o.getClass().getMethod(name, types);
            m.setAccessible(true);
            return m.invoke(o);
        } catch (Throwable t) {
            return null;
        }
    }

    public static String cls(Object o) {
        return o == null ? "null" : o.getClass().getName();
    }

    public static boolean takeDetailed() {
        if (detailedRemaining <= 0) return false;
        detailedRemaining--;
        return true;
    }

    public static String describeSurface(Object s) {
        if (s == null) return "surface=null";
        StringBuilder sb = new StringBuilder();
        sb.append("surface=").append(cls(s));
        sb.append(" backend=").append(cls(field(s, "backend")));
        sb.append(" acquired=").append(call(s, "isAcquired"));
        sb.append(" suboptimal=").append(call(s, "isSuboptimal"));
        sb.append(" config=").append(call(s, "currentConfiguration"));
        return sb.toString();
    }

    public static String describeTracker(Object t) {
        if (t == null) return "tracker=null";
        Object st = field(t, "clientState");
        Object closeDelay = field(t, "closeDelayMs");
        Object hasProgress = call(t, "hasProgress");
        Object serverProgress = call(t, "serverProgress");
        Object isReady = call(t, "isLevelReady");
        StringBuilder sb = new StringBuilder();
        sb.append("tracker@").append(Integer.toHexString(System.identityHashCode(t)));
        sb.append(" state=").append(st == null ? "null" : st.getClass().getSimpleName());
        if (st != null) {
            Object timeoutAfter = field(st, "timeoutAfter");
            if (timeoutAfter instanceof Long) {
                sb.append(" timeoutInMs=").append(((Long) timeoutAfter) - System.currentTimeMillis());
            }
            Object psr = field(st, "playerSectionReady");
            if (psr != null) sb.append(" playerSectionReady=").append(call(psr, "get"));
            Object readyAt = field(st, "readyAt");
            if (readyAt != null) sb.append(" readyAt=").append(readyAt);
        }
        sb.append(" closeDelayMs=").append(closeDelay);
        sb.append(" hasProgress=").append(hasProgress);
        sb.append(" serverProgress=").append(serverProgress);
        sb.append(" isLevelReady=").append(isReady);
        return sb.toString();
    }

    public static String forceLoadingReady(Object tracker, Object screen) {
        Object st = field(tracker, "clientState");
        String name = st == null ? "null" : st.getClass().getSimpleName();
        StringBuilder sb = new StringBuilder();
        sb.append("from=").append(name);
        if ("WaitingForServer".equals(name)) {
            call(tracker, "loadingPacketsReceived");
            st = field(tracker, "clientState");
            name = st == null ? "null" : st.getClass().getSimpleName();
            sb.append("->loadingPacketsReceived->").append(name);
        }
        if ("WaitingForPlayerChunk".equals(name)) {
            Object psr = field(st, "playerSectionReady");
            if (psr instanceof java.util.concurrent.atomic.AtomicBoolean) {
                ((java.util.concurrent.atomic.AtomicBoolean) psr).set(true);
                sb.append("->playerSectionReady=true");
                call(tracker, "tickClientLoad");
                Object st2 = field(tracker, "clientState");
                sb.append("->state=").append(st2 == null ? "null" : st2.getClass().getSimpleName());
            }
        }
        if (call(tracker, "isLevelReady") != Boolean.TRUE) {
            call(tracker, "tickClientLoad");
            Object st3 = field(tracker, "clientState");
            String n3 = st3 == null ? "null" : st3.getClass().getSimpleName();
            if ("ClientLevelReady".equals(n3) && call(tracker, "isLevelReady") != Boolean.TRUE) {
                call(tracker, "isLevelReady");
            }
        }
        return sb.toString();
    }

    public static void requestReconfigure(Object mc) {
        if (afterClose) return;
        long now = System.currentTimeMillis();
        reconfigureDue = 0L;
        shot1Due = now + 4000L;
        shot2Due = now + 9000L;
        clearDue = now + 7000L;
        afterClose = true;
        pendingMc = mc;
        detailedRemaining = 30;
        log("DIAG afterClose: mod end_of_frame post effect test; screenshots 4000ms/9000ms; magenta clear from 7000ms");
    }

    public static boolean isAfterClose() {
        return afterClose;
    }

    public static boolean clearActive() {
        return clearActive;
    }

    public static void magentaClear(Object gameRenderer) {
        if (gameRenderer == null) return;
        try {
            Object mainRT = call(gameRenderer, "mainRenderTarget");
            if (mainRT == null) return;
            Class<?> rs = Class.forName("com.mojang.blaze3d.systems.RenderSystem");
            Object device = rs.getMethod("getDevice").invoke(null);
            Class<?> gpuDevice = Class.forName("com.mojang.renderpearl.api.device.GpuDevice");
            Object enc = gpuDevice.getMethod("createCommandEncoder").invoke(device);
            Class<?> cmdEnc = Class.forName("com.mojang.renderpearl.api.commands.CommandEncoder");
            Class<?> gpuTex = Class.forName("com.mojang.renderpearl.api.textures.GpuTexture");
            Class<?> vector4fc = Class.forName("org.joml.Vector4fc");
            Object color = mainRT.getClass().getMethod("getColorTexture").invoke(mainRT);
            Object depth = mainRT.getClass().getMethod("getDepthTexture").invoke(mainRT);
            Object magenta = Class.forName("org.joml.Vector4f")
                    .getConstructor(float.class, float.class, float.class, float.class)
                    .newInstance(1.0f, 0.0f, 1.0f, 1.0f);
            cmdEnc.getMethod("clearColorAndDepthTextures", gpuTex, vector4fc, gpuTex, double.class)
                    .invoke(enc, color, magenta, depth, 1.0d);
            clearCalls++;
            if (clearCalls == 1) log("EXPERIMENT magenta clear ACTIVE call#1 ok");
        } catch (Throwable t) {
            clearErrors++;
            if (clearErrors <= 3) log("magenta clear failed: " + t);
        }
    }

    public static void pollTasks(Object mc) {
        long now = System.currentTimeMillis();
        if (mc == null) mc = pendingMc;
        if (reconfigureDue != 0L && now >= reconfigureDue) {
            reconfigureDue = 0L;
            log("EXPERIMENT reconfigure now: " + reconfigureSurface(mc));
        }
        if (clearDue != 0L && now >= clearDue) {
            clearDue = 0L;
            clearActive = true;
            log("EXPERIMENT magenta clear scheduled ACTIVE now");
        }
        if (shot1Due != 0L && now >= shot1Due) {
            shot1Due = 0L;
            capture(mc, "shot1");
        }
        if (shot2Due != 0L && now >= shot2Due) {
            shot2Due = 0L;
            capture(mc, "shot2");
            pendingMc = null;
        }
    }

    public static String reconfigureSurface(Object mc) {
        try {
            Object s = field(mc, "windowSurface");
            if (s == null) return "noSurface";
            Object opt = call(s, "currentConfiguration");
            if (opt instanceof java.util.Optional && ((java.util.Optional<?>) opt).isPresent()) {
                Object cfg = ((java.util.Optional<?>) opt).get();
                for (Method m : s.getClass().getMethods()) {
                    if (m.getName().equals("configure") && m.getParameterCount() == 1) {
                        m.invoke(s, cfg);
                        return "reconfigured=" + cfg;
                    }
                }
                return "noConfigureMethod";
            }
            return "noConfig opt=" + opt;
        } catch (Throwable t) {
            return "err=" + t;
        }
    }

    public static void capture(Object mc, String tag) {
        try {
            Class<?> mcClass = Class.forName("net.minecraft.client.Minecraft");
            Class<?> shotClass = Class.forName("net.minecraft.client.Screenshot");
            Method grab = shotClass.getMethod("grab", mcClass, boolean.class);
            log("SCREENSHOT request " + tag);
            grab.invoke(null, mc, false);
        } catch (Throwable t) {
            log("SCREENSHOT request " + tag + " failed: " + t);
        }
    }
}
