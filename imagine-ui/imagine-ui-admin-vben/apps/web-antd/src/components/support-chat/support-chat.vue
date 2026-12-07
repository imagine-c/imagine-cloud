<script lang="ts" setup>
import type { SupportChatTurn } from '#/api/ai/support-chat';

import { computed, onBeforeUnmount, reactive, ref, shallowRef } from 'vue';

import { IconifyIcon } from '@vben/icons';

import { Button, Drawer, FloatButton, Textarea } from 'ant-design-vue';

import { streamSupportChat } from '#/api/ai/support-chat';

import SupportChatMessages from './support-chat-messages.vue';

const open = shallowRef(false);
const draft = shallowRef('');
const activeRequest = shallowRef<AbortController>();
const pending = computed(() => !!activeRequest.value);
const messages = ref<{ notice?: string; role: '客服' | '我'; text: string }[]>(
  [],
);
const maxQuestionLength = 2000;
const canSend = computed(() => {
  const length = draft.value.trim().length;
  return !pending.value && length > 0 && length <= maxQuestionLength;
});

// 与当前客服组件实例同生命周期，切换账号、锁屏或退出时随组件丢弃。
const completedTurns: SupportChatTurn[] = [];

/** 只保留下一轮需要的业务澄清或公开来源编号。 */
function replyContext(text: string): string {
  if (/```|~~~/u.test(text)) {
    return '';
  }
  const clarification = text
    .split(/\r?\n/u)
    .filter((line) => !/[|{}\t]/u.test(line))
    .join('\n')
    .split(/[。\n]+|[，,]\s*(?=请)/u)
    .map((sentence) => sentence.trim())
    .reverse()
    .find(
      (sentence) =>
        sentence.length <= 300 &&
        /^(?:请(?:问|选择|确认|指定|提供|回复|带)|[你您](?:要|想|需要|希望|是指|指的是)|是否|要(?:查询|查看)|which\b|do you\b|would you\b|please\b)/iu.test(sentence),
    );
  if (!clarification) {
    return '';
  }

  // 来源选择只回传服务端公开编号，旧回复中的库名、连接名和候选列表原文不回传。
  const sourcePrompt =
    /来源|数据源|数据库|库名|连接|[「“][^」”]*(?:库|环境)[」”]|data\s*source|database|connection/iu;
  const sourceChoices = [...new Set(text.match(/来源[1-9]\d{0,18}(?!\d)/gu))];
  const listedSources =
    sourceChoices.length > 0 ||
    /(?:多个|可选|候选|两个)(?:数据库|业务库|连接|数据源|来源)/u.test(text);
  if (
    sourcePrompt.test(clarification) ||
    (listedSources && /选|回复|编号|序号|代号|还是|或/u.test(clarification))
  ) {
    const choices = sourceChoices.join('、');
    return choices && choices.length <= 300 ? `请选择业务来源：${choices}。` : '';
  }
  return clarification;
}

/** 同一次请求的所有片段都追加在同一个客服气泡中。 */
async function send() {
  if (!canSend.value) {
    return;
  }
  const question = draft.value.trim();
  const controller = new AbortController();
  activeRequest.value = controller;
  draft.value = '';
  const reply = reactive({ notice: '', role: '客服' as const, text: '' });
  messages.value.push({ role: '我', text: question }, reply);
  try {
    // 只使用发问前已完成的轮次，同样的短答可能在不同轮次指向不同业务。
    const history = completedTurns.slice();
    const completed = await streamSupportChat(
      history.length ? { question, history } : { question },
      controller,
      (delta) => {
        reply.text += delta;
      },
    );
    if (completed) {
      completedTurns.push({ question, answer: replyContext(reply.text) });
      if (completedTurns.length > 4) {
        completedTurns.shift();
      }
    } else {
      reply.notice = '已停止回复。';
      draft.value = question;
    }
  } catch (error) {
    // 中断前收到的内容保留在气泡中，原问题回到输入框以便重试。
    reply.notice =
      error instanceof Error ? error.message : '暂时无法回复，请稍后重试。';
    draft.value = question;
  } finally {
    activeRequest.value = undefined;
  }
}

onBeforeUnmount(() => activeRequest.value?.abort());
</script>

<template>
  <FloatButton
    aria-label="打开智能客服"
    tooltip="智能客服"
    type="primary"
    :style="{ bottom: '76px', right: '24px' }"
    @click="open = true"
  >
    <template #icon>
      <IconifyIcon icon="lucide:headset" />
    </template>
  </FloatButton>
  <Drawer v-model:open="open" title="智能客服" width="min(420px, 100vw)">
    <SupportChatMessages :messages="messages" :pending="pending" />
    <template #footer>
      <form class="flex flex-col items-end gap-2" @submit.prevent="send">
        <Textarea
          v-model:value="draft"
          aria-label="客服问题"
          :auto-size="{ minRows: 2, maxRows: 5 }"
          :disabled="pending"
          :maxlength="maxQuestionLength"
          placeholder="输入问题，Ctrl + Enter 发送"
          @keydown.ctrl.enter.prevent="send"
        />
        <Button v-if="pending" @click="activeRequest?.abort()">停止回复</Button>
        <Button v-else html-type="submit" type="primary" :disabled="!canSend">
          发送
        </Button>
      </form>
    </template>
  </Drawer>
</template>
