package com.mojang.renderpearl.api.device;

public interface GpuSurface {
    class Configuration {
        public int width() { return 0; }
        public int height() { return 0; }
        public PresentMode presentMode() { return null; }
    }

    enum PresentMode { FIFO, MAILBOX, IMMEDIATE }
}
