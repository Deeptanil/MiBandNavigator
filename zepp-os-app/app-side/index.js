import { BaseSideService } from '@zeppos/zml/base-side'

const NAV_URL = 'http://127.0.0.1:47892/nav'

AppSideService(
  BaseSideService({
    onInit() {},

    async onRequest(req, res) {
      if (req.method !== 'GET_NAV') {
        res(null, { active: false, error: 'unknown_method' })
        return
      }

      try {
        const response = await fetch({
          url: NAV_URL,
          method: 'GET',
          headers: {
            Accept: 'application/json'
          }
        })
        const payload =
          typeof response.body === 'string'
            ? JSON.parse(response.body)
            : response.body
        res(null, payload || { active: false })
      } catch (err) {
        // Server is intentionally stopped on the phone when navigation is inactive
        res(null, { active: false, offline: true })
      }
    },

    onRun() {},
    onDestroy() {}
  })
)
