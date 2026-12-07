<script lang="ts" setup>
import { useTemplateRef, watch } from 'vue';

import { MarkdownIt } from '@vben/plugins/markmap';

const props = defineProps<{
  messages: { notice?: string; role: '客服' | '我'; text: string }[];
  pending: boolean;
}>();

// 客服消息按 Markdown 解析，保留换行；禁用原始 HTML 和自动加载外部图片。
const markdown = new MarkdownIt({ breaks: true, html: false }).disable('image');

const log = useTemplateRef<HTMLOListElement>('log');

// 每个新片段都会改变最后一条回复，在 DOM 更新后跟随最新内容。
watch(
  () => [log.value, props.messages.at(-1)?.text, props.messages.at(-1)?.notice],
  () => {
    if (log.value) {
      log.value.scrollTop = log.value.scrollHeight;
    }
  },
  { flush: 'post' },
);
</script>

<template>
  <ol
    ref="log"
    aria-label="客服对话"
    aria-live="polite"
    role="log"
    class="m-0 flex h-full list-none flex-col gap-4 overflow-y-auto p-1"
  >
    <li v-if="messages.length === 0" class="text-muted-foreground">
      可以查询你的账号资料、站内信，以及数据源已开放的业务记录。
    </li>
    <li
      v-for="(message, index) in messages"
      :key="index"
      class="flex max-w-[90%] flex-col gap-1"
      :class="message.role === '我' ? 'items-end self-end' : 'items-start'"
    >
      <span class="text-muted-foreground text-xs">{{ message.role }}</span>
      <div
        v-if="message.text && message.role === '客服'"
        v-dompurify-html="markdown.render(message.text)"
        class="support-markdown bg-muted text-foreground max-w-full overflow-x-auto break-words rounded-xl px-3 py-2"
      ></div>
      <div
        v-else-if="message.text"
        class="bg-primary text-primary-foreground whitespace-pre-wrap break-words rounded-xl px-3 py-2"
      >
        {{ message.text }}
      </div>
      <span v-if="message.notice" class="text-muted-foreground text-sm">
        {{ message.notice }}
      </span>
      <span
        v-else-if="pending && !message.text"
        class="text-muted-foreground text-sm"
      >
        正在准备回复…
      </span>
    </li>
  </ol>
</template>

<style scoped>
.support-markdown :deep(p + p),
.support-markdown :deep(ul),
.support-markdown :deep(ol),
.support-markdown :deep(table),
.support-markdown :deep(pre) {
  margin-block: 0.5em;
}

.support-markdown :deep(ul),
.support-markdown :deep(ol) {
  padding-inline-start: 1.5em;
  list-style: revert;
}

.support-markdown :deep(:is(h1, h2, h3, h4, h5, h6)) {
  font-weight: 600;
}

.support-markdown :deep(table) {
  border-collapse: collapse;
}

.support-markdown :deep(th),
.support-markdown :deep(td) {
  padding: 0.25em 0.5em;
  border: 1px solid hsl(var(--border));
}

.support-markdown :deep(a) {
  color: hsl(var(--primary));
  text-decoration: underline;
}
</style>
