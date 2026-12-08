#!/bin/bash
set -e

export MYSQL_PWD="${OB_TENANT_PASSWORD}"
client=(obclient -h127.0.0.1 -P2881 -u"root@${OB_TENANT_NAME}" --default-character-set=utf8mb4)

"${client[@]}" -e 'CREATE DATABASE IF NOT EXISTS `imagine-cloud` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;'
"${client[@]}" -D imagine-cloud < /tmp/schema.sql
"${client[@]}" -D imagine-cloud < /tmp/quartz.sql
