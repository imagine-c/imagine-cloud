<script lang="ts" setup>
import { computed } from 'vue';

import { isTenantEnable, useAntdDesignTokens } from '@vben/hooks';
import { preferences, usePreferences } from '@vben/preferences';
import { useAccessStore, useUserStore } from '@vben/stores';

import { App, ConfigProvider, theme } from 'ant-design-vue';

import SupportChat from '#/components/support-chat/support-chat.vue';
import { antdLocale } from '#/locales';

defineOptions({ name: 'App' });

const { isDark } = usePreferences();
const { tokens } = useAntdDesignTokens();
const accessStore = useAccessStore();
const userStore = useUserStore();
const tenantEnabled = isTenantEnable();

// 切换用户或租户后重新创建客服会话，避免保留之前的问答数据。
const supportSession = computed(() => {
  const userId = userStore.userInfo?.id;
  if (
    !accessStore.accessToken ||
    userId == null ||
    accessStore.isLockScreen ||
    accessStore.loginExpired
  ) {
    return;
  }
  return tenantEnabled
    ? [userId, accessStore.tenantId, accessStore.visitTenantId].join(':')
    : String(userId);
});

const tokenTheme = computed(() => {
  const algorithm = isDark.value
    ? [theme.darkAlgorithm]
    : [theme.defaultAlgorithm];

  // antd 紧凑模式算法
  if (preferences.app.compact) {
    algorithm.push(theme.compactAlgorithm);
  }

  return {
    algorithm,
    token: tokens,
  };
});
</script>

<template>
  <ConfigProvider :locale="antdLocale" :theme="tokenTheme">
    <App>
      <RouterView />
      <SupportChat v-if="supportSession" :key="supportSession" />
    </App>
  </ConfigProvider>
</template>
