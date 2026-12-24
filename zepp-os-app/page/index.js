import { BasePage } from '@zeppos/zml/base-page'
import { drawNavigationArrow } from '../utils/arrow-drawer'

const ACTIVE_POLL_MS = 1500
const IDLE_POLL_MS = 4000

Page(
  BasePage({
    state: {
      pollTimer: null,
      lastSeq: -1,
      isActive: false,
      widgets: {},
      canvasSize: 120
    },

    build() {
      const device = hmSetting.getDeviceInfo()
      const screenW = device.width || 192
      const screenH = device.height || 490
      const isRound = device.screenShape === 1

      // Safe insets so pill/round curved bezels never clip any element
      const topInset = Math.round(screenH * (isRound ? 0.13 : 0.1))
      const bottomInset = Math.round(screenH * (isRound ? 0.13 : 0.09))
      const sideInset = Math.round(screenW * (isRound ? 0.14 : 0.06))
      const contentW = screenW - sideInset * 2
      const safeH = screenH - topInset - bottomInset

      const headerH = Math.round(safeH * 0.11)
      const canvasSize = Math.round(Math.min(contentW * 0.82, safeH * 0.38))
      const distH = Math.round(safeH * 0.18)
      const metaH = Math.round(safeH * 0.12)
      const roadH = Math.round(safeH * 0.12)

      let y = topInset
      const headerY = y
      y += headerH + Math.round(safeH * 0.03)
      const canvasY = y
      y += canvasSize + Math.round(safeH * 0.04)
      const distY = y
      y += distH + Math.round(safeH * 0.01)
      const metaY = y
      y += metaH + Math.round(safeH * 0.01)
      const roadY = Math.min(y, screenH - bottomInset - roadH)

      this.state.canvasSize = canvasSize

      // Full-screen black background
      hmUI.createWidget(hmUI.widget.FILL_RECT, {
        x: 0,
        y: 0,
        w: screenW,
        h: screenH,
        color: 0x000000
      })

      this.state.widgets.action = hmUI.createWidget(hmUI.widget.TEXT, {
        x: sideInset,
        y: headerY,
        w: contentW,
        h: headerH,
        color: 0x22d3ee,
        text_size: Math.max(18, Math.round(headerH * 0.72)),
        align_h: hmUI.align.CENTER_H,
        align_v: hmUI.align.CENTER_V,
        text_style: hmUI.text_style.ELLIPSIS,
        text: 'NAVIGATOR'
      })

      this.state.widgets.canvas = hmUI.createWidget(hmUI.widget.CANVAS, {
        x: Math.round((screenW - canvasSize) / 2),
        y: canvasY,
        w: canvasSize,
        h: canvasSize
      })

      // Centered roundabout exit number overlay inside the ring
      this.state.widgets.exitBadge = hmUI.createWidget(hmUI.widget.TEXT, {
        x: Math.round((screenW - canvasSize) / 2),
        y: canvasY,
        w: canvasSize,
        h: canvasSize,
        color: 0xffffff,
        text_size: Math.max(20, Math.round(canvasSize * 0.24)),
        align_h: hmUI.align.CENTER_H,
        align_v: hmUI.align.CENTER_V,
        text: ''
      })

      this.state.widgets.distance = hmUI.createWidget(hmUI.widget.TEXT, {
        x: sideInset,
        y: distY,
        w: contentW,
        h: distH,
        color: 0xffffff,
        text_size: Math.max(26, Math.round(distH * 0.76)),
        align_h: hmUI.align.CENTER_H,
        align_v: hmUI.align.CENTER_V,
        text_style: hmUI.text_style.ELLIPSIS,
        text: 'Waiting...'
      })

      this.state.widgets.meta = hmUI.createWidget(hmUI.widget.TEXT, {
        x: sideInset,
        y: metaY,
        w: contentW,
        h: metaH,
        color: 0x94a3b8,
        text_size: Math.max(16, Math.round(metaH * 0.7)),
        align_h: hmUI.align.CENTER_H,
        align_v: hmUI.align.CENTER_V,
        text_style: hmUI.text_style.ELLIPSIS,
        text: 'Start Maps'
      })

      this.state.widgets.road = hmUI.createWidget(hmUI.widget.TEXT, {
        x: sideInset,
        y: roadY,
        w: contentW,
        h: roadH,
        color: 0xcbd5e1,
        text_size: Math.max(15, Math.round(roadH * 0.66)),
        align_h: hmUI.align.CENTER_H,
        align_v: hmUI.align.CENTER_V,
        text_style: hmUI.text_style.ELLIPSIS,
        text: ''
      })

      // Keep display awake while navigating (restored in onDestroy)
      if (hmSetting.setBrightScreen) {
        hmSetting.setBrightScreen(600)
      }

      this.schedulePoll(100)
    },

    schedulePoll(delayMs) {
      if (this.state.pollTimer) {
        timer.stopTimer(this.state.pollTimer)
        this.state.pollTimer = null
      }
      this.state.pollTimer = timer.createTimer(delayMs, 0, () => {
        this.fetchNavigation()
      })
    },

    fetchNavigation() {
      this.request({ method: 'GET_NAV' })
        .then((data) => {
          const active = Boolean(data && data.active)
          this.state.isActive = active
          this.renderData(data || { active: false })
          this.schedulePoll(active ? ACTIVE_POLL_MS : IDLE_POLL_MS)
        })
        .catch(() => {
          this.state.isActive = false
          this.schedulePoll(IDLE_POLL_MS)
        })
    },

    renderData(data) {
      const seq = typeof data.seq === 'number' ? data.seq : -1
      if (seq === this.state.lastSeq && this.state.lastSeq !== -1) {
        return
      }
      this.state.lastSeq = seq

      const w = this.state.widgets
      if (!data.active) {
        w.action.setProperty(hmUI.prop.TEXT, 'NAVIGATOR')
        w.distance.setProperty(hmUI.prop.TEXT, 'Waiting...')
        w.meta.setProperty(hmUI.prop.TEXT, 'Start Google Maps')
        w.road.setProperty(hmUI.prop.TEXT, '')
        w.exitBadge.setProperty(hmUI.prop.TEXT, '')
        w.canvas.clear({ x: 0, y: 0, w: this.state.canvasSize, h: this.state.canvasSize })
        return
      }

      w.action.setProperty(hmUI.prop.TEXT, data.action || 'NAV')
      w.distance.setProperty(hmUI.prop.TEXT, data.distance || '')
      drawNavigationArrow(w.canvas, this.state.canvasSize, data.direction, data.roundaboutDirection)

      const exitText =
        data.direction === 'ROUNDABOUT' && data.exitNumber != null
          ? String(data.exitNumber)
          : ''
      w.exitBadge.setProperty(hmUI.prop.TEXT, exitText)

      const primaryMeta =
        data.next ||
        (data.direction === 'ARRIVE_LEFT'
          ? 'END LEFT'
          : data.direction === 'ARRIVE_RIGHT'
            ? 'END RIGHT'
            : data.eta || '')
      w.meta.setProperty(hmUI.prop.TEXT, primaryMeta)
      w.road.setProperty(hmUI.prop.TEXT, data.road || '')

      if (data.alert && hmSensor && hmSensor.id && hmSensor.id.VIBRATE) {
        try {
          const vibrate = hmSensor.createSensor(hmSensor.id.VIBRATE)
          vibrate.stop()
          vibrate.scene = data.alertCount >= 3 ? 25 : 23
          vibrate.start()
        } catch (_) {}
      }
    },

    onDestroy() {
      if (this.state.pollTimer) {
        timer.stopTimer(this.state.pollTimer)
        this.state.pollTimer = null
      }
      if (hmSetting.setBrightScreenCancel) {
        hmSetting.setBrightScreenCancel()
      }
    }
  })
)
