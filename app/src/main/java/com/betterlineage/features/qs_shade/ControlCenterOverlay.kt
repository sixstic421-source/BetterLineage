package com.betterlineage.features.qs_shade

import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers

@SuppressLint("ClickableViewAccessibility", "MissingPermission")
object ControlCenterOverlay {

    private var rootOverlay: FrameLayout? = null
    private var contentContainer: LinearLayout? = null
    private var isTorchOn = false

    fun show(context: Context) {
        if (rootOverlay != null) return

        try {
            val appCtx = context.applicationContext
            val wm = appCtx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            val colors = MonetPalette.resolve(appCtx)
            val d = appCtx.resources.displayMetrics.density
            fun dp(v: Float) = (v * d).toInt()

            val backdrop = FrameLayout(appCtx).apply {
                setBackgroundColor(colors.backdrop)
                alpha = 0f
                setOnClickListener { dismiss(appCtx) }
            }

            var startY = 0f
            backdrop.setOnTouchListener { _, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> startY = event.y
                    MotionEvent.ACTION_UP -> {
                        if (startY - event.y > dp(55f)) {
                            dismiss(appCtx)
                            return@setOnTouchListener true
                        }
                    }
                }
                false
            }

            val card = LinearLayout(appCtx).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(20f), dp(46f), dp(20f), dp(24f))
                translationY = -dp(45f).toFloat()
                scaleX = 0.94f
                scaleY = 0.94f
                alpha = 0f
                setOnClickListener { }
            }

            val gap = dp(14f)
            val cardRadius = 28f * d

            // Р СЏРґ 1: РЎРІСЏР·РЅРѕСЃС‚СЊ 2x2 + РњРµРґРёР°РїР»РµРµСЂ 2x2
            val topRow = LinearLayout(appCtx).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    dp(162f)
                ).apply { bottomMargin = gap }
            }

            val connBox = LinearLayout(appCtx).apply {
                orientation = LinearLayout.VERTICAL
                background = roundedRect(colors.container, cardRadius)
                setPadding(dp(12f), dp(12f), dp(12f), dp(12f))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply {
                    marginEnd = gap / 2
                }
            }

            val wifiMgr = appCtx.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            val btMgr = appCtx.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            var isAirplane = Settings.Global.getInt(appCtx.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1
            var isWifi = wifiMgr?.isWifiEnabled == true
            var isBt = btMgr?.adapter?.isEnabled == true
            var isMobileData = isMobileDataEnabled(appCtx)

            val connRow1 = LinearLayout(appCtx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
            }

            lateinit var airplaneBtn: FrameLayout
            airplaneBtn = createCircleToggle(appCtx, IconType.AIRPLANE, isAirplane, colors, {
                isAirplane = !isAirplane
                toggleAirplaneMode(appCtx, isAirplane)
                updateCircleToggleState(airplaneBtn, isAirplane, colors)
            }, {
                openSettings(appCtx, Settings.ACTION_AIRPLANE_MODE_SETTINGS)
            })

            lateinit var dataBtn: FrameLayout
            dataBtn = createCircleToggle(appCtx, IconType.CELLULAR, isMobileData && !isAirplane, colors, {
                isMobileData = !isMobileData
                setMobileDataEnabled(appCtx, isMobileData)
                updateCircleToggleState(dataBtn, isMobileData, colors)
            }, {
                openSettings(appCtx, Settings.ACTION_DATA_ROAMING_SETTINGS)
            })

            connRow1.addView(airplaneBtn)
            connRow1.addView(spaceView(appCtx, dp(12f)))
            connRow1.addView(dataBtn)

            val connRow2 = LinearLayout(appCtx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
            }

            lateinit var wifiBtn: FrameLayout
            wifiBtn = createCircleToggle(appCtx, IconType.WIFI, isWifi, colors, {
                isWifi = !isWifi
                @Suppress("DEPRECATION")
                wifiMgr?.setWifiEnabled(isWifi)
                updateCircleToggleState(wifiBtn, isWifi, colors)
            }, {
                openSettings(appCtx, Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
            })

            lateinit var btBtn: FrameLayout
            btBtn = createCircleToggle(appCtx, IconType.BLUETOOTH, isBt, colors, {
                isBt = !isBt
                @Suppress("DEPRECATION")
                if (isBt) btMgr?.adapter?.enable() else btMgr?.adapter?.disable()
                updateCircleToggleState(btBtn, isBt, colors)
            }, {
                openSettings(appCtx, Settings.ACTION_BLUETOOTH_SETTINGS)
            })

            connRow2.addView(wifiBtn)
            connRow2.addView(spaceView(appCtx, dp(12f)))
            connRow2.addView(btBtn)

            connBox.addView(connRow1)
            connBox.addView(connRow2)

            val mediaBox = buildMediaWidget(appCtx, colors, cardRadius, gap / 2, dp(14f))

            topRow.addView(connBox)
            topRow.addView(mediaBox)
            card.addView(topRow)

            // Р СЏРґ 2: РџРѕРІРѕСЂРѕС‚/РўСЂР°РЅСЃР»СЏС†РёСЏ/Р¤РѕРєСѓСЃ + 2 РІРµСЂС‚РёРєР°Р»СЊРЅС‹С… СЃР»Р°Р№РґРµСЂР°
            val midRow = LinearLayout(appCtx).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    dp(162f)
                ).apply { bottomMargin = gap }
            }

            val midLeftCol = LinearLayout(appCtx).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply {
                    marginEnd = gap / 2
                }
            }

            val smallTilesRow = LinearLayout(appCtx).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply {
                    bottomMargin = gap / 2
                }
            }

            var autoRotate = Settings.System.getInt(appCtx.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) == 1
            lateinit var rotateTile: FrameLayout
            rotateTile = createSquareTile(appCtx, IconType.ROTATE, autoRotate, colors, cardRadius) {
                autoRotate = !autoRotate
                try {
                    Settings.System.putInt(appCtx.contentResolver, Settings.System.ACCELEROMETER_ROTATION, if (autoRotate) 1 else 0)
                    updateSquareTileState(rotateTile, autoRotate, colors)
                } catch (_: Throwable) {
                    openSettings(appCtx, Settings.ACTION_DISPLAY_SETTINGS)
                }
            }.apply {
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply {
                    marginEnd = gap / 2
                }
            }

            val castTile = createSquareTile(appCtx, IconType.CAST, false, colors, cardRadius) {
                openSettings(appCtx, Settings.ACTION_CAST_SETTINGS)
            }.apply {
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply {
                    marginStart = gap / 2
                }
            }

            smallTilesRow.addView(rotateTile)
            smallTilesRow.addView(castTile)

            val dndOn = Settings.Global.getInt(appCtx.contentResolver, "zen_mode", 0) != 0
            val focusTile = LinearLayout(appCtx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = roundedRect(if (dndOn) colors.activeTile else colors.container, cardRadius)
                setPadding(dp(16f), 0, dp(14f), 0)
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply {
                    topMargin = gap / 2
                }
                setOnClickListener {
                    openSettings(appCtx, "android.settings.ZEN_MODE_SETTINGS")
                }
            }

            val focusCircle = FrameLayout(appCtx).apply {
                val cSize = dp(34f)
                layoutParams = LinearLayout.LayoutParams(cSize, cSize).apply { marginEnd = dp(10f) }
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(if (dndOn) colors.onActiveTile else colors.inactiveCircle)
                }
                addView(ImageView(appCtx).apply {
                    setImageDrawable(drawVectorIcon(appCtx, IconType.MOON, if (dndOn) colors.activeTile else colors.onContainer))
                    val p = dp(8f)
                    setPadding(p, p, p, p)
                })
            }

            val focusLabel = TextView(appCtx).apply {
                text = "Р¤РѕРєСѓСЃ"
                setTextColor(if (dndOn) colors.onActiveTile else colors.onContainer)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            }
            focusTile.addView(focusCircle)
            focusTile.addView(focusLabel)

            midLeftCol.addView(smallTilesRow)
            midLeftCol.addView(focusTile)

            val slidersRow = LinearLayout(appCtx).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply {
                    marginStart = gap / 2
                }
            }

            val curBright = Settings.System.getInt(appCtx.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128) / 255f
            slidersRow.addView(createVerticalSlider(
                appCtx,
                IconType.SUN,
                curBright,
                colors,
                cardRadius
            ) { progress ->
                try {
                    val value = (progress * 255).toInt().coerceIn(5, 255)
                    Settings.System.putInt(appCtx.contentResolver, Settings.System.SCREEN_BRIGHTNESS, value)
                } catch (_: Throwable) {
                }
            }.apply {
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply {
                    marginEnd = gap / 2
                }
            })

            val audioMgr = appCtx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val maxVol = audioMgr.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val curVol = audioMgr.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol
            slidersRow.addView(createVerticalSlider(
                appCtx,
                IconType.VOLUME,
                curVol,
                colors,
                cardRadius
            ) { progress ->
                val target = (progress * maxVol).toInt().coerceIn(0, maxVol)
                audioMgr.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
            }.apply {
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply {
                    marginStart = gap / 2
                }
            })

            midRow.addView(midLeftCol)
            midRow.addView(slidersRow)
            card.addView(midRow)

            // Р СЏРґ 3: 4 РЅРёР¶РЅРёРµ РїР»РёС‚РєРё (Р¤РѕРЅР°СЂРёРє, РўР°Р№РјРµСЂ, РљР°Р»СЊРєСѓР»СЏС‚РѕСЂ, РљР°РјРµСЂР°)
            val bottomRow = LinearLayout(appCtx).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    dp(74f)
                )
            }

            lateinit var torchTile: FrameLayout
            torchTile = createSquareTile(appCtx, IconType.TORCH, isTorchOn, colors, cardRadius) {
                toggleTorch(appCtx)
                updateSquareTileState(torchTile, isTorchOn, colors)
            }.apply {
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply { marginEnd = gap / 2 }
            }

            val timerTile = createSquareTile(appCtx, IconType.TIMER, false, colors, cardRadius) {
                launchIntent(appCtx, Intent(AlarmClock.ACTION_SET_TIMER))
            }.apply {
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply {
                    marginStart = gap / 2
                    marginEnd = gap / 2
                }
            }

            val calcTile = createSquareTile(appCtx, IconType.CALCULATOR, false, colors, cardRadius) {
                val calcIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALCULATOR)
                launchIntent(appCtx, calcIntent)
            }.apply {
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply {
                    marginStart = gap / 2
                    marginEnd = gap / 2
                }
            }

            val cameraTile = createSquareTile(appCtx, IconType.CAMERA, false, colors, cardRadius) {
                launchIntent(appCtx, Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
            }.apply {
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply { marginStart = gap / 2 }
            }

            bottomRow.addView(torchTile)
            bottomRow.addView(timerTile)
            bottomRow.addView(calcTile)
            bottomRow.addView(cameraTile)

            card.addView(bottomRow)
            backdrop.addView(card)

            val lp = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_SYSTEM_ERROR,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP
            }

            wm.addView(backdrop, lp)
            rootOverlay = backdrop
            contentContainer = card

            backdrop.animate().alpha(1f).setDuration(220).start()
            card.animate()
                .translationY(0f)
                .scaleX(1f)
                .scaleY(1f)
                .alpha(1f)
                .setDuration(310)
                .setInterpolator(OvershootInterpolator(0.8f))
                .start()

        } catch (t: Throwable) {
            XposedBridge.log("BetterLineage [ControlCenter] show error: ${t.stackTraceToString()}")
        }
    }

    private fun buildMediaWidget(
        context: Context,
        colors: MonetColors,
        radius: Float,
        startMargin: Int,
        pad: Int
    ): FrameLayout {
        val d = context.resources.displayMetrics.density
        fun dp(v: Float) = (v * d).toInt()

        val controller = getActiveMediaController(context)
        val metadata = controller?.metadata
        val state = controller?.playbackState?.state
        var isPlaying = state == PlaybackState.STATE_PLAYING

        val titleStr = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: if (isPlaying) "Р’РѕСЃРїСЂРѕРёР·РІРѕРґРёС‚СЃСЏ" else "РњРµРґРёР°"
        val artistStr = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: if (controller != null) "" else "РќР°Р¶РјРёС‚Рµ Play"
        val albumArt = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)

        val wrapper = FrameLayout(context).apply {
            background = roundedRect(colors.container, radius)
            clipToOutline = true
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply {
                marginStart = startMargin
            }
        }

        if (albumArt != null) {
            val artBg = ImageView(context).apply {
                setImageBitmap(albumArt)
                scaleType = ImageView.ScaleType.CENTER_CROP
                alpha = 0.28f
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }
            wrapper.addView(artBg)
        }

        val inner = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL or Gravity.CENTER_VERTICAL
            setPadding(pad, pad, pad, pad)
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        val titleView = TextView(context).apply {
            text = titleStr
            setTextColor(colors.onContainer)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        val artistView = TextView(context).apply {
            text = artistStr
            setTextColor(colors.onContainerVariant)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            gravity = Gravity.CENTER
            visibility = if (artistStr.isEmpty()) View.GONE else View.VISIBLE
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(2f)
                bottomMargin = dp(16f)
            }
        }

        val controlsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            if (artistStr.isEmpty()) {
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(16f) }
            }
        }

        val audioMgr = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

        val prevBtn = ImageView(context).apply {
            setImageDrawable(drawVectorIcon(context, IconType.PREV, colors.onContainer))
            layoutParams = LinearLayout.LayoutParams(dp(26f), dp(26f))
            setOnClickListener {
                if (controller != null) controller.transportControls.skipToPrevious()
                else sendMediaKey(audioMgr, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
            }
        }

        lateinit var playBtn: ImageView
        playBtn = ImageView(context).apply {
            setImageDrawable(drawVectorIcon(context, if (isPlaying) IconType.PAUSE else IconType.PLAY, colors.onContainer))
            layoutParams = LinearLayout.LayoutParams(dp(32f), dp(32f))
            setOnClickListener {
                if (controller != null) {
                    if (isPlaying) controller.transportControls.pause()
                    else controller.transportControls.play()
                } else {
                    sendMediaKey(audioMgr, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                }
                isPlaying = !isPlaying
                playBtn.setImageDrawable(drawVectorIcon(context, if (isPlaying) IconType.PAUSE else IconType.PLAY, colors.onContainer))
            }
        }

        val nextBtn = ImageView(context).apply {
            setImageDrawable(drawVectorIcon(context, IconType.NEXT, colors.onContainer))
            layoutParams = LinearLayout.LayoutParams(dp(26f), dp(26f))
            setOnClickListener {
                if (controller != null) controller.transportControls.skipToNext()
                else sendMediaKey(audioMgr, KeyEvent.KEYCODE_MEDIA_NEXT)
            }
        }

        controlsRow.addView(prevBtn)
        controlsRow.addView(spaceView(context, dp(14f)))
        controlsRow.addView(playBtn)
        controlsRow.addView(spaceView(context, dp(14f)))
        controlsRow.addView(nextBtn)

        inner.addView(titleView)
        inner.addView(artistView)
        inner.addView(controlsRow)
        wrapper.addView(inner)

        wrapper.setOnClickListener {
            val sessionIntent = controller?.sessionActivity
            if (sessionIntent != null) {
                try {
                    sessionIntent.send()
                    dismiss(context)
                } catch (_: Throwable) {
                }
            }
        }

        return wrapper
    }

    private fun getActiveMediaController(context: Context): MediaController? {
        return try {
            val msm = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
            val controllers = msm.getActiveSessions(null as ComponentName?)
            controllers.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
                ?: controllers.firstOrNull()
        } catch (_: Throwable) {
            null
        }
    }

    fun dismiss(context: Context) {
        val overlay = rootOverlay ?: return
        val card = contentContainer
        rootOverlay = null
        contentContainer = null

        card?.animate()
            ?.translationY(-60f)
            ?.scaleX(0.95f)
            ?.scaleY(0.95f)
            ?.alpha(0f)
            ?.setDuration(180)
            ?.setInterpolator(DecelerateInterpolator())
            ?.start()

        overlay.animate()
            .alpha(0f)
            .setDuration(180)
            .withEndAction {
                try {
                    val wm = context.applicationContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
                    wm.removeViewImmediate(overlay)
                } catch (_: Throwable) {
                }
            }
            .start()
    }

    private fun createCircleToggle(
        context: Context,
        iconType: IconType,
        active: Boolean,
        colors: MonetColors,
        onClick: () -> Unit,
        onLongClick: () -> Unit
    ): FrameLayout {
        val size = (54 * context.resources.displayMetrics.density).toInt()
        val p = (15 * context.resources.displayMetrics.density).toInt()
        return FrameLayout(context).apply {
            tag = iconType
            layoutParams = LinearLayout.LayoutParams(size, size)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(if (active) colors.activeTile else colors.inactiveCircle)
            }
            val iv = ImageView(context).apply {
                setImageDrawable(drawVectorIcon(context, iconType, if (active) colors.onActiveTile else colors.onContainer))
                setPadding(p, p, p, p)
            }
            addView(iv)
            setOnClickListener { onClick() }
            setOnLongClickListener {
                onLongClick()
                true
            }
        }
    }

    private fun updateCircleToggleState(btn: FrameLayout, active: Boolean, colors: MonetColors) {
        val iconType = btn.tag as? IconType ?: return
        (btn.background as? GradientDrawable)?.setColor(if (active) colors.activeTile else colors.inactiveCircle)
        val iv = btn.getChildAt(0) as? ImageView
        iv?.setImageDrawable(drawVectorIcon(btn.context, iconType, if (active) colors.onActiveTile else colors.onContainer))
    }

    private fun createSquareTile(
        context: Context,
        iconType: IconType,
        active: Boolean,
        colors: MonetColors,
        radius: Float,
        onClick: () -> Unit
    ): FrameLayout {
        return FrameLayout(context).apply {
            tag = iconType
            background = roundedRect(if (active) colors.activeTile else colors.container, radius)
            val iv = ImageView(context).apply {
                setImageDrawable(drawVectorIcon(context, iconType, if (active) colors.onActiveTile else colors.onContainer))
                layoutParams = FrameLayout.LayoutParams(
                    (26 * context.resources.displayMetrics.density).toInt(),
                    (26 * context.resources.displayMetrics.density).toInt(),
                    Gravity.CENTER
                )
            }
            addView(iv)
            setOnClickListener { onClick() }
        }
    }

    private fun updateSquareTileState(tile: FrameLayout, active: Boolean, colors: MonetColors) {
        val iconType = tile.tag as? IconType ?: return
        (tile.background as? GradientDrawable)?.setColor(if (active) colors.activeTile else colors.container)
        val iv = tile.getChildAt(0) as? ImageView
        iv?.setImageDrawable(drawVectorIcon(tile.context, iconType, if (active) colors.onActiveTile else colors.onContainer))
    }

    private fun createVerticalSlider(
        context: Context,
        iconType: IconType,
        initialProgress: Float,
        colors: MonetColors,
        radius: Float,
        onProgressChanged: (Float) -> Unit
    ): FrameLayout {
        var progress = initialProgress.coerceIn(0f, 1f)
        val container = FrameLayout(context).apply {
            background = roundedRect(colors.sliderTrack, radius)
            clipToOutline = true
        }

        val fillView = View(context).apply {
            setBackgroundColor(colors.sliderFill)
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                Gravity.BOTTOM
            )
        }

        val iconView = ImageView(context).apply {
            setImageDrawable(drawVectorIcon(context, iconType, if (progress > 0.28f) colors.onSliderFill else colors.onContainer))
            layoutParams = FrameLayout.LayoutParams(
                (24 * context.resources.displayMetrics.density).toInt(),
                (24 * context.resources.displayMetrics.density).toInt(),
                Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            ).apply {
                bottomMargin = (18 * context.resources.displayMetrics.density).toInt()
            }
        }

        container.addView(fillView)
        container.addView(iconView)

        container.post {
            val lp = fillView.layoutParams as FrameLayout.LayoutParams
            lp.height = (container.height * progress).toInt()
            fillView.layoutParams = lp
        }

        container.setOnTouchListener { v, event ->
            if (event.action == MotionEvent.ACTION_DOWN || event.action == MotionEvent.ACTION_MOVE) {
                val h = v.height.coerceAtLeast(1)
                progress = (1f - (event.y / h)).coerceIn(0f, 1f)
                val lp = fillView.layoutParams as FrameLayout.LayoutParams
                lp.height = (h * progress).toInt()
                fillView.layoutParams = lp
                iconView.setImageDrawable(drawVectorIcon(context, iconType, if (progress > 0.28f) colors.onSliderFill else colors.onContainer))
                onProgressChanged(progress)
                true
            } else {
                false
            }
        }

        return container
    }

    private fun isMobileDataEnabled(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val net = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(net) ?: return false
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
        } catch (_: Throwable) {
            false
        }
    }

    private fun setMobileDataEnabled(context: Context, enabled: Boolean) {
        try {
            val tm = context.getSystemService(Context.TELEPHONY_SERVICE)
            XposedHelpers.callMethod(tm, "setDataEnabled", enabled)
        } catch (_: Throwable) {
            openSettings(context, Settings.ACTION_DATA_ROAMING_SETTINGS)
        }
    }

    private fun toggleAirplaneMode(context: Context, enabled: Boolean) {
        try {
            Settings.Global.putInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, if (enabled) 1 else 0)
            val intent = Intent(Intent.ACTION_AIRPLANE_MODE_CHANGED).apply {
                putExtra("state", enabled)
            }
            context.sendBroadcast(intent)
        } catch (_: Throwable) {
            openSettings(context, Settings.ACTION_AIRPLANE_MODE_SETTINGS)
        }
    }

    private fun toggleTorch(context: Context) {
        try {
            val camMgr = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = camMgr.cameraIdList.firstOrNull { id ->
                camMgr.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return
            isTorchOn = !isTorchOn
            camMgr.setTorchMode(cameraId, isTorchOn)
        } catch (_: Throwable) {
        }
    }

    private fun sendMediaKey(audioMgr: AudioManager, keyCode: Int) {
        audioMgr.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        audioMgr.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
    }

    private fun openSettings(context: Context, action: String) {
        launchIntent(context, Intent(action))
    }

    private fun launchIntent(context: Context, intent: Intent) {
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Throwable) {
        } finally {
            dismiss(context)
        }
    }

    private fun roundedRect(color: Int, radius: Float) = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = radius
        setColor(color)
    }

    private fun spaceView(context: Context, widthPx: Int) = View(context).apply {
        layoutParams = LinearLayout.LayoutParams(widthPx, 1)
    }

    private enum class IconType {
        AIRPLANE, CELLULAR, WIFI, BLUETOOTH,
        PREV, PLAY, PAUSE, NEXT,
        ROTATE, CAST, MOON,
        SUN, VOLUME,
        TORCH, TIMER, CALCULATOR, CAMERA
    }

    private fun drawVectorIcon(context: Context, type: IconType, color: Int): Drawable {
        val size = (28 * context.resources.displayMetrics.density).toInt().coerceAtLeast(24)
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = size * 0.085f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.FILL
        }

        val w = size.toFloat()
        val h = size.toFloat()
        val cx = w / 2f
        val cy = h / 2f

        when (type) {
            IconType.AIRPLANE -> {
                val p = Path().apply {
                    moveTo(cx, h * 0.14f)
                    lineTo(cx, h * 0.86f)
                    moveTo(w * 0.16f, h * 0.52f)
                    lineTo(cx, h * 0.36f)
                    lineTo(w * 0.84f, h * 0.52f)
                    moveTo(w * 0.34f, h * 0.80f)
                    lineTo(cx, h * 0.72f)
                    lineTo(w * 0.66f, h * 0.80f)
                }
                canvas.drawPath(p, paint)
            }
            IconType.CELLULAR -> {
                val barW = w * 0.11f
                val gap = w * 0.08f
                val startX = w * 0.18f
                for (i in 0..3) {
                    val left = startX + i * (barW + gap)
                    val top = h * (0.68f - i * 0.16f)
                    canvas.drawRoundRect(left, top, left + barW, h * 0.82f, barW / 2f, barW / 2f, fillPaint)
                }
            }
            IconType.WIFI -> {
                canvas.drawCircle(cx, h * 0.76f, w * 0.07f, fillPaint)
                canvas.drawArc(w * 0.30f, h * 0.54f, w * 0.70f, h * 0.94f, 225f, 90f, false, paint)
                canvas.drawArc(w * 0.15f, h * 0.36f, w * 0.85f, h * 1.06f, 225f, 90f, false, paint)
            }
            IconType.BLUETOOTH -> {
                val p = Path().apply {
                    moveTo(w * 0.34f, h * 0.32f)
                    lineTo(w * 0.68f, h * 0.66f)
                    lineTo(cx, h * 0.84f)
                    lineTo(cx, h * 0.16f)
                    lineTo(w * 0.68f, h * 0.34f)
                    lineTo(w * 0.34f, h * 0.68f)
                }
                canvas.drawPath(p, paint)
            }
            IconType.PLAY -> {
                val p = Path().apply {
                    moveTo(w * 0.32f, h * 0.22f)
                    lineTo(w * 0.78f, cy)
                    lineTo(w * 0.32f, h * 0.78f)
                    close()
                }
                canvas.drawPath(p, fillPaint)
            }
            IconType.PAUSE -> {
                canvas.drawRoundRect(w * 0.28f, h * 0.24f, w * 0.43f, h * 0.76f, 4f, 4f, fillPaint)
                canvas.drawRoundRect(w * 0.57f, h * 0.24f, w * 0.72f, h * 0.76f, 4f, 4f, fillPaint)
            }
            IconType.PREV -> {
                canvas.drawRoundRect(w * 0.22f, h * 0.26f, w * 0.31f, h * 0.74f, 3f, 3f, fillPaint)
                val p = Path().apply {
                    moveTo(w * 0.76f, h * 0.26f)
                    lineTo(w * 0.36f, cy)
                    lineTo(w * 0.76f, h * 0.74f)
                    close()
                }
                canvas.drawPath(p, fillPaint)
            }
            IconType.NEXT -> {
                canvas.drawRoundRect(w * 0.69f, h * 0.26f, w * 0.78f, h * 0.74f, 3f, 3f, fillPaint)
                val p = Path().apply {
                    moveTo(w * 0.24f, h * 0.26f)
                    lineTo(w * 0.64f, cy)
                    lineTo(w * 0.24f, h * 0.74f)
                    close()
                }
                canvas.drawPath(p, fillPaint)
            }
            IconType.ROTATE -> {
                canvas.drawArc(w * 0.22f, h * 0.22f, w * 0.78f, h * 0.78f, -60f, 290f, false, paint)
                val p = Path().apply {
                    moveTo(w * 0.62f, h * 0.14f)
                    lineTo(w * 0.76f, h * 0.26f)
                    lineTo(w * 0.58f, h * 0.32f)
                }
                canvas.drawPath(p, paint)
            }
            IconType.CAST -> {
                canvas.drawRoundRect(w * 0.18f, h * 0.24f, w * 0.82f, h * 0.74f, 6f, 6f, paint)
                canvas.drawCircle(w * 0.26f, h * 0.66f, w * 0.04f, fillPaint)
                canvas.drawArc(w * 0.12f, h * 0.52f, w * 0.40f, h * 0.80f, -90f, 90f, false, paint)
            }
            IconType.MOON -> {
                val p = Path().apply {
                    moveTo(w * 0.56f, h * 0.20f)
                    cubicTo(w * 0.32f, h * 0.24f, w * 0.22f, h * 0.50f, w * 0.36f, h * 0.70f)
                    cubicTo(w * 0.48f, h * 0.86f, w * 0.72f, h * 0.82f, w * 0.80f, h * 0.66f)
                    cubicTo(w * 0.62f, h * 0.70f, w * 0.46f, h * 0.54f, w * 0.56f, h * 0.20f)
                    close()
                }
                canvas.drawPath(p, fillPaint)
            }
            IconType.SUN -> {
                canvas.drawCircle(cx, cy, w * 0.18f, fillPaint)
                for (i in 0 until 8) {
                    val angle = Math.toRadians(i * 45.0)
                    val x1 = cx + (Math.cos(angle) * w * 0.27f).toFloat()
                    val y1 = cy + (Math.sin(angle) * h * 0.27f).toFloat()
                    val x2 = cx + (Math.cos(angle) * w * 0.38f).toFloat()
                    val y2 = cy + (Math.sin(angle) * h * 0.38f).toFloat()
                    canvas.drawLine(x1, y1, x2, y2, paint)
                }
            }
            IconType.VOLUME -> {
                val p = Path().apply {
                    moveTo(w * 0.22f, h * 0.40f)
                    lineTo(w * 0.36f, h * 0.40f)
                    lineTo(w * 0.54f, h * 0.24f)
                    lineTo(w * 0.54f, h * 0.76f)
                    lineTo(w * 0.36f, h * 0.60f)
                    lineTo(w * 0.22f, h * 0.60f)
                    close()
                }
                canvas.drawPath(p, fillPaint)
                canvas.drawArc(w * 0.56f, h * 0.36f, w * 0.74f, h * 0.64f, -45f, 90f, false, paint)
            }
            IconType.TORCH -> {
                canvas.drawRoundRect(w * 0.36f, h * 0.18f, w * 0.64f, h * 0.34f, 4f, 4f, fillPaint)
                val p = Path().apply {
                    moveTo(w * 0.38f, h * 0.36f)
                    lineTo(w * 0.62f, h * 0.36f)
                    lineTo(w * 0.56f, h * 0.52f)
                    lineTo(w * 0.56f, h * 0.82f)
                    lineTo(w * 0.44f, h * 0.82f)
                    lineTo(w * 0.44f, h * 0.52f)
                    close()
                }
                canvas.drawPath(p, fillPaint)
            }
            IconType.TIMER -> {
                canvas.drawCircle(cx, cy + h * 0.04f, w * 0.30f, paint)
                canvas.drawLine(w * 0.42f, h * 0.16f, w * 0.58f, h * 0.16f, paint)
                canvas.drawLine(cx, cy + h * 0.04f, cx, h * 0.36f, paint)
                canvas.drawLine(cx, cy + h * 0.04f, w * 0.62f, cy + h * 0.04f, paint)
            }
            IconType.CALCULATOR -> {
                canvas.drawRoundRect(w * 0.24f, h * 0.16f, w * 0.76f, h * 0.84f, 8f, 8f, paint)
                canvas.drawLine(w * 0.34f, h * 0.32f, w * 0.66f, h * 0.32f, paint)
                canvas.drawCircle(w * 0.38f, h * 0.50f, w * 0.04f, fillPaint)
                canvas.drawCircle(w * 0.62f, h * 0.50f, w * 0.04f, fillPaint)
                canvas.drawCircle(w * 0.38f, h * 0.68f, w * 0.04f, fillPaint)
                canvas.drawCircle(w * 0.62f, h * 0.68f, w * 0.04f, fillPaint)
            }
            IconType.CAMERA -> {
                canvas.drawRoundRect(w * 0.18f, h * 0.30f, w * 0.82f, h * 0.76f, 8f, 8f, paint)
                canvas.drawCircle(cx, h * 0.53f, w * 0.13f, paint)
                canvas.drawLine(w * 0.38f, h * 0.22f, w * 0.62f, h * 0.22f, paint)
            }
        }
        return BitmapDrawable(context.resources, bmp)
    }
}
