import type { VbenFormSchema } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { InfraDataSourceConfigApi } from '#/api/infra/data-source-config';

/** 主库和非 MySQL 连接始终显示为关闭。 */
export function getSupportChatScopeText(
  row: InfraDataSourceConfigApi.DataSourceConfig,
): string {
  if (row.id === 0 || !row.url?.startsWith('jdbc:mysql:')) {
    return '';
  }
  return row.supportChatScopeText ?? '';
}

/** 新增/修改的表单 */
export function useFormSchema(): VbenFormSchema[] {
  return [
    {
      component: 'Input',
      fieldName: 'id',
      dependencies: {
        triggerFields: [''],
        show: () => false,
      },
    },
    {
      fieldName: 'name',
      label: '数据源名称',
      component: 'Input',
      componentProps: {
        placeholder: '请输入数据源名称',
      },
      rules: 'required',
    },
    {
      fieldName: 'queryScopeDescription',
      label: '业务范围说明',
      component: 'Textarea',
      componentProps: {
        maxlength: 500,
        placeholder: '例如：当前用户的账号、所属部门和站内通知',
        rows: 3,
        showCount: true,
      },
      help: '开启客服查询后，客服会结合用户的问题、数据源名称和这段说明选择连接。',
    },
    {
      fieldName: 'url',
      label: '数据源连接',
      component: 'Input',
      componentProps: {
        placeholder: '请输入数据源连接',
      },
      rules: 'required',
    },
    {
      fieldName: 'username',
      label: '用户名',
      component: 'Input',
      componentProps: {
        placeholder: '请输入用户名',
      },
      rules: 'required',
    },
    {
      fieldName: 'password',
      label: '密码',
      component: 'Input',
      componentProps: {
        placeholder: '编辑时留空可沿用当前连接的密码',
        type: 'password',
      },
      dependencies: {
        rules: (values) => (values.id ? null : 'required'),
        triggerFields: ['id'],
      },
    },
    {
      fieldName: 'supportChatScopeText',
      label: '客服查询范围',
      component: 'Textarea',
      componentProps: {
        maxlength: 500,
        placeholder: '例如：本人资料、本人站内信、销售订单、库存',
        rows: 3,
        showCount: true,
      },
      defaultValue: '',
      help: '用逗号、顿号、分号或换行分隔，留空关闭。仅开放与后台共享账号编号的 MySQL 业务表，按创建人查询；重名时请填表名。',
      dependencies: {
        disabled: (values) => values.id === 0 || !values.url?.startsWith('jdbc:mysql:'),
        triggerFields: ['id', 'url'],
        trigger: (values, actions) => {
          if (
            (values.id === 0 || !values.url?.startsWith('jdbc:mysql:')) &&
            values.supportChatScopeText
          ) {
            void actions.setFieldValue('supportChatScopeText', '');
          }
        },
      },
    },
  ];
}

/** 列表的字段 */
export function useGridColumns(): VxeTableGridOptions['columns'] {
  return [
    { type: 'checkbox', width: 40 },
    {
      field: 'id',
      title: '主键编号',
      minWidth: 100,
    },
    {
      field: 'name',
      title: '数据源名称',
      minWidth: 150,
    },
    {
      field: 'queryScopeDescription',
      title: '业务范围说明',
      minWidth: 200,
      showOverflow: 'tooltip',
    },
    {
      field: 'url',
      title: '数据源连接',
      minWidth: 300,
    },
    {
      field: 'username',
      title: '用户名',
      minWidth: 120,
    },
    {
      field: 'supportChatScopeText',
      title: '客服查询范围',
      minWidth: 180,
      showOverflow: 'tooltip',
      formatter: ({ row }) => getSupportChatScopeText(row) || '关闭',
    },
    {
      field: 'createTime',
      title: '创建时间',
      minWidth: 180,
      formatter: 'formatDateTime',
    },
    {
      title: '操作',
      width: 160,
      fixed: 'right',
      slots: { default: 'actions' },
    },
  ];
}
