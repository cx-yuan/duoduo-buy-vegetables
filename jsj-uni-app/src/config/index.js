const ENV = {
  development: {
    baseUrl: 'http://localhost:8881',
    // 图片等静态资源服务地址（由管理端 jsj-admin 提供 /profile/upload/** 静态资源，与移动端接口端口不同）
    resourceUrl: 'http://localhost:8080',
    wsUrl: 'ws://localhost:9001/ws',
    appVersion: '1.0.0-dev'
  },
  production: {
    baseUrl: 'https://api.yoursite.com',
    // 生产环境图片资源服务地址（需配置为实际对外可访问的管理端/资源域名；若与接口同网关可配置为同域名）
    resourceUrl: 'https://admin.yoursite.com',
    wsUrl: 'wss://api.yoursite.com/ws',
    appVersion: '1.0.0'
  }
}

const currentEnv = process.env.NODE_ENV || 'development'

export default ENV[currentEnv]

export function getCurrentConfig() {
  return ENV[currentEnv]
}
