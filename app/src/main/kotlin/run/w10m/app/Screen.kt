package run.w10m.app

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Handler
import android.os.HandlerThread
import android.util.Log
import android.view.MotionEvent
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import java.nio.ByteBuffer
import kotlin.math.roundToInt

/** Shows the kernel's screen and gives it the touches. */
class Screen(context: Context) : SurfaceView(context), SurfaceHolder.Callback {
    /** Whether the view is there to be drawn on. */
    var onSeen: (Boolean) -> Unit = {}
    var onTouch: (ms: Long, fingers: List<String>) -> Unit = { _, _ -> }

    private val thread = HandlerThread("screen").apply { start() }
    private val handler = Handler(thread.looper)
    /** The surface as `Native` knows it, 0 without one. Of `holder`. */
    private var window = 0L
    @Volatile private var frame: Frame? = null
    /** What has changed since it was drawn last; empty: nothing, and nobody is about to draw. Its own lock. */
    private val changed = Rect()
    private val stats = Stats()

    init {
        holder.setFixedSize(Session.WIDTH, Session.HEIGHT)
        holder.setFormat(PixelFormat.RGBX_8888)
        holder.addCallback(this)
        isFocusable = true
    }

    /** The frame is new, or this part of it has changed. From any thread; changes that come faster than the display are drawn once. */
    fun show(f: Frame, part: Rect? = null) {
        frame = f
        synchronized(changed) {
            val idle = changed.isEmpty
            if (part == null) changed.set(0, 0, f.width, f.height) else changed.union(part)
            if (idle && !changed.isEmpty) handler.post(::draw)
        }
    }

    /** Whether the picture is stretched over all of the parent. Windows has pictures for one shape only, so it cannot draw more instead. */
    var fill = false
        set(on) {
            if (field == on) return
            field = on
            requestLayout()
        }

    /** As large as the parent allows in the shape of the phone's screen, or in the parent's own with [fill]. */
    override fun onMeasure(widthSpec: Int, heightSpec: Int) {
        val (w, h) = MeasureSpec.getSize(widthSpec) to MeasureSpec.getSize(heightSpec)
        if (fill) return setMeasuredDimension(w, h)
        val scale = minOf(w.toFloat() / Session.WIDTH, h.toFloat() / Session.HEIGHT)
        setMeasuredDimension((Session.WIDTH * scale).roundToInt(), (Session.HEIGHT * scale).roundToInt())
    }

    private fun draw() {
        val part = synchronized(changed) { Rect(changed).also { changed.setEmpty() } }
        val f = frame ?: return
        synchronized(holder) {
            if (window == 0L) return
            // Pixel for pixel, by the CPU. The system enlarges it to the view. Not with the GPU: that of the silidroid VM
            // (Android 16) takes large pictures from some pages too early, which shifts them.
            val began = System.nanoTime()
            val copying = Native.draw(window, f.memory, f.stride, f.width, f.height, part.left, part.top, part.right, part.bottom)
            if (copying >= 0) stats.add(copying, System.nanoTime() - began)
        }
    }

    override fun surfaceCreated(h: SurfaceHolder) = synchronized(holder) { window = Native.open(h.surface) }

    override fun surfaceChanged(h: SurfaceHolder, format: Int, width: Int, height: Int) {
        onSeen(true)
        frame?.let(::show)
    }

    override fun surfaceDestroyed(h: SurfaceHolder) {
        synchronized(holder) {
            if (window != 0L) Native.close(window)
            window = 0L
        }
        onSeen(false)
    }

    /** Every finger that is down is named each time, with what has become of it; Windows takes ten. */
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        val f = frame ?: return true
        val changed = when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> 'd'
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> 'u'
            MotionEvent.ACTION_MOVE -> 'm'
            MotionEvent.ACTION_CANCEL -> 'c'
            else -> return true
        }
        onTouch(e.eventTime, (0 until minOf(e.pointerCount, 10)).map { i ->
            val state = if (changed == 'c' || i == e.actionIndex) changed else 'm'
            val x = (e.getX(i) * f.width / width).toInt().coerceIn(0, f.width - 1)
            val y = (e.getY(i) * f.height / height).toInt().coerceIn(0, f.height - 1)
            "${e.getPointerId(i)} $state $x $y"
        })
        return true
    }

    fun release() {
        thread.quitSafely()
    }
}

/** crates/w10m-screen */
internal object Native {
    init {
        System.loadLibrary("w10mscreen")
    }

    /** 0 if the surface is gone. */
    @JvmStatic external fun open(surface: Surface): Long

    @JvmStatic external fun close(window: Long)

    /** Shows a part of the picture. Gives the microseconds that copying took, or less than 0 if the window is not there. */
    @JvmStatic external fun draw(window: Long, picture: ByteBuffer, stride: Int, width: Int, height: Int, left: Int, top: Int, right: Int, bottom: Int): Int
}

/** What drawing costs, in the log every two seconds: `adb shell setprop log.tag.W10M.frames DEBUG`. */
private class Stats {
    private var since = System.nanoTime()
    private var copying = 0L // microseconds
    private var longest = 0
    private var all = 0L
    private var count = 0

    fun add(us: Int, ns: Long) {
        count++
        copying += us
        longest = maxOf(longest, us)
        all += ns
        val now = System.nanoTime()
        if (now - since < 2_000_000_000) return
        if (Log.isLoggable(TAG, Log.DEBUG)) {
            Log.d(TAG, "%.1f frames a second; copying %.2f ms each, %.2f at most; with waiting for a buffer %.2f".format(count * 1e9 / (now - since), copying / 1e3 / count, longest / 1e3, all / 1e6 / count))
        }
        since = now
        copying = 0
        longest = 0
        all = 0
        count = 0
    }

    private companion object {
        const val TAG = "W10M.frames"
    }
}
