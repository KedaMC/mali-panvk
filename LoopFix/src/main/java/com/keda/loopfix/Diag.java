package com.keda.loopfix;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class Diag {
    private static Object logger;
    private static Method info;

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
}
