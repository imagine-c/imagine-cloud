import type { HttpResponse } from '@vben/request';

import { isTenantEnable, useAppConfig } from '@vben/hooks';
import { EventStreamContentType, fetchEventSource } from '@vben/request';
import { useAccessStore } from '@vben/stores';

const { apiURL } = useAppConfig(import.meta.env, import.meta.env.PROD);
const tenantEnabled = isTenantEnable();
const supportErrorCodes = [1_040_025_000, 1_040_025_001, 1_040_025_002];
const interrupted = '客服连接中断，请重新发送。';

/** 一轮已完成的问答，仅保留用于后续澄清的回复摘要。 */
export interface SupportChatTurn {
  question: string;
  answer: string;
}

class SupportChatError extends Error {}

/** 仅将已知的客服业务提示展示给用户。 */
function businessError(result: HttpResponse<unknown> | null) {
  if (result?.code === 401) {
    return new SupportChatError('登录已过期，请刷新页面后重试。');
  }
  return new SupportChatError(
    result &&
      supportErrorCodes.includes(result.code) &&
      typeof result.msg === 'string'
      ? result.msg
      : '暂时无法回复，请稍后重试。',
  );
}

/** 使用 POST SSE 发送一次提问，按顺序回传回复增量。 */
export async function streamSupportChat(
  request: { history?: SupportChatTurn[]; question: string },
  controller: AbortController,
  onDelta: (text: string) => void,
) {
  const { accessToken, tenantId, visitTenantId } = useAccessStore();
  const headers: Record<string, string> = {
    Authorization: `Bearer ${accessToken}`,
    'Content-Type': 'application/json',
  };
  if (tenantEnabled && tenantId != null) {
    headers['tenant-id'] = String(tenantId);
  }
  if (tenantEnabled && visitTenantId != null) {
    headers['visit-tenant-id'] = String(visitTenantId);
  }

  let completed = false;
  await fetchEventSource(`${apiURL}/ai/support-chat/ask-stream`, {
    method: 'POST',
    headers,
    body: JSON.stringify(request),
    openWhenHidden: true,
    signal: controller.signal,
    async onopen(response) {
      const contentType = response.headers.get('content-type')?.toLowerCase();
      if (response.ok && contentType?.startsWith(EventStreamContentType)) {
        return;
      }
      // 建立 SSE 前的校验或权限错误仍是普通 JSON 响应。
      if (contentType?.includes('application/json')) {
        throw businessError(await response.json());
      }
      throw new Error(interrupted);
    },
    onmessage({ data, event }) {
      if (
        controller.signal.aborted ||
        !['delta', 'done', 'error'].includes(event)
      ) {
        return;
      }
      const result: HttpResponse<unknown> | null = JSON.parse(data);
      if (event === 'error' || result?.code !== 0) {
        throw businessError(result);
      }
      if (event === 'done') {
        completed = true;
        controller.abort();
        return;
      }
      if (typeof result.data !== 'string') {
        throw new Error(interrupted);
      }
      onDelta(result.data);
    },
    onerror(error) {
      // 终止库的默认重连，避免一次提问被重复提交。
      throw error instanceof SupportChatError ? error : new Error(interrupted);
    },
  });
  if (!completed && !controller.signal.aborted) {
    throw new Error(interrupted);
  }
  return completed;
}
