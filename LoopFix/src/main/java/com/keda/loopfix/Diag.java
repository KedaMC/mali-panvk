package com.keda.loopfix;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.BitSet;
import java.util.List;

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

    // render pipeline counters
    public static volatile int grRenderHead;
    public static volatile int grRenderTail;
    public static volatile int grLevelHead;
    public static volatile int grLevelTail;
    public static volatile int lrHead;
    public static volatile int lrTail;
    public static volatile int fgbHead;
    public static volatile int fgbTail;
    public static volatile int guiRenderHead;
    public static volatile int guiRenderTail;
    public static volatile int guiDrawHead;
    public static volatile int guiDrawCalls;
    public static volatile int guiExecRanges;
    private static final StringBuilder passBuf = new StringBuilder();
    private static volatile String lastPasses = "";
    private static volatile String curPasses = "";

    private static long reconfigureDue;
    private static long shot1Due;
    private static long shot2Due;
    private static long samplePreDue;
    private static long modeImgDue;
    private static long sampleImgDue;
    private static long modeRpDue;
    private static long sampleRpDue;
    private static long modeOffDue;
    private static long sampleOffDue;
    private static boolean afterClose;
    private static int clearMode;
    private static int clearImageCalls;
    private static int clearRpCalls;
    private static int clearErrors;
    private static Object pendingMc;
    private static int detailedRemaining;
    private static volatile String lastSample = "none";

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
        shot1Due = now + 5000L;
        shot2Due = now + 8000L;
        samplePreDue = now + 3000L;
        modeImgDue = now + 4000L;
        sampleImgDue = now + 6000L;
        modeRpDue = now + 7000L;
        sampleRpDue = now + 9000L;
        modeOffDue = now + 10000L;
        sampleOffDue = now + 12000L;
        afterClose = true;
        pendingMc = mc;
        detailedRemaining = 30;
        log("DIAG phase2 afterClose: readback samples 3s/6s/9s/12s; clearImage 4-7s; clearRenderPass 7-10s; PNG 5s/8s");
    }

    public static boolean isAfterClose() {
        return afterClose;
    }

    public static void beginLevelFrame() {
        lrHead++;
        passBuf.setLength(0);
    }

    public static void endLevelFrame() {
        lrTail++;
        lastPasses = passBuf.toString();
    }

    public static void passEnter(String name) {
        if (passBuf.length() < 600) {
            if (passBuf.length() > 0) passBuf.append(',');
            passBuf.append(name);
        }
        curPasses = passBuf.toString();
    }

    public static void passExit(String name) {
    }

    public static void logFrameGraph(int count, Object builder) {
        if (count > 3 && count % 120 != 0) return;
        Object passes = field(builder, "passes");
        int n = passes instanceof List ? ((List<?>) passes).size() : -1;
        StringBuilder names = new StringBuilder();
        if (passes instanceof List) {
            int i = 0;
            for (Object p : (List<?>) passes) {
                if (i++ > 12) break;
                if (names.length() > 0) names.append(',');
                names.append(field(p, "name"));
            }
        }
        log("fgb.execute#" + count + " passes=" + n + " names=[" + names + "]");
    }

    public static String pipelineStats() {
        int lrOpen = lrHead - lrTail;
        int fgbOpen = fgbHead - fgbTail;
        int grOpen = grRenderHead - grRenderTail;
        return "gr=" + grRenderHead + "/" + grRenderTail + "(open=" + grOpen + ")"
                + " grLevel=" + grLevelHead + "/" + grLevelTail
                + " lr=" + lrHead + "/" + lrTail + "(open=" + lrOpen + ")"
                + " fgb=" + fgbHead + "/" + fgbTail + "(open=" + fgbOpen + ")"
                + " guiR=" + guiRenderHead + "/" + guiRenderTail
                + " guiDraw=" + guiDrawHead + " calls=" + guiDrawCalls + " ranges=" + guiExecRanges
                + " clearMode=" + clearMode + " imgCalls=" + clearImageCalls + " rpCalls=" + clearRpCalls + " clearErr=" + clearErrors
                + " passes=[" + lastPasses + "]"
                + " lastSample=" + lastSample;
    }

    // ---- clear probes ----

    public static void applyClear(Object gameRenderer) {
        int mode = clearMode;
        if (mode == 0 || gameRenderer == null) return;
        try {
            Object mainRT = call(gameRenderer, "mainRenderTarget");
            if (mainRT == null) return;
            Class<?> rs = Class.forName("com.mojang.blaze3d.systems.RenderSystem");
            Object device = rs.getMethod("getDevice").invoke(null);
            Class<?> gpuDevice = Class.forName("com.mojang.renderpearl.api.device.GpuDevice");
            Object enc = gpuDevice.getMethod("createCommandEncoder").invoke(device);
            Object magenta = Class.forName("org.joml.Vector4f")
                    .getConstructor(float.class, float.class, float.class, float.class)
                    .newInstance(1.0f, 0.0f, 1.0f, 1.0f);
            if (mode == 1) {
                Class<?> cmdEnc = Class.forName("com.mojang.renderpearl.api.commands.CommandEncoder");
                Class<?> gpuTex = Class.forName("com.mojang.renderpearl.api.textures.GpuTexture");
                Class<?> vector4fc = Class.forName("org.joml.Vector4fc");
                Object color = mainRT.getClass().getMethod("getColorTexture").invoke(mainRT);
                Object depth = mainRT.getClass().getMethod("getDepthTexture").invoke(mainRT);
                cmdEnc.getMethod("clearColorAndDepthTextures", gpuTex, vector4fc, gpuTex, double.class)
                        .invoke(enc, color, magenta, depth, 1.0d);
                clearImageCalls++;
                if (clearImageCalls == 1) log("CLEAR_IMG call#1 ok on " + mainRT.getClass().getName()
                        + "@" + Integer.toHexString(System.identityHashCode(mainRT))
                        + " tex@" + Integer.toHexString(System.identityHashCode(color)));
            } else if (mode == 2) {
                Class<?> rpl = Class.forName("net.minecraft.client.renderer.RenderPassLayouts");
                Object layout = rpl.getField("COLOR_DEPTH").get(null);
                Object colorView = mainRT.getClass().getMethod("getColorTextureView").invoke(mainRT);
                Object depthView = mainRT.getClass().getMethod("getDepthTextureView").invoke(mainRT);
                java.util.Optional<?> optColor = java.util.Optional.of(magenta);
                java.util.OptionalDouble optDepth = java.util.OptionalDouble.of(0.0d);
                java.util.function.Supplier<String> label = () -> "loopfix_clear";
                Object rp = null;
                for (Method m : enc.getClass().getMethods()) {
                    if (!m.getName().equals("createRenderPass")) continue;
                    Class<?>[] pt = m.getParameterTypes();
                    if (pt.length != 6) continue;
                    if (!pt[1].getName().endsWith("RenderPassLayout")) continue;
                    if (pt[3] != java.util.Optional.class) continue;
                    if (pt[5] != java.util.OptionalDouble.class) continue;
                    rp = m.invoke(enc, label, layout, colorView, optColor, depthView, optDepth);
                    break;
                }
                if (rp == null) {
                    clearErrors++;
                    if (clearErrors <= 3) log("CLEAR_RP no matching createRenderPass method");
                    return;
                }
                Method close = rp.getClass().getMethod("close");
                close.setAccessible(true);
                close.invoke(rp);
                clearRpCalls++;
                if (clearRpCalls == 1) log("CLEAR_RP call#1 ok on " + mainRT.getClass().getName()
                        + "@" + Integer.toHexString(System.identityHashCode(mainRT)));
            }
        } catch (Throwable t) {
            clearErrors++;
            if (clearErrors <= 5) log("CLEAR mode=" + mode + " failed: " + t);
        }
    }

    // ---- mainRT pixel readback ----

    public static void sample(Object mc, String tag) {
        try {
            Object gr = field(mc, "gameRenderer");
            Object mainRT = call(gr, "mainRenderTarget");
            if (mainRT == null) {
                log("SAMPLE " + tag + " no mainRT");
                return;
            }
            Object tex = call(mainRT, "getColorTexture");
            Object view = call(mainRT, "getColorTextureView");
            int rtId = System.identityHashCode(mainRT);
            int texId = System.identityHashCode(tex);
            int viewId = System.identityHashCode(view);
            int w = 0, h = 0;
            try { w = ((Number) field(mainRT, "width")).intValue(); h = ((Number) field(mainRT, "height")).intValue(); } catch (Throwable ignored) {}
            log("SAMPLE request " + tag + " rt=" + mainRT.getClass().getName() + "@" + Integer.toHexString(rtId)
                    + " tex=" + cls(tex) + "@" + Integer.toHexString(texId)
                    + " view=" + cls(view) + "@" + Integer.toHexString(viewId)
                    + " size=" + w + "x" + h + " clearMode=" + clearMode);
            Class<?> consumer = Class.forName("java.util.function.Consumer");
            InvocationHandler handler = (proxy, method, args) -> {
                String name = method.getName();
                if (name.equals("accept") && args != null && args.length == 1 && args[0] != null) {
                    Object img = args[0];
                    try {
                        analyzeImage(tag, img);
                    } finally {
                        try {
                            Method cl = img.getClass().getMethod("close");
                            cl.invoke(img);
                        } catch (Throwable ignored) {}
                    }
                }
                if (name.equals("toString")) return "LoopFixSampleConsumer";
                if (name.equals("hashCode")) return System.identityHashCode(proxy);
                if (name.equals("equals")) return proxy == args[0];
                return null;
            };
            Object proxy = Proxy.newProxyInstance(consumer.getClassLoader(), new Class<?>[]{consumer}, handler);
            Class<?> rtClass = Class.forName("com.mojang.blaze3d.pipeline.RenderTarget");
            Class<?> shotClass = Class.forName("net.minecraft.client.Screenshot");
            Method ts = shotClass.getMethod("takeScreenshot", rtClass, int.class, consumer);
            ts.invoke(null, mainRT, 1, proxy);
        } catch (Throwable t) {
            log("SAMPLE " + tag + " failed: " + t);
        }
    }

    private static void analyzeImage(String tag, Object img) {
        try {
            Method gw = img.getClass().getMethod("getWidth");
            Method gh = img.getClass().getMethod("getHeight");
            Method gp = img.getClass().getMethod("getPixel", int.class, int.class);
            int w = ((Number) gw.invoke(img)).intValue();
            int h = ((Number) gh.invoke(img)).intValue();
            long s0 = 0, s1 = 0, s2 = 0, s3 = 0;
            int n = 0;
            int corner = 0, center = 0;
            long hash = 1469598103934665603L;
            int mag = 0;
            for (int gy = 0; gy < 16; gy++) {
                int y = gy * (h - 1) / 15;
                for (int gx = 0; gx < 32; gx++) {
                    int x = gx * (w - 1) / 31;
                    int p = ((Number) gp.invoke(img, x, y)).intValue();
                    int c0 = p & 0xff, c1 = (p >> 8) & 0xff, c2 = (p >> 16) & 0xff, c3 = (p >>> 24) & 0xff;
                    s0 += c0; s1 += c1; s2 += c2; s3 += c3; n++;
                    hash = (hash ^ (p & 0xffffffffL)) * 1099511628211L;
                    if (c0 > 200 && c2 > 200 && c1 < 80) mag++;
                    if (gx == 0 && gy == 0) corner = p;
                    if (gx == 16 && gy == 8) center = p;
                }
            }
            String summary = "w=" + w + " h=" + h
                    + " mean=" + (s0 / n) + "," + (s1 / n) + "," + (s2 / n) + "," + (s3 / n)
                    + " mag=" + mag + "/" + n
                    + " corner=" + Integer.toHexString(corner)
                    + " center=" + Integer.toHexString(center)
                    + " hash=" + Long.toHexString(hash);
            lastSample = tag + ":" + summary;
            log("SAMPLE done " + tag + " " + summary + " clearMode=" + clearMode);
        } catch (Throwable t) {
            log("SAMPLE analyze " + tag + " failed: " + t);
        }
    }

    public static void pollTasks(Object mc) {
        long now = System.currentTimeMillis();
        if (mc == null) mc = pendingMc;
        if (reconfigureDue != 0L && now >= reconfigureDue) {
            reconfigureDue = 0L;
            log("EXPERIMENT reconfigure now: " + reconfigureSurface(mc));
        }
        if (modeImgDue != 0L && now >= modeImgDue) {
            modeImgDue = 0L;
            clearMode = 1;
            log("PHASE clearMode=1 (clearColorAndDepthTextures magenta) now=" + now);
        }
        if (modeRpDue != 0L && now >= modeRpDue) {
            modeRpDue = 0L;
            clearMode = 2;
            log("PHASE clearMode=2 (renderpass clear magenta) now=" + now);
        }
        if (modeOffDue != 0L && now >= modeOffDue) {
            modeOffDue = 0L;
            clearMode = 0;
            log("PHASE clearMode=0 (clear off) now=" + now);
        }
        if (samplePreDue != 0L && now >= samplePreDue) {
            samplePreDue = 0L;
            log("PHASE sample pre now=" + now);
            sample(mc, "pre");
        }
        if (sampleImgDue != 0L && now >= sampleImgDue) {
            sampleImgDue = 0L;
            log("PHASE sample clearimg now=" + now + " imgCalls=" + clearImageCalls);
            sample(mc, "clearimg");
        }
        if (sampleRpDue != 0L && now >= sampleRpDue) {
            sampleRpDue = 0L;
            log("PHASE sample clearrp now=" + now + " rpCalls=" + clearRpCalls);
            sample(mc, "clearrp");
        }
        if (sampleOffDue != 0L && now >= sampleOffDue) {
            sampleOffDue = 0L;
            log("PHASE sample off now=" + now);
            sample(mc, "off");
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
