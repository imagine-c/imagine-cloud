<script lang="ts" setup>
import type { InfraDataSourceConfigApi } from '#/api/infra/data-source-config';

import { computed, ref } from 'vue';

import { useVbenModal } from '@vben/common-ui';

import { message } from 'ant-design-vue';

import { useVbenForm } from '#/adapter/form';
import {
  createDataSourceConfig,
  getDataSourceConfig,
  updateDataSourceConfig,
} from '#/api/infra/data-source-config';
import { $t } from '#/locales';

import { getSupportChatScopeText, useFormSchema } from '../data';

const emit = defineEmits(['success']);
const formData = ref<InfraDataSourceConfigApi.DataSourceConfig>();
const getTitle = computed(() => {
  return formData.value?.id
    ? $t('ui.actionTitle.edit', ['数据源'])
    : $t('ui.actionTitle.create', ['数据源']);
});

const [Form, formApi] = useVbenForm({
  commonConfig: {
    componentProps: {
      class: 'w-full',
    },
    formItemClass: 'col-span-2',
    labelWidth: 'auto',
  },
  layout: 'horizontal',
  schema: useFormSchema(),
  showDefaultActions: false,
});

const [Modal, modalApi] = useVbenModal({
  async onConfirm() {
    const { valid } = await formApi.validate();
    if (!valid) {
      return;
    }
    modalApi.lock();
    // 提交表单
    const data =
      (await formApi.getValues()) as InfraDataSourceConfigApi.DataSourceConfig;
    // 接口用空字符串清除说明，省略字段会保留原值。
    data.queryScopeDescription = data.queryScopeDescription?.trim() ?? '';
    // 清空范围时显式提交空字符串，关闭该数据源的客服查询。
    data.supportChatScopeText = data.url.startsWith('jdbc:mysql:')
      ? (data.supportChatScopeText?.trim() ?? '')
      : '';
    if (formData.value?.id && !data.password) {
      // 省略密码表示沿用已有连接凭据。
      delete data.password;
    }
    try {
      await (formData.value?.id
        ? updateDataSourceConfig(data)
        : createDataSourceConfig(data));
      // 关闭并提示
      await modalApi.close();
      emit('success');
      message.success($t('ui.actionMessage.operationSuccess'));
    } finally {
      modalApi.unlock();
    }
  },
  async onOpenChange(isOpen: boolean) {
    if (!isOpen) {
      formData.value = undefined;
      return;
    }
    // 加载数据
    const data =
      modalApi.getData() as InfraDataSourceConfigApi.DataSourceConfig;
    if (!data || !data.id) {
      return;
    }
    modalApi.lock();
    try {
      formData.value = await getDataSourceConfig(data.id);
      // 设置到 values
      await formApi.setValues({
        ...formData.value,
        supportChatScopeText: getSupportChatScopeText(formData.value),
      });
    } finally {
      modalApi.unlock();
    }
  },
});
</script>

<template>
  <Modal :title="getTitle">
    <Form class="mx-4" />
  </Modal>
</template>
