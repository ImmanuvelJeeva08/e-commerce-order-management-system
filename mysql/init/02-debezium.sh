#!/bin/bash
set -e

mysql -uroot --password="${MYSQL_ROOT_PASSWORD}" <<-EOSQL
    CREATE USER IF NOT EXISTS 'debezium'@'%'
        IDENTIFIED BY '${DEBEZIUM_DB_PASSWORD}';

    GRANT SELECT, RELOAD, SHOW DATABASES,
          REPLICATION SLAVE, REPLICATION CLIENT
    ON *.* TO 'debezium'@'%';
EOSQL
