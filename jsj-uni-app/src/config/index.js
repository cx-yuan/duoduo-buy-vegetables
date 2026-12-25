const ENV = {
  development: {
    baseUrl: 'http://localhost:8081',
    wsUrl: 'ws://localhost:9001/ws',
    appVersion: '1.0.0-dev'
  },
  production: {
    baseUrl: 'https://api.yoursite.com',
    wsUrl: 'wss://api.yoursite.com/ws',
    appVersion: '1.0.0'
  }
}

const currentEnv = process.env.NODE_ENV || 'development'

export default ENV[currentEnv]

export function getCurrentConfig() {
  return ENV[currentEnv]
}
