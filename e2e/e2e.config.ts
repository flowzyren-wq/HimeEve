import type { E2EConfig } from 'e2e';
import { mobile } from '@e2e-dev/mobile';

export default {
  projectId: 'himeeve-android',
  tests: ['tests/**/*.e2e.ts'],
  workers: 1,
  retries: 0,
  timeout: 120000,
  launchTimeout: 60000,
  actionTimeout: 20000,
  assertionTimeout: 15000,
  trace: 'on',
  reporters: ['list', 'json'],
  targets: [
    {
      name: 'android',
      engine: mobile({
        platform: 'android',
        settle: 300,
        transition: 800,
      }),
      app: {
        bundleId: 'com.himeeve.app',
        ...(process.env.E2E_APK_PATH ? { appPath: process.env.E2E_APK_PATH } : {}),
      },
    },
  ],
} satisfies E2EConfig;
