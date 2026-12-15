package com.huseyindev.framesafe.data.hardware

import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES20

/**
 * Queries the device GPU renderer and vendor strings in pure Kotlin using an
 * offscreen 1x1 EGL14 PBuffer context (no SurfaceView or NDK required).
 */
object EglGpuProbe {

    fun probe(): GpuInfo {
        var display: EGLDisplay = EGL14.EGL_NO_DISPLAY
        var initialized = false
        var surface: EGLSurface = EGL14.EGL_NO_SURFACE
        var context: EGLContext = EGL14.EGL_NO_CONTEXT

        return try {
            display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            if (display == EGL14.EGL_NO_DISPLAY) {
                return GpuInfo(renderer = "", vendor = "", probedSuccessfully = false)
            }

            val version = IntArray(2)
            if (!EGL14.eglInitialize(display, version, 0, version, 1)) {
                return GpuInfo(renderer = "", vendor = "", probedSuccessfully = false)
            }
            initialized = true

            val configAttribs = intArrayOf(
                EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_RED_SIZE, 8,
                EGL14.EGL_GREEN_SIZE, 8,
                EGL14.EGL_BLUE_SIZE, 8,
                EGL14.EGL_NONE
            )
            val configs = arrayOfNulls<EGLConfig>(1)
            val numConfigs = IntArray(1)
            if (!EGL14.eglChooseConfig(display, configAttribs, 0, configs, 0, 1, numConfigs, 0) ||
                numConfigs[0] == 0 ||
                configs[0] == null
            ) {
                return GpuInfo(renderer = "", vendor = "", probedSuccessfully = false)
            }
            val config = configs[0]!!

            val surfaceAttribs = intArrayOf(
                EGL14.EGL_WIDTH, 1,
                EGL14.EGL_HEIGHT, 1,
                EGL14.EGL_NONE
            )
            surface = EGL14.eglCreatePbufferSurface(display, config, surfaceAttribs, 0)
            if (surface == EGL14.EGL_NO_SURFACE) {
                return GpuInfo(renderer = "", vendor = "", probedSuccessfully = false)
            }

            val contextAttribs = intArrayOf(
                EGL14.EGL_CONTEXT_CLIENT_VERSION, 2,
                EGL14.EGL_NONE
            )
            context = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT, contextAttribs, 0)
            if (context == EGL14.EGL_NO_CONTEXT) {
                return GpuInfo(renderer = "", vendor = "", probedSuccessfully = false)
            }

            if (!EGL14.eglMakeCurrent(display, surface, surface, context)) {
                return GpuInfo(renderer = "", vendor = "", probedSuccessfully = false)
            }

            val renderer = GLES20.glGetString(GLES20.GL_RENDERER)?.trim().orEmpty()
            val vendor = GLES20.glGetString(GLES20.GL_VENDOR)?.trim().orEmpty()

            GpuInfo(
                renderer = renderer,
                vendor = vendor,
                probedSuccessfully = renderer.isNotEmpty()
            )
        } catch (_: Throwable) {
            GpuInfo(renderer = "", vendor = "", probedSuccessfully = false)
        } finally {
            if (display != EGL14.EGL_NO_DISPLAY && initialized) {
                EGL14.eglMakeCurrent(
                    display,
                    EGL14.EGL_NO_SURFACE,
                    EGL14.EGL_NO_SURFACE,
                    EGL14.EGL_NO_CONTEXT
                )
                if (surface != EGL14.EGL_NO_SURFACE) {
                    EGL14.eglDestroySurface(display, surface)
                }
                if (context != EGL14.EGL_NO_CONTEXT) {
                    EGL14.eglDestroyContext(display, context)
                }
                EGL14.eglTerminate(display)
            }
        }
    }
}
