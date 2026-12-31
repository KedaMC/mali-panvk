# LoopFix

Fabric client mod for **Minecraft 26.4.1 Fabric** that fixes the endless "Loading 100%" flicker on Android + PanVk Vulkan (Redmi 12 / Helio G88 / Mali-G52 MC2, JimVulkan R11).

## What it does

`LoadingOverlay.fadeOutAnim()` / `update()` stall at 100% even though the world has loaded and is rendering (~20 fps, audio active). Bytecode of `LoadingOverlay` shows dismissal uses `fadeOutStart` (set by `tick()` after `onFinish()`) and `Util.getMillis()`. LoopFix injects into `fadeOutAnim()F` and `update(DeltaTracker)V` to force an instant fade / `setOverlay(null)` once `fadeOutStart > -1` and `currentProgress >= 1.0` — without skipping `onFinish()` or touching the Vulkan driver.

## Install

Download `LoopFix.jar` from the Actions artifact **LoopFix**, then drop it into the version's `mods` folder (e.g. `.../versions/26.4.1 Fabric 0.20.1/mods/LoopFix.jar`).

## Build

GitHub Actions on branch `LoopFix` (`.github/workflows/build-loopfix.yml`) runs `bash LoopFix/build.sh` with JDK 25 and uploads `LoopFix.jar`. Compile-only stubs under `LoopFix/stubs/` are **not** included in the jar.
